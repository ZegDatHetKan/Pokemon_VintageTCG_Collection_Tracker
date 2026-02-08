package com.pokemonvintage.tracker.ui.screens.missing

import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.local.dao.CardDao
import com.pokemonvintage.tracker.data.local.dao.SetDao
import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.SetCollectionRepository
import com.pokemonvintage.tracker.domain.model.CardRarityCategory
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.MissingCard
import com.pokemonvintage.tracker.domain.model.MissingCardPriority
import com.pokemonvintage.tracker.domain.model.MissingCardsByCollection
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCollection
import com.pokemonvintage.tracker.domain.rules.CollectionFilterUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "MissingCardsForSetVM"

data class MissingCardsForSetUiState(
    val setId: String = "",
    val setName: String = "",
    val missingCards: ImmutableList<MissingCard> = persistentListOf(),
    val missingCardsByCollection: ImmutableList<MissingCardsByCollection> = persistentListOf(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class MissingCardsForSetViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cardDao: CardDao,
    private val setDao: SetDao,
    private val cardRepository: CardRepository,
    private val setCollectionRepository: SetCollectionRepository
) : ViewModel() {

    private val setId: String = savedStateHandle.get<String>("setId") ?: ""

    private val _uiState = MutableStateFlow(MissingCardsForSetUiState(setId = setId))
    val uiState: StateFlow<MissingCardsForSetUiState> = _uiState.asStateFlow()

    init {
        if (setId.isNotEmpty()) {
            loadMissingCardsForSet()
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = "Invalid navigation: missing set ID"
            )
        }
    }

    private fun loadMissingCardsForSet() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)

                // Get set name
                val set = setDao.getSetById(setId)
                val setName = set?.name ?: setId

                // Load collections for this set
                val collections = setCollectionRepository.getCollectionsForSetOnce(setId)

                // Cards not owned at all for this set
                val notOwnedCardInfos = cardDao.getAllMissingCards()
                    .filter { it.setId == setId }

                // Cards with only damaged copies for this set
                val damagedOnlyCardInfos = cardDao.getDamagedOnlyCards()
                    .filter { it.setId == setId }

                // Load card rarities and owned details for collection-aware filtering
                val cardRarities = cardRepository.getCardRaritiesBySet(setId)
                val ownedDetails = cardRepository.getOwnedCardDetailsForSet(setId)

                // Build card info lookup for enriching filter-based missing cards
                val allCards = cardDao.getCardsBySet(setId)
                val cardInfoMap = allCards.associateBy { it.cardId }
                val notOwnedCardIds = notOwnedCardInfos.map { it.cardId }.toSet()
                val damagedOnlyCardIds = damagedOnlyCardInfos.map { it.cardId }.toSet()

                val allMissingCards = mutableListOf<MissingCard>()

                if (collections.isEmpty()) {
                    // No collections — fall back to simple P0 + P1
                    for (info in notOwnedCardInfos) {
                        allMissingCards.add(
                            MissingCard(
                                cardId = info.cardId,
                                cardName = info.cardName,
                                cardNumber = info.cardNumber,
                                setId = info.setId,
                                setName = info.setName,
                                rarity = info.rarity,
                                imageUrl = info.imageUrl,
                                priority = MissingCardPriority.P0_MISSING,
                                reason = "Not owned",
                                targetEdition = null,
                                targetLanguage = null
                            )
                        )
                    }
                    for (info in damagedOnlyCardInfos) {
                        allMissingCards.add(
                            MissingCard(
                                cardId = info.cardId,
                                cardName = info.cardName,
                                cardNumber = info.cardNumber,
                                setId = info.setId,
                                setName = info.setName,
                                rarity = info.rarity,
                                imageUrl = info.imageUrl,
                                priority = MissingCardPriority.P1_DAMAGED_ONLY,
                                reason = "Only damaged copies",
                                targetEdition = null,
                                targetLanguage = null
                            )
                        )
                    }
                } else {
                    // Collection-aware missing card computation
                    for (collection in collections) {
                        // Cards in this collection's rarity subset
                        val matchingCardIds = if (collection.isSubsetAll) {
                            cardRarities.map { it.cardId }.toSet()
                        } else {
                            cardRarities.filter { matchesRaritySubset(it.rarity, collection.cardSubset) }
                                .map { it.cardId }.toSet()
                        }

                        // Cards not owned at all that belong to this collection's subset
                        for (info in notOwnedCardInfos) {
                            if (info.cardId in matchingCardIds) {
                                allMissingCards.add(
                                    MissingCard(
                                        cardId = info.cardId,
                                        cardName = info.cardName,
                                        cardNumber = info.cardNumber,
                                        setId = info.setId,
                                        setName = info.setName,
                                        rarity = info.rarity,
                                        imageUrl = info.imageUrl,
                                        priority = MissingCardPriority.P0_MISSING,
                                        reason = "Not owned",
                                        targetEdition = null,
                                        targetLanguage = null,
                                        collectionId = collection.id,
                                        collectionName = collection.name
                                    )
                                )
                            }
                        }

                        // Damaged-only cards that don't match collection constraints
                        for (info in damagedOnlyCardInfos) {
                            if (info.cardId !in matchingCardIds) continue
                            val hasMatchingCopy = ownedDetails.any { detail ->
                                detail.cardId == info.cardId &&
                                matchesLanguageFilter(detail.language, collection) &&
                                matchesEditionFilter(detail.edition, collection.edition) &&
                                matchesConditionFilter(detail.condition, collection.minCondition)
                            }
                            if (!hasMatchingCopy) {
                                allMissingCards.add(
                                    MissingCard(
                                        cardId = info.cardId,
                                        cardName = info.cardName,
                                        cardNumber = info.cardNumber,
                                        setId = info.setId,
                                        setName = info.setName,
                                        rarity = info.rarity,
                                        imageUrl = info.imageUrl,
                                        priority = MissingCardPriority.P1_DAMAGED_ONLY,
                                        reason = "Only damaged copies",
                                        targetEdition = null,
                                        targetLanguage = null,
                                        collectionId = collection.id,
                                        collectionName = collection.name
                                    )
                                )
                            }
                        }

                        // Cards owned but not matching collection's specific filters
                        val hasFilters = !collection.isLanguageAny || !collection.isEditionAny ||
                            !collection.isConditionAny || !collection.isSubsetAll
                        if (hasFilters) {
                            for (cardRarity in cardRarities) {
                                if (cardRarity.cardId in notOwnedCardIds) continue
                                if (cardRarity.cardId in damagedOnlyCardIds) continue
                                if (cardRarity.cardId !in matchingCardIds) continue

                                val hasMatchingCopy = ownedDetails.any { detail ->
                                    detail.cardId == cardRarity.cardId &&
                                    matchesLanguageFilter(detail.language, collection) &&
                                    matchesEditionFilter(detail.edition, collection.edition) &&
                                    matchesConditionFilter(detail.condition, collection.minCondition)
                                }
                                if (!hasMatchingCopy) {
                                    val cardEntity = cardInfoMap[cardRarity.cardId]
                                    allMissingCards.add(
                                        MissingCard(
                                            cardId = cardRarity.cardId,
                                            cardName = cardEntity?.name ?: "",
                                            cardNumber = cardEntity?.number ?: "",
                                            setId = setId,
                                            setName = setName,
                                            rarity = cardRarity.rarity,
                                            imageUrl = cardEntity?.imageUrl,
                                            priority = MissingCardPriority.P0_MISSING,
                                            reason = "No matching copy",
                                            targetEdition = null,
                                            targetLanguage = null,
                                            collectionId = collection.id,
                                            collectionName = collection.name
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Deduplicate: same card + same collection only once
                val deduplicatedCards = allMissingCards
                    .distinctBy { "${it.cardId}_${it.collectionId}" }

                // Sort by card number
                val sortedCards = deduplicatedCards.sortedBy {
                    it.cardNumber.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
                }

                // Group by collection for display
                val byCollection = if (collections.isNotEmpty()) {
                    sortedCards
                        .filter { it.collectionId != null }
                        .groupBy { it.collectionId!! }
                        .map { (collectionId, cards) ->
                            MissingCardsByCollection(
                                collectionId = collectionId,
                                collectionName = cards.firstOrNull()?.collectionName ?: "",
                                cards = cards.sortedBy {
                                    it.cardNumber.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
                                }
                            )
                        }
                        .sortedBy { group ->
                            collections.indexOfFirst { it.id == group.collectionId }
                        }
                } else {
                    emptyList()
                }

                _uiState.value = MissingCardsForSetUiState(
                    setId = setId,
                    setName = setName,
                    missingCards = sortedCards.toImmutableList(),
                    missingCardsByCollection = byCollection.toImmutableList(),
                    isLoading = false,
                    error = null
                )
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Error loading missing cards for set $setId", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    private fun matchesRaritySubset(rarity: String?, subset: Set<CardRarityCategory>) =
        CollectionFilterUtils.matchesRaritySubset(rarity, subset)

    private fun matchesLanguageFilter(cardLanguage: String, collection: SetCollection) =
        CollectionFilterUtils.matchesLanguageFilter(cardLanguage, collection)

    private fun matchesEditionFilter(cardEdition: String, filter: ProgressEditionFilter) =
        CollectionFilterUtils.matchesEditionFilter(cardEdition, filter)

    private fun matchesConditionFilter(cardCondition: String, minCondition: Condition?) =
        CollectionFilterUtils.matchesConditionFilter(cardCondition, minCondition)

    fun refresh() {
        loadMissingCardsForSet()
    }
}
