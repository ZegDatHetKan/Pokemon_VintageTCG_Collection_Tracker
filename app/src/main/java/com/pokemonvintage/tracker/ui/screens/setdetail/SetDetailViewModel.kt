package com.pokemonvintage.tracker.ui.screens.setdetail

import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.CollectionProgressSettingsRepository
import com.pokemonvintage.tracker.data.repository.OwnedCardRepository
import com.pokemonvintage.tracker.data.repository.SeedingRepository
import com.pokemonvintage.tracker.data.repository.SetRepository
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.MasterSetFrame
import com.pokemonvintage.tracker.domain.model.OwnedCard
import com.pokemonvintage.tracker.domain.model.PokemonCard
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.Region
import com.pokemonvintage.tracker.domain.rules.CollectionMode
import com.pokemonvintage.tracker.domain.rules.ExistenceRulesEngine
import com.pokemonvintage.tracker.util.CardImageResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject

data class SetDetailUiState(
    val cardSet: PokemonSet? = null,
    val masterFrame: MasterSetFrame? = null,
    val isGridView: Boolean = true,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val error: String? = null,
    val showBulkAddModal: Boolean = false,
    val bulkAddFormState: BulkAddFormState = BulkAddFormState(),
    val bulkAddResult: BulkAddResult? = null,
    val preferredLanguages: ImmutableList<Language> = persistentListOf(Language.ENGLISH),
    val otherEnabledLanguages: ImmutableList<Language> = persistentListOf(),
    val nerdModeEnabled: Boolean = false
) {
    /**
     * Display title - uses centralized [JP] prefix for Japanese sets.
     */
    val displayTitle: String
        get() = cardSet?.displayName ?: "Loading..."

    val isJapanese: Boolean
        get() {
            val set = cardSet ?: return false
            if (set.region.isJapanese) return true
            // EXTRAS sets that are Japanese-only (e.g., jp_southern_islands)
            val allowed = ExistenceRulesEngine.allowedLanguagesForSet(set.setId, set.region)
            return allowed == setOf(Language.JAPANESE)
        }

    /**
     * Whether Shadowless variant is available — delegated to ExistenceRulesEngine.
     */
    val isShadowlessSet: Boolean
        get() {
            val set = cardSet ?: return false
            val mode = CollectionMode(nerdModeEnabled = nerdModeEnabled)
            return ExistenceRulesEngine.isShadowlessAvailable(set.setId, set.region, mode)
        }
}

data class BulkAddResult(
    val addedCount: Int,
    val skippedCount: Int,
    val message: String
)

private const val TAG = "SetDetailViewModel"

@HiltViewModel
class SetDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val setRepository: SetRepository,
    private val cardRepository: CardRepository,
    private val ownedCardRepository: OwnedCardRepository,
    private val seedingRepository: SeedingRepository,
    private val settingsRepository: CollectionProgressSettingsRepository
) : ViewModel() {

    private val setId: String = savedStateHandle.get<String>("setId") ?: ""

    private val _uiState = MutableStateFlow(SetDetailUiState())
    val uiState: StateFlow<SetDetailUiState> = _uiState.asStateFlow()

    // Stable immutable list of UiCards - computed once, never changes during scroll
    private val _uiCards = MutableStateFlow<ImmutableList<UiCard>>(persistentListOf())
    val uiCards: StateFlow<ImmutableList<UiCard>> = _uiCards.asStateFlow()

    // Ownership map for O(1) lookup - updated reactively using map + stateIn
    val ownedById: StateFlow<Map<String, OwnedState>> = if (setId.isNotEmpty()) {
        cardRepository.getOwnershipBySet(setId)
            .map { ownershipMap ->
                ownershipMap.mapValues { (_, info) ->
                    OwnedState(info.count, info.hasDamaged)
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )
    } else {
        MutableStateFlow(emptyMap())
    }

    // All cards (unfiltered) - cached for search and bulk add
    private var allCards: ImmutableList<UiCard> = persistentListOf()
    private var allPokemonCards: List<PokemonCard> = emptyList()

    init {
        if (setId.isNotEmpty()) {
            loadSetDetails()
            loadLanguageSettings()
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = "Invalid navigation: missing set ID"
            )
        }
    }

    private fun loadLanguageSettings() {
        viewModelScope.launch {
            settingsRepository.getSettings().collect { settings ->
                _uiState.value = _uiState.value.copy(
                    preferredLanguages = settings.preferredLanguages.toImmutableList(),
                    otherEnabledLanguages = settings.otherEnabledLanguages.toImmutableList(),
                    nerdModeEnabled = settings.nerdModeEnabled
                )
            }
        }
    }

    private fun loadSetDetails() {
        viewModelScope.launch {
            try {
                // Ensure cards are loaded for this set
                seedingRepository.ensureCardsLoadedForSet(setId)

                // Load set info
                val set = setRepository.getSetById(setId)

                // Load all cards once and convert to UiCard with precomputed asset paths
                val cards = cardRepository.getCardsBySet(setId)
                allPokemonCards = cards

                val uiCardList = cards.map { card ->
                    UiCard(
                        cardId = card.cardId,
                        setId = card.setId,
                        number = card.number,
                        name = card.name,
                        sortKey = card.sortKey,
                        thumbAssetPath = CardImageResolver.getAssetPath(card.cardId, card.setId, card.sortKey),
                        year = card.year
                    )
                }.toImmutableList()

                allCards = uiCardList
                _uiCards.value = uiCardList

                // Compute Master Set Frame
                val masterFrame = set?.let {
                    cardRepository.computeMasterSetFrame(setId, it.totalCards)
                }

                // Set default language for bulk add based on region, set constraints, and user preferences
                val allowedLanguages = set?.let {
                    ExistenceRulesEngine.allowedLanguagesForSet(it.setId, it.region)
                } ?: emptySet()
                val currentPreferredLanguages = _uiState.value.preferredLanguages
                val defaultLanguage = if (set?.region?.isJapanese == true) {
                    Language.JAPANESE
                } else {
                    // Use first preferred language that's valid for this set
                    currentPreferredLanguages.firstOrNull { it in allowedLanguages }
                        ?: allowedLanguages.firstOrNull()
                        ?: Language.ENGLISH
                }

                _uiState.value = _uiState.value.copy(
                    cardSet = set,
                    masterFrame = masterFrame,
                    isLoading = false,
                    bulkAddFormState = _uiState.value.bulkAddFormState.copy(language = defaultLanguage)
                )
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Error loading set details for $setId", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load set details"
                )
            }
        }
    }

    fun retry() {
        _uiState.value = SetDetailUiState(
            preferredLanguages = _uiState.value.preferredLanguages,
            otherEnabledLanguages = _uiState.value.otherEnabledLanguages,
            nerdModeEnabled = _uiState.value.nerdModeEnabled
        )
        loadSetDetails()
    }

    fun toggleViewMode() {
        _uiState.value = _uiState.value.copy(
            isGridView = !_uiState.value.isGridView
        )
    }

    fun onSearchQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)

        viewModelScope.launch {
            if (query.isBlank()) {
                _uiCards.value = allCards
            } else {
                val lowerQuery = query.lowercase()
                _uiCards.value = allCards.filter { card ->
                    card.name.lowercase().contains(lowerQuery) ||
                    card.number.contains(query)
                }.toImmutableList()
            }
        }
    }

    fun quickAddCard(cardId: String) {
        viewModelScope.launch {
            ownedCardRepository.quickAddCard(cardId)
        }
    }

    // Bulk Add Modal Functions

    fun showBulkAddModal() {
        _uiState.value = _uiState.value.copy(
            showBulkAddModal = true,
            bulkAddResult = null
        )
    }

    fun dismissBulkAddModal() {
        _uiState.value = _uiState.value.copy(
            showBulkAddModal = false,
            bulkAddFormState = _uiState.value.bulkAddFormState.copy(isLoading = false)
        )
    }

    fun onBulkAddActionChange(action: BulkAddAction) {
        _uiState.value = _uiState.value.copy(
            bulkAddFormState = _uiState.value.bulkAddFormState.copy(action = action)
        )
    }

    fun onBulkAddLanguageChange(language: Language) {
        // Defense-in-depth: reject language not valid for this set
        val set = _uiState.value.cardSet ?: return
        val allowed = ExistenceRulesEngine.allowedLanguagesForSet(set.setId, set.region)
        if (language !in allowed) return

        _uiState.value = _uiState.value.copy(
            bulkAddFormState = _uiState.value.bulkAddFormState.copy(language = language)
        )
    }

    fun onBulkAddFirstEditionChange(isFirstEdition: Boolean) {
        _uiState.value = _uiState.value.copy(
            bulkAddFormState = _uiState.value.bulkAddFormState.copy(isFirstEdition = isFirstEdition)
        )
    }

    fun onBulkAddConditionChange(condition: Condition) {
        _uiState.value = _uiState.value.copy(
            bulkAddFormState = _uiState.value.bulkAddFormState.copy(condition = condition)
        )
    }

    fun onBulkAddExceptNumbersChange(exceptNumbers: String) {
        _uiState.value = _uiState.value.copy(
            bulkAddFormState = _uiState.value.bulkAddFormState.copy(exceptNumbers = exceptNumbers)
        )
    }

    fun clearBulkAddResult() {
        _uiState.value = _uiState.value.copy(bulkAddResult = null)
    }

    fun executeBulkAdd() {
        val formState = _uiState.value.bulkAddFormState
        val isJapanese = _uiState.value.isJapanese

        // Set loading state
        _uiState.value = _uiState.value.copy(
            bulkAddFormState = formState.copy(isLoading = true)
        )

        viewModelScope.launch {
            try {
                val cardsToAdd = withContext(Dispatchers.Default) {
                    getCardsForBulkAction(formState.action, formState.exceptNumbers)
                }

                if (cardsToAdd.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        bulkAddFormState = formState.copy(isLoading = false),
                        bulkAddResult = BulkAddResult(0, 0, "No cards match the selected criteria")
                    )
                    return@launch
                }

                // Determine language and edition
                val language = if (isJapanese) Language.JAPANESE else formState.language

                // Defense-in-depth: validate language is allowed for this set
                val set = _uiState.value.cardSet
                if (set != null) {
                    val allowed = ExistenceRulesEngine.allowedLanguagesForSet(set.setId, set.region)
                    if (language !in allowed) {
                        _uiState.value = _uiState.value.copy(
                            bulkAddFormState = formState.copy(isLoading = false),
                            bulkAddResult = BulkAddResult(0, 0, "Invalid language for this set")
                        )
                        return@launch
                    }
                }
                val edition = if (isJapanese) {
                    Edition.UNLIMITED // JP sets don't have editions, use UNLIMITED as default
                } else {
                    if (formState.isFirstEdition) Edition.FIRST_EDITION else Edition.UNLIMITED
                }

                val ownedCards = cardsToAdd.map { card ->
                    OwnedCard(
                        id = 0,
                        cardId = card.cardId,
                        language = language,
                        edition = edition,
                        condition = formState.condition,
                        count = 1,
                        isShadowless = false,
                        isNoRarity = false,
                        isGraded = false,
                        gradingCompany = null,
                        grade = null,
                        updatedAt = Instant.now()
                    )
                }

                val addedCount = withContext(Dispatchers.IO) {
                    ownedCardRepository.bulkAddCards(ownedCards)
                }

                val skippedCount = cardsToAdd.size - addedCount
                val message = if (skippedCount > 0) {
                    "Added $addedCount cards ($skippedCount already existed)"
                } else {
                    "Added $addedCount cards"
                }

                _uiState.value = _uiState.value.copy(
                    showBulkAddModal = false,
                    bulkAddFormState = formState.copy(isLoading = false),
                    bulkAddResult = BulkAddResult(addedCount, skippedCount, message)
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    bulkAddFormState = formState.copy(isLoading = false),
                    bulkAddResult = BulkAddResult(0, 0, "Error: ${e.message}")
                )
            }
        }
    }

    private fun getCardsForBulkAction(action: BulkAddAction, exceptNumbers: String): List<PokemonCard> {
        return when (action) {
            BulkAddAction.FULL_SET -> allPokemonCards

            BulkAddAction.COMMONS -> allPokemonCards.filter { card ->
                card.rarity?.lowercase()?.contains("common") == true &&
                card.rarity.lowercase().contains("uncommon").not()
            }

            BulkAddAction.UNCOMMONS -> allPokemonCards.filter { card ->
                card.rarity?.lowercase()?.contains("uncommon") == true
            }

            BulkAddAction.EXCEPT -> {
                val numbersToExclude = exceptNumbers
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()

                allPokemonCards.filter { card ->
                    card.number !in numbersToExclude
                }
            }
        }
    }
}
