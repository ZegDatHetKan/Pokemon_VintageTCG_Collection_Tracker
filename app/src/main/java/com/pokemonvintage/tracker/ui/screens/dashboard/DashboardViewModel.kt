package com.pokemonvintage.tracker.ui.screens.dashboard

import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.local.dao.OwnedCardWithDetails
import com.pokemonvintage.tracker.data.repository.CollectionProgressSettingsRepository
import com.pokemonvintage.tracker.data.repository.OwnedCardRepository
import com.pokemonvintage.tracker.data.repository.SetOverrideRepository
import com.pokemonvintage.tracker.data.repository.SetRepository
import com.pokemonvintage.tracker.domain.model.CollectionProgressSettings
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.Region
import com.pokemonvintage.tracker.domain.model.SetCompletionSummary
import com.pokemonvintage.tracker.domain.model.SetOverride
import com.pokemonvintage.tracker.domain.rules.SetSummaryComputer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val TAG = "DashboardViewModel"
private const val SETTINGS_DEBOUNCE_MS = 100L

/**
 * Dashboard UI state with pre-computed values for performance.
 * All filtering/sorting is done off the UI thread before updating state.
 */
data class DashboardUiState(
    val sets: ImmutableList<PokemonSet> = persistentListOf(),
    val totalUniqueCards: Int = 0,
    val totalCardCount: Int = 0,
    val replacementCards: ImmutableList<OwnedCardWithDetails> = persistentListOf(),
    val firstEditionCards: ImmutableList<OwnedCardWithDetails> = persistentListOf(),
    val selectedLanguageCards: ImmutableList<OwnedCardWithDetails> = persistentListOf(),
    val selectedLanguage: Language = Language.JAPANESE,
    val setCompletionSummaries: ImmutableList<SetCompletionSummary> = persistentListOf(),
    val isLoading: Boolean = true,
    val selectedTab: Int = 0,
    val error: String? = null,
    // Pre-computed values (computed off UI thread, not on every access)
    val completedSets: ImmutableList<PokemonSet> = persistentListOf(),
    val inProgressSets: ImmutableList<PokemonSet> = persistentListOf(),
    val notStartedSets: ImmutableList<PokemonSet> = persistentListOf(),
    val totalCardsInAllSets: Int = 0,
    val missingCardsCount: Int = 0,
    // Collection-aggregated totals (computed from summaries, includes multiplicity)
    val aggregatedTotalCards: Int? = null,
    val aggregatedOwnedCards: Int? = null,
    // Collection Progress settings
    val progressSettings: CollectionProgressSettings = CollectionProgressSettings(),
    val showProgressOptionsMenu: Boolean = false
) {
    // Tradable count placeholder
    val tradableCardCount: Int
        get() = 0 // Will be computed from repository in future task
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val setRepository: SetRepository,
    private val ownedCardRepository: OwnedCardRepository,
    private val progressSettingsRepository: CollectionProgressSettingsRepository,
    private val setOverrideRepository: SetOverrideRepository,
    private val setSummaryComputer: SetSummaryComputer
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    // Cache for set completion summaries to avoid recomputation
    private var cachedSummariesSetIds: Set<String> = emptySet()
    private var cachedSummaries: List<SetCompletionSummary> = emptyList()
    private var allSummaries: List<SetCompletionSummary> = emptyList()

    // Cache for per-set overrides
    private var cachedOverrides: Map<String, SetOverride> = emptyMap()

    // Track minimum condition for cache invalidation
    private var cachedMinimumCondition: Condition = Condition.LIGHT_PLAYED

    // Job handle for cancelling in-flight summary computations
    private var summaryJob: Job? = null

    init {
        loadDashboardData()
    }

    private fun loadDashboardData() {
        // Unified pipeline: combine settings + overrides + base data into a single collector.
        // This eliminates race conditions between independent collectors.
        val baseDataFlow = combine(
            setRepository.getAllSets(),
            ownedCardRepository.getTotalUniqueOwnedCards(),
            ownedCardRepository.getTotalOwnedCardCount(),
            ownedCardRepository.getReplacementCards(),
            ownedCardRepository.getOwnedCardsByEdition(Edition.FIRST_EDITION)
        ) { sets, uniqueCards, totalCount, replacements, firstEditions ->
            DashboardData(sets, uniqueCards, totalCount ?: 0, replacements, firstEditions)
        }

        viewModelScope.launch {
            combine(
                baseDataFlow,
                progressSettingsRepository.getSettings(),
                setOverrideRepository.getAllEnabledOverrides()
            ) { data, settings, overrides ->
                Triple(data, settings, overrides)
            }
                .debounce(SETTINGS_DEBOUNCE_MS)
                .catch { e ->
                    if (BuildConfig.DEBUG) Log.e(TAG, "Error loading dashboard data", e)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
                .collect { (data, settings, overrides) ->
                    // Detect what changed for cache invalidation
                    val conditionChanged = settings.minimumCondition != cachedMinimumCondition
                    val overridesChanged = overrides.associateBy { it.setId } != cachedOverrides

                    // Update cached values atomically
                    cachedMinimumCondition = settings.minimumCondition
                    cachedOverrides = overrides.associateBy { it.setId }

                    // Compute derived values off the UI thread
                    val computedState = withContext(Dispatchers.Default) {
                        computeDerivedState(data)
                    }
                    _uiState.value = computedState.copy(progressSettings = settings)

                    // Invalidate cache if condition or overrides changed
                    if (conditionChanged || overridesChanged) {
                        cachedSummariesSetIds = emptySet()
                    }

                    // Load set completion summaries in background
                    loadSetCompletionSummaries(data.sets)
                }
        }

        // Load cards by language
        loadCardsByLanguage(_uiState.value.selectedLanguage)
    }

    /**
     * Compute all derived values off the UI thread.
     */
    private fun computeDerivedState(data: DashboardData): DashboardUiState {
        val completedSets = data.sets.filter { it.completionPercentage >= 100f }
        val inProgressSets = data.sets
            .filter { it.completionPercentage > 0f && it.completionPercentage < 100f }
            .sortedByDescending { it.completionPercentage }
        val notStartedSets = data.sets.filter { it.completionPercentage == 0f }
        val totalCardsInAllSets = data.sets.sumOf { it.totalCards }
        val missingCardsCount = data.sets.sumOf { it.totalCards - it.ownedCards }

        return _uiState.value.copy(
            sets = data.sets.toImmutableList(),
            totalUniqueCards = data.uniqueCards,
            totalCardCount = data.totalCount,
            replacementCards = data.replacements.toImmutableList(),
            firstEditionCards = data.firstEditions.toImmutableList(),
            isLoading = false,
            error = null,
            completedSets = completedSets.toImmutableList(),
            inProgressSets = inProgressSets.toImmutableList(),
            notStartedSets = notStartedSets.toImmutableList(),
            totalCardsInAllSets = totalCardsInAllSets,
            missingCardsCount = missingCardsCount
        )
    }

    /**
     * Load set completion summaries in parallel on background threads.
     * Uses caching to avoid recomputation when set data hasn't changed.
     */
    private fun loadSetCompletionSummaries(sets: List<PokemonSet>) {
        summaryJob?.cancel()
        summaryJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                // Pre-filter: skip hidden sets to avoid wasted computation
                val settings = _uiState.value.progressSettings
                val allSetsToShow = sets.filter { set ->
                    set.setId !in settings.hiddenSetIds &&
                    if (set.region.isJapanese) settings.showJapaneseSets else settings.showWesternSets
                }

                // Build set of IDs with their owned counts and condition for cache key
                val conditionKey = settings.minimumCondition.name
                val currentSetIds = allSetsToShow.map { "${it.setId}:${it.ownedCards}:$conditionKey" }.toSet()

                // Check cache - if same sets with same owned counts, reuse cached summaries
                if (currentSetIds == cachedSummariesSetIds && cachedSummaries.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        applySettingsToSummaries()
                    }
                    return@launch
                }

                // Compute summaries in parallel using async
                val sortedSets = allSetsToShow.sortedBy { it.sortOrder }
                val currentCondition = _uiState.value.progressSettings.minimumCondition
                val currentOverrides = cachedOverrides
                val currentSettings = _uiState.value.progressSettings
                val summaryDeferreds = sortedSets.map { set ->
                    async {
                        setSummaryComputer.computeSetSummary(set, currentCondition, currentOverrides, currentSettings)
                    }
                }

                val summaries = summaryDeferreds.awaitAll()

                // Update cache
                cachedSummariesSetIds = currentSetIds
                cachedSummaries = summaries
                allSummaries = summaries

                // Apply settings and update UI state on Main thread
                withContext(Dispatchers.Main) {
                    applySettingsToSummaries()
                }
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Error computing set completion summaries", e)
            }
        }
    }

    private data class DashboardData(
        val sets: List<PokemonSet>,
        val uniqueCards: Int,
        val totalCount: Int,
        val replacements: List<OwnedCardWithDetails>,
        val firstEditions: List<OwnedCardWithDetails>
    )

    fun selectTab(tabIndex: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tabIndex)
    }

    fun selectLanguage(language: Language) {
        _uiState.value = _uiState.value.copy(selectedLanguage = language)
        loadCardsByLanguage(language)
    }

    private fun loadCardsByLanguage(language: Language) {
        viewModelScope.launch {
            ownedCardRepository.getOwnedCardsByLanguage(language)
                .catch { e ->
                    if (BuildConfig.DEBUG) Log.e(TAG, "Error loading cards by language: $language", e)
                    _uiState.value = _uiState.value.copy(error = e.message)
                }
                .collect { cards ->
                    _uiState.value = _uiState.value.copy(selectedLanguageCards = cards.toImmutableList())
                }
        }
    }

    // ==================== Collection Progress Settings ====================

    /**
     * Apply current settings to filter and sort summaries.
     */
    private fun applySettingsToSummaries() {
        val settings = _uiState.value.progressSettings
        val filtered = allSummaries.filter { summary ->
            // Filter by hidden set IDs
            val notHidden = summary.setId !in settings.hiddenSetIds
            // Filter by region toggles
            val regionAllowed = if (summary.region.isJapanese) {
                settings.showJapaneseSets
            } else {
                settings.showWesternSets
            }
            notHidden && regionAllowed
        }
        // Always chronological order (natural order of allSummaries)
        // Compute aggregated totals from visible summaries
        val aggTotal = allSummaries.sumOf { it.effectiveTotalCards }
        val aggOwned = allSummaries.sumOf { it.effectiveOwnedCards }
        _uiState.value = _uiState.value.copy(
            setCompletionSummaries = filtered.toImmutableList(),
            aggregatedTotalCards = aggTotal,
            aggregatedOwnedCards = aggOwned
        )
    }

    /**
     * Toggle visibility of options menu.
     */
    fun toggleProgressOptionsMenu() {
        _uiState.value = _uiState.value.copy(
            showProgressOptionsMenu = !_uiState.value.showProgressOptionsMenu
        )
    }

    /**
     * Close options menu.
     */
    fun closeProgressOptionsMenu() {
        _uiState.value = _uiState.value.copy(showProgressOptionsMenu = false)
    }

    /**
     * Confirm settings and force a full dashboard refresh.
     * Invalidates the summary cache and recomputes all set completion summaries
     * so that any settings changes (language, edition, condition, visibility, ordering)
     * are immediately reflected.
     */
    fun applySettingsAndRefresh() {
        _uiState.value = _uiState.value.copy(showProgressOptionsMenu = false)
        // Invalidate cache to force full recomputation
        cachedSummariesSetIds = emptySet()
        val sets = _uiState.value.sets
        if (sets.isNotEmpty()) {
            loadSetCompletionSummaries(sets)
        }
    }

    /**
     * Set language filter to ANY (ignore language).
     */
    fun setLanguageAny() {
        viewModelScope.launch {
            progressSettingsRepository.setLanguageAny()
        }
    }

    /**
     * Toggle a specific language in the selection.
     */
    fun toggleLanguageSelection(language: Language) {
        viewModelScope.launch {
            progressSettingsRepository.toggleLanguageSelection(language)
        }
    }

    /**
     * Set specific languages for filtering.
     */
    fun setSelectedLanguages(languages: Set<Language>) {
        viewModelScope.launch {
            progressSettingsRepository.setSelectedLanguages(languages)
        }
    }

    /**
     * Update global edition constraint.
     */
    fun setGlobalEdition(edition: ProgressEditionFilter) {
        viewModelScope.launch {
            progressSettingsRepository.setGlobalEdition(edition)
        }
    }

    /**
     * Toggle visibility of a set.
     */
    fun toggleSetVisibility(setId: String) {
        viewModelScope.launch {
            progressSettingsRepository.toggleSetVisibility(setId)
        }
    }

    /**
     * Update show Western sets toggle.
     */
    fun setShowWesternSets(show: Boolean) {
        viewModelScope.launch {
            progressSettingsRepository.setShowWesternSets(show)
        }
    }

    /**
     * Update show Japanese sets toggle.
     */
    fun setShowJapaneseSets(show: Boolean) {
        viewModelScope.launch {
            progressSettingsRepository.setShowJapaneseSets(show)
        }
    }

    /**
     * Update minimum accepted card condition for completion tracking.
     */
    fun setMinimumCondition(condition: Condition) {
        viewModelScope.launch {
            progressSettingsRepository.setMinimumCondition(condition)
        }
    }

    /**
     * Toggle total collection progress bar visibility.
     */
    fun setShowTotalProgressBar(show: Boolean) {
        viewModelScope.launch {
            progressSettingsRepository.setShowTotalProgressBar(show)
        }
    }
}
