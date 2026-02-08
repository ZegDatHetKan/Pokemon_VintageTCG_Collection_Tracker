package com.pokemonvintage.tracker.ui.screens.missing

import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.local.dao.CardDao
import com.pokemonvintage.tracker.data.local.dao.MissingCardInfo
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDetail
import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.SetCollectionRepository
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.MissingCard
import com.pokemonvintage.tracker.domain.model.MissingCardPriority
import com.pokemonvintage.tracker.domain.model.MissingCardsByPriority
import com.pokemonvintage.tracker.domain.model.MissingCardsBySet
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

private const val TAG = "MissingCardsViewModel"

/**
 * Represents a set with missing cards for the Hunt List.
 */
data class SetWithMissingCount(
    val setId: String,
    val setName: String,
    val missingCount: Int
)

data class MissingCardsUiState(
    val missingCardsByPriority: ImmutableList<MissingCardsByPriority> = persistentListOf(),
    val setsWithMissingCards: ImmutableList<SetWithMissingCount> = persistentListOf(),
    val totalMissingCount: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class MissingCardsViewModel @Inject constructor(
    private val cardDao: CardDao,
    private val cardRepository: CardRepository,
    private val setCollectionRepository: SetCollectionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MissingCardsUiState())
    val uiState: StateFlow<MissingCardsUiState> = _uiState.asStateFlow()

    init {
        loadMissingCards()
    }

    private fun loadMissingCards() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)

                val allCollections = setCollectionRepository.getAllCollections()
                val collectionsBySet = allCollections.groupBy { it.setId }

                val notOwnedCardInfos = cardDao.getAllMissingCards()
                val damagedOnlyCardInfos = cardDao.getDamagedOnlyCards()

                // Batch-load owned details for all sets that need them
                val ownedDetailsBySet = batchLoadOwnedDetails(
                    damagedOnlyCardInfos.map { it.setId }.distinct(),
                    collectionsBySet.keys
                )

                val missingCards = computeNotOwnedMissingCards(notOwnedCardInfos, collectionsBySet)
                val damagedOnlyCards = computeDamagedOnlyMissingCards(damagedOnlyCardInfos, collectionsBySet, ownedDetailsBySet)
                val collectionMissingCards = computeCollectionFilteredMissing(
                    collectionsBySet, ownedDetailsBySet, notOwnedCardInfos, damagedOnlyCardInfos
                )

                val result = groupAndDeduplicateMissing(missingCards, damagedOnlyCards, collectionMissingCards)

                _uiState.value = MissingCardsUiState(
                    missingCardsByPriority = result.groupedCards.toImmutableList(),
                    setsWithMissingCards = result.setsWithMissing.toImmutableList(),
                    totalMissingCount = result.totalCount,
                    isLoading = false,
                    error = null
                )
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Error loading missing cards", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    /**
     * Batch-load owned card details for all sets that need them
     * using a single query instead of N+1 individual queries.
     */
    private suspend fun batchLoadOwnedDetails(
        damagedOnlySetIds: List<String>,
        collectionSetIds: Set<String>
    ): Map<String, List<OwnedCardDetail>> {
        val allSetIds = (damagedOnlySetIds + collectionSetIds).distinct()
        return cardRepository.getOwnedCardDetailsBySetIds(allSetIds)
    }

    /**
     * Compute missing cards that are not owned at all.
     */
    private fun computeNotOwnedMissingCards(
        notOwnedCardInfos: List<MissingCardInfo>,
        collectionsBySet: Map<String, List<SetCollection>>
    ): List<MissingCard> {
        val missingCards = mutableListOf<MissingCard>()
        for (info in notOwnedCardInfos) {
            val collections = collectionsBySet[info.setId]
            if (collections.isNullOrEmpty()) {
                missingCards.add(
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
            } else {
                for (collection in collections) {
                    if (cardMatchesSubset(info.rarity, collection)) {
                        missingCards.add(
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
            }
        }
        return missingCards
    }

    /**
     * Compute damaged-only cards: cards owned but only in damaged condition.
     */
    private fun computeDamagedOnlyMissingCards(
        damagedOnlyCardInfos: List<MissingCardInfo>,
        collectionsBySet: Map<String, List<SetCollection>>,
        ownedDetailsBySet: Map<String, List<OwnedCardDetail>>
    ): List<MissingCard> {
        val damagedOnlyCards = mutableListOf<MissingCard>()
        for (info in damagedOnlyCardInfos) {
            val collections = collectionsBySet[info.setId]
            val ownedDetails = ownedDetailsBySet[info.setId] ?: emptyList()

            if (collections.isNullOrEmpty()) {
                damagedOnlyCards.add(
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
            } else {
                for (collection in collections) {
                    if (!cardMatchesSubset(info.rarity, collection)) continue

                    val hasMatchingCopy = ownedDetails.any { detail ->
                        detail.cardId == info.cardId &&
                        matchesLanguageFilter(detail.language, collection) &&
                        matchesEditionFilter(detail.edition, collection.edition) &&
                        matchesConditionFilter(detail.condition, collection.minCondition)
                    }

                    if (!hasMatchingCopy) {
                        damagedOnlyCards.add(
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
            }
        }
        return damagedOnlyCards
    }

    /**
     * Compute collection-filtered missing cards: owned cards that don't satisfy
     * specific collection constraints (language/edition/condition).
     */
    private suspend fun computeCollectionFilteredMissing(
        collectionsBySet: Map<String, List<SetCollection>>,
        ownedDetailsBySet: Map<String, List<OwnedCardDetail>>,
        notOwnedCardInfos: List<MissingCardInfo>,
        damagedOnlyCardInfos: List<MissingCardInfo>
    ): List<MissingCard> {
        val collectionMissingCards = mutableListOf<MissingCard>()

        for ((setId, collections) in collectionsBySet) {
            val hasFilteredCollections = collections.any { c ->
                !c.isLanguageAny || !c.isEditionAny || !c.isConditionAny || !c.isSubsetAll
            }
            if (!hasFilteredCollections) continue

            val cardRarities = cardRepository.getCardRaritiesBySet(setId)
            val ownedDetails = ownedDetailsBySet[setId] ?: emptyList()
            val allCards = cardDao.getCardsBySet(setId)
            val cardInfoMap = allCards.associateBy { it.cardId }
            val setName = notOwnedCardInfos.firstOrNull { it.setId == setId }?.setName
                ?: damagedOnlyCardInfos.firstOrNull { it.setId == setId }?.setName
                ?: setId

            val notOwnedCardIds = notOwnedCardInfos.filter { it.setId == setId }.map { it.cardId }.toSet()
            val damagedOnlyCardIds = damagedOnlyCardInfos.filter { it.setId == setId }.map { it.cardId }.toSet()

            for (collection in collections) {
                val matchingCards = if (collection.isSubsetAll) {
                    cardRarities
                } else {
                    cardRarities.filter { CollectionFilterUtils.matchesRaritySubset(it.rarity, collection.cardSubset) }
                }

                for (cardInfo in matchingCards) {
                    if (cardInfo.cardId in notOwnedCardIds) continue
                    if (cardInfo.cardId in damagedOnlyCardIds) continue

                    val hasMatchingCopy = ownedDetails.any { detail ->
                        detail.cardId == cardInfo.cardId &&
                        matchesLanguageFilter(detail.language, collection) &&
                        matchesEditionFilter(detail.edition, collection.edition) &&
                        matchesConditionFilter(detail.condition, collection.minCondition)
                    }

                    if (!hasMatchingCopy) {
                        val cardEntity = cardInfoMap[cardInfo.cardId]
                        collectionMissingCards.add(
                            MissingCard(
                                cardId = cardInfo.cardId,
                                cardName = cardEntity?.name ?: "",
                                cardNumber = cardEntity?.number ?: "",
                                setId = setId,
                                setName = setName,
                                rarity = cardInfo.rarity,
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

        return collectionMissingCards
    }

    /**
     * Result container for grouped and deduplicated missing cards.
     */
    private data class MissingCardsResult(
        val groupedCards: List<MissingCardsByPriority>,
        val setsWithMissing: List<SetWithMissingCount>,
        val totalCount: Int
    )

    /**
     * Deduplicate and group missing cards by priority and set.
     */
    private fun groupAndDeduplicateMissing(
        missingCards: List<MissingCard>,
        damagedOnlyCards: List<MissingCard>,
        collectionMissingCards: List<MissingCard>
    ): MissingCardsResult {
        val allP0 = missingCards + collectionMissingCards
        val deduplicatedP0 = allP0.distinctBy { "${it.cardId}_${it.collectionId}" }

        val groupedCards = listOf(
            MissingCardsByPriority(MissingCardPriority.P0_MISSING, groupBySet(deduplicatedP0)),
            MissingCardsByPriority(MissingCardPriority.P1_DAMAGED_ONLY, groupBySet(damagedOnlyCards)),
            MissingCardsByPriority(MissingCardPriority.P2_UPGRADE_NEAR_TARGET, emptyList()),
            MissingCardsByPriority(MissingCardPriority.P3_EXTRA_SETS, emptyList())
        ).filter { it.cardsBySet.isNotEmpty() }

        val totalCount = groupedCards.sumOf { it.count }

        val allMissingCards = deduplicatedP0 + damagedOnlyCards
        val setsWithMissing = allMissingCards
            .groupBy { it.setId }
            .map { (setId, cards) ->
                SetWithMissingCount(
                    setId = setId,
                    setName = cards.firstOrNull()?.setName ?: setId,
                    missingCount = cards.map { it.cardId }.distinct().size
                )
            }
            .filter { it.missingCount > 0 }
            .sortedByDescending { it.missingCount }

        return MissingCardsResult(groupedCards, setsWithMissing, totalCount)
    }

    /**
     * Group cards by set, maintaining card order within each set.
     */
    private fun groupBySet(cards: List<MissingCard>): List<MissingCardsBySet> {
        return cards
            .groupBy { it.setId }
            .map { (setId, setCards) ->
                MissingCardsBySet(
                    setId = setId,
                    setName = setCards.firstOrNull()?.setName ?: setId,
                    cards = setCards
                )
            }
    }

    private fun cardMatchesSubset(rarity: String?, collection: SetCollection) =
        CollectionFilterUtils.cardMatchesSubset(rarity, collection)

    private fun matchesLanguageFilter(cardLanguage: String, collection: SetCollection) =
        CollectionFilterUtils.matchesLanguageFilter(cardLanguage, collection)

    private fun matchesEditionFilter(cardEdition: String, filter: ProgressEditionFilter) =
        CollectionFilterUtils.matchesEditionFilter(cardEdition, filter)

    private fun matchesConditionFilter(cardCondition: String, minCondition: Condition?) =
        CollectionFilterUtils.matchesConditionFilter(cardCondition, minCondition)

    fun refresh() {
        loadMissingCards()
    }
}
