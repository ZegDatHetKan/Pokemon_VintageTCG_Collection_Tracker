package com.pokemonvintage.tracker.ui.screens.setanalytics

import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.SetCollectionRepository
import com.pokemonvintage.tracker.data.repository.SetRepository
import com.pokemonvintage.tracker.domain.model.CardRarityCategory
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.Region
import com.pokemonvintage.tracker.domain.model.SetCollection
import com.pokemonvintage.tracker.domain.rules.CollectionFilterUtils
import com.pokemonvintage.tracker.domain.rules.ExistenceRulesEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "SetAnalyticsViewModel"

/**
 * Per-collection progress: owned count and total (denominator) for that collection's filters.
 */
data class CollectionProgress(
    val ownedCards: Int = 0,
    val totalCards: Int = 0
) {
    val percentage: Float
        get() = if (totalCards > 0) (ownedCards.toFloat() / totalCards) * 100f else 0f

    val isComplete: Boolean
        get() = ownedCards >= totalCards
}

/**
 * UI state for Set Analytics screen.
 *
 * Shows full set completion bracket and collections list.
 */
data class SetAnalyticsUiState(
    val setId: String = "",
    val setName: String = "",
    val region: Region = Region.WESTERN,
    val totalCards: Int = 0,
    val ownedCards: Int = 0,
    // Aggregated progress across all collections
    val aggregatedTotalCards: Int = 0,
    val aggregatedOwnedCards: Int = 0,
    val collectionCount: Int = 0,
    // Per-collection progress (keyed by collection ID)
    val collectionProgressMap: ImmutableMap<Long, CollectionProgress> = persistentMapOf(),
    // Collections for this set
    val collections: ImmutableList<SetCollection> = persistentListOf(),
    // Add collection sheet
    val showAddCollection: Boolean = false,
    // Edit collection sheet
    val editingCollection: SetCollection? = null,
    // Loading state
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val isJapanese: Boolean
        get() = region.isJapanese ||
            ExistenceRulesEngine.allowedLanguagesForSet(setId, region) == setOf(Language.JAPANESE)

    val displayTitle: String
        get() = if (isJapanese && !setName.startsWith("[JP]")) "[JP] $setName" else setName

    val hasCollections: Boolean
        get() = collectionCount > 0

    /** Effective total: aggregated across collections when they exist, else raw totalCards. */
    val effectiveTotalCards: Int
        get() = if (hasCollections) aggregatedTotalCards else totalCards

    /** Effective owned: aggregated across collections when they exist, else raw ownedCards. */
    val effectiveOwnedCards: Int
        get() = if (hasCollections) aggregatedOwnedCards else ownedCards

    val fullSetPercentage: Float
        get() = if (effectiveTotalCards > 0) (effectiveOwnedCards.toFloat() / effectiveTotalCards) * 100f else 0f

    val isFullSetComplete: Boolean
        get() = effectiveOwnedCards >= effectiveTotalCards
}

@HiltViewModel
class SetAnalyticsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val setRepository: SetRepository,
    private val setCollectionRepository: SetCollectionRepository,
    private val cardRepository: CardRepository
) : ViewModel() {

    private val setId: String = savedStateHandle.get<String>("setId") ?: ""

    private val _uiState = MutableStateFlow(SetAnalyticsUiState(setId = setId))
    val uiState: StateFlow<SetAnalyticsUiState> = _uiState.asStateFlow()

    init {
        loadSetAnalytics()
        ensureAndLoadCollections()
    }

    private fun ensureAndLoadCollections() {
        viewModelScope.launch {
            setCollectionRepository.ensureDefaultCollection(setId)
            setCollectionRepository.getCollectionsForSet(setId).collect { collections ->
                _uiState.value = _uiState.value.copy(collections = collections.toImmutableList())
                recomputeAggregatedProgress(collections)
            }
        }
    }

    private fun recomputeAggregatedProgress(collections: List<SetCollection>) {
        viewModelScope.launch {
            val state = _uiState.value
            if (collections.isEmpty() || state.totalCards == 0) {
                _uiState.value = state.copy(
                    aggregatedTotalCards = 0,
                    aggregatedOwnedCards = 0,
                    collectionCount = 0,
                    collectionProgressMap = persistentMapOf()
                )
                return@launch
            }
            val result = computeCollectionAggregatedProgress(
                setId, state.totalCards, collections
            )
            _uiState.value = _uiState.value.copy(
                aggregatedTotalCards = result.totalTargetCards,
                aggregatedOwnedCards = result.totalOwnedMatchingCards,
                collectionCount = collections.size,
                collectionProgressMap = result.perCollectionProgress.toImmutableMap()
            )
        }
    }

    private data class AggregatedProgressResult(
        val totalTargetCards: Int,
        val totalOwnedMatchingCards: Int,
        val perCollectionProgress: Map<Long, CollectionProgress>
    )

    private suspend fun computeCollectionAggregatedProgress(
        setId: String,
        setTotalCards: Int,
        collections: List<SetCollection>
    ): AggregatedProgressResult {
        val cardRarities = cardRepository.getCardRaritiesBySet(setId)
        val ownedDetails = cardRepository.getOwnedCardDetailsForSet(setId)

        var totalTargetCards = 0
        var totalOwnedMatchingCards = 0
        val progressMap = mutableMapOf<Long, CollectionProgress>()

        for (collection in collections) {
            val matchingCardIds = if (collection.isSubsetAll) {
                cardRarities.map { it.cardId }.toSet()
            } else {
                cardRarities.filter { CollectionFilterUtils.matchesRaritySubset(it.rarity, collection.cardSubset) }
                    .map { it.cardId }.toSet()
            }
            totalTargetCards += matchingCardIds.size

            val ownedMatchingCards = ownedDetails
                .filter { detail ->
                    detail.cardId in matchingCardIds &&
                    CollectionFilterUtils.matchesLanguageFilter(detail.language, collection) &&
                    CollectionFilterUtils.matchesEditionFilter(detail.edition, collection.edition) &&
                    CollectionFilterUtils.matchesConditionFilter(detail.condition, collection.minCondition)
                }
                .map { it.cardId }
                .distinct()
            totalOwnedMatchingCards += ownedMatchingCards.size

            progressMap[collection.id] = CollectionProgress(
                ownedCards = ownedMatchingCards.size,
                totalCards = matchingCardIds.size
            )
        }

        return AggregatedProgressResult(totalTargetCards, totalOwnedMatchingCards, progressMap)
    }

    fun showAddCollectionSheet() {
        _uiState.value = _uiState.value.copy(showAddCollection = true)
    }

    fun closeAddCollectionSheet() {
        _uiState.value = _uiState.value.copy(showAddCollection = false)
    }

    fun moveCollectionUp(collectionId: Long) {
        viewModelScope.launch {
            val collections = _uiState.value.collections
            val index = collections.indexOfFirst { it.id == collectionId }
            if (index > 0) {
                setCollectionRepository.swapCollectionOrder(collections[index], collections[index - 1])
            }
        }
    }

    fun moveCollectionDown(collectionId: Long) {
        viewModelScope.launch {
            val collections = _uiState.value.collections
            val index = collections.indexOfFirst { it.id == collectionId }
            if (index >= 0 && index < collections.size - 1) {
                setCollectionRepository.swapCollectionOrder(collections[index], collections[index + 1])
            }
        }
    }

    fun addCollection(
        name: String,
        languages: Set<Language>,
        edition: ProgressEditionFilter,
        minCondition: Condition?,
        cardSubset: Set<CardRarityCategory>
    ) {
        viewModelScope.launch {
            setCollectionRepository.addCollection(
                SetCollection(
                    setId = setId,
                    name = name.ifBlank { "Collection" },
                    languages = languages,
                    edition = edition,
                    minCondition = minCondition,
                    cardSubset = cardSubset,
                    isDefault = false
                )
            )
            _uiState.value = _uiState.value.copy(showAddCollection = false)
        }
    }

    fun showEditCollectionSheet(collection: SetCollection) {
        _uiState.value = _uiState.value.copy(editingCollection = collection)
    }

    fun closeEditCollectionSheet() {
        _uiState.value = _uiState.value.copy(editingCollection = null)
    }

    fun updateCollection(
        collectionId: Long,
        name: String,
        languages: Set<Language>,
        edition: ProgressEditionFilter,
        minCondition: Condition?,
        cardSubset: Set<CardRarityCategory>
    ) {
        viewModelScope.launch {
            val existing = _uiState.value.collections.find { it.id == collectionId } ?: return@launch
            setCollectionRepository.updateCollection(
                existing.copy(
                    name = name.ifBlank { "Collection" },
                    languages = languages,
                    edition = edition,
                    minCondition = minCondition,
                    cardSubset = cardSubset
                )
            )
            _uiState.value = _uiState.value.copy(editingCollection = null)
        }
    }

    fun deleteCollection(collectionId: Long) {
        viewModelScope.launch {
            setCollectionRepository.deleteCollection(collectionId)
            _uiState.value = _uiState.value.copy(editingCollection = null)
        }
    }

    private fun loadSetAnalytics() {
        viewModelScope.launch {
            try {
                val set = setRepository.getSetById(setId) ?: run {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Set not found"
                    )
                    return@launch
                }

                _uiState.value = SetAnalyticsUiState(
                    setId = setId,
                    setName = set.name,
                    region = set.region,
                    totalCards = set.totalCards,
                    ownedCards = set.ownedCards,
                    isLoading = false,
                    error = null
                )
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Error loading set analytics", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }
}
