package com.pokemonvintage.tracker.ui.screens.tradables

import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.local.dao.CardDao
import com.pokemonvintage.tracker.data.local.dao.CardRarityInfo
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDao
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDetail
import com.pokemonvintage.tracker.data.local.dao.TradableCardInfo
import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.CollectionProgressSettingsRepository
import com.pokemonvintage.tracker.data.repository.SetCollectionRepository
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.MissingCard
import com.pokemonvintage.tracker.domain.model.MissingCardPriority
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCollection
import com.pokemonvintage.tracker.domain.rules.CollectionFilterUtils
import com.pokemonvintage.tracker.domain.model.TradableCard
import com.pokemonvintage.tracker.domain.model.TradablesBySet
import com.pokemonvintage.tracker.ui.screens.missing.SetWithMissingCount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "TradablesViewModel"

enum class TradeTab { TRADE, MISS }

data class TradablesUiState(
    val selectedTab: TradeTab = TradeTab.TRADE,
    val tradablesBySet: ImmutableList<TradablesBySet> = persistentListOf(),
    val totalTradableCount: Int = 0,
    val totalKeptCount: Int = 0,
    val setsWithMissingCards: ImmutableList<SetWithMissingCount> = persistentListOf(),
    val totalMissingCount: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null,
    val isGridView: Boolean = false
)

@HiltViewModel
class TradablesViewModel @Inject constructor(
    private val ownedCardDao: OwnedCardDao,
    private val cardDao: CardDao,
    private val cardRepository: CardRepository,
    private val setCollectionRepository: SetCollectionRepository,
    private val settingsRepository: CollectionProgressSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TradablesUiState())
    val uiState: StateFlow<TradablesUiState> = _uiState.asStateFlow()

    init {
        loadViewPreference()
        loadData()
    }

    private fun loadViewPreference() {
        viewModelScope.launch {
            val settings = settingsRepository.getSettingsOnce()
            _uiState.value = _uiState.value.copy(isGridView = settings.tradeGridViewEnabled)
        }
    }

    fun toggleViewMode() {
        val newValue = !_uiState.value.isGridView
        _uiState.value = _uiState.value.copy(isGridView = newValue)
        viewModelScope.launch {
            settingsRepository.setTradeGridViewEnabled(newValue)
        }
    }

    fun onTabSelected(tab: TradeTab) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)

                // Load all collections grouped by setId (shared between trade and miss)
                val allCollections = setCollectionRepository.getAllCollections()
                val collectionsBySet = allCollections.groupBy { it.setId }

                // --- Tradables ---
                val cardsWithDuplicates = ownedCardDao.getCardsWithDuplicates()
                val rarityCache = mutableMapOf<String, List<CardRarityInfo>>()

                val tradableCards = cardsWithDuplicates
                    .groupBy { it.cardId }
                    .mapNotNull { (_, copies) ->
                        computeTradableCard(copies, collectionsBySet, rarityCache)
                    }

                val totalTradable = tradableCards.sumOf { it.tradableCount }
                val totalKept = tradableCards.size

                val bySet = tradableCards
                    .groupBy { it.setId }
                    .map { (setId, cards) ->
                        TradablesBySet(
                            setId = setId,
                            setName = cards.first().setName,
                            tradableCards = cards,
                            totalTradableCount = cards.sumOf { it.tradableCount }
                        )
                    }

                // --- Missing Cards ---
                val setsWithMissing = loadMissingCardsSummary(collectionsBySet)
                val totalMissing = setsWithMissing.sumOf { it.missingCount }

                _uiState.value = TradablesUiState(
                    selectedTab = _uiState.value.selectedTab,
                    tradablesBySet = bySet.toImmutableList(),
                    totalTradableCount = totalTradable,
                    totalKeptCount = totalKept,
                    setsWithMissingCards = setsWithMissing.toImmutableList(),
                    totalMissingCount = totalMissing,
                    isLoading = false,
                    error = null
                )
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Error loading trade data", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    private suspend fun loadMissingCardsSummary(
        collectionsBySet: Map<String, List<SetCollection>>
    ): List<SetWithMissingCount> {
        // Cards not owned at all
        val notOwnedCardInfos = cardDao.getAllMissingCards()
        val notOwnedCards = mutableListOf<MissingCard>()
        for (info in notOwnedCardInfos) {
            val collections = collectionsBySet[info.setId]
            if (collections.isNullOrEmpty()) {
                notOwnedCards.add(MissingCard(
                    cardId = info.cardId, cardName = info.cardName,
                    cardNumber = info.cardNumber, setId = info.setId,
                    setName = info.setName, rarity = info.rarity,
                    imageUrl = info.imageUrl,
                    priority = MissingCardPriority.P0_MISSING,
                    reason = "Not owned",
                    targetEdition = null, targetLanguage = null
                ))
            } else {
                for (collection in collections) {
                    if (cardMatchesSubset(info.rarity, collection)) {
                        notOwnedCards.add(MissingCard(
                            cardId = info.cardId, cardName = info.cardName,
                            cardNumber = info.cardNumber, setId = info.setId,
                            setName = info.setName, rarity = info.rarity,
                            imageUrl = info.imageUrl,
                            priority = MissingCardPriority.P0_MISSING,
                            reason = "Not owned",
                            targetEdition = null, targetLanguage = null,
                            collectionId = collection.id, collectionName = collection.name
                        ))
                    }
                }
            }
        }

        // Cards only in damaged condition
        val damagedOnlyCardInfos = cardDao.getDamagedOnlyCards()
        val damagedOnlyCards = mutableListOf<MissingCard>()
        val damagedOnlySetIds = damagedOnlyCardInfos.map { it.setId }.distinct()
        val ownedDetailsBySet = mutableMapOf<String, List<OwnedCardDetail>>()
        for (setId in damagedOnlySetIds) {
            ownedDetailsBySet[setId] = cardRepository.getOwnedCardDetailsForSet(setId)
        }
        for (info in damagedOnlyCardInfos) {
            val collections = collectionsBySet[info.setId]
            val ownedDetails = ownedDetailsBySet[info.setId] ?: emptyList()
            if (collections.isNullOrEmpty()) {
                damagedOnlyCards.add(MissingCard(
                    cardId = info.cardId, cardName = info.cardName,
                    cardNumber = info.cardNumber, setId = info.setId,
                    setName = info.setName, rarity = info.rarity,
                    imageUrl = info.imageUrl,
                    priority = MissingCardPriority.P1_DAMAGED_ONLY,
                    reason = "Only damaged copies",
                    targetEdition = null, targetLanguage = null
                ))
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
                        damagedOnlyCards.add(MissingCard(
                            cardId = info.cardId, cardName = info.cardName,
                            cardNumber = info.cardNumber, setId = info.setId,
                            setName = info.setName, rarity = info.rarity,
                            imageUrl = info.imageUrl,
                            priority = MissingCardPriority.P1_DAMAGED_ONLY,
                            reason = "Only damaged copies",
                            targetEdition = null, targetLanguage = null,
                            collectionId = collection.id, collectionName = collection.name
                        ))
                    }
                }
            }
        }

        // Collection-filter-based missing cards
        val setsWithCollections = collectionsBySet.keys
        val collectionMissingCards = mutableListOf<MissingCard>()
        for (setId in setsWithCollections) {
            val collections = collectionsBySet[setId] ?: continue
            val hasFilteredCollections = collections.any { c ->
                !c.isLanguageAny || !c.isEditionAny || !c.isConditionAny || !c.isSubsetAll
            }
            if (!hasFilteredCollections) continue
            val cardRarities = cardRepository.getCardRaritiesBySet(setId)
            val ownedDetails = ownedDetailsBySet.getOrPut(setId) {
                cardRepository.getOwnedCardDetailsForSet(setId)
            }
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
                        collectionMissingCards.add(MissingCard(
                            cardId = cardInfo.cardId, cardName = cardEntity?.name ?: "",
                            cardNumber = cardEntity?.number ?: "", setId = setId,
                            setName = setName, rarity = cardInfo.rarity,
                            imageUrl = cardEntity?.imageUrl,
                            priority = MissingCardPriority.P0_MISSING,
                            reason = "No matching copy",
                            targetEdition = null, targetLanguage = null,
                            collectionId = collection.id, collectionName = collection.name
                        ))
                    }
                }
            }
        }

        val allNotOwned = notOwnedCards + collectionMissingCards
        val deduplicatedNotOwned = allNotOwned.distinctBy { "${it.cardId}_${it.collectionId}" }
        val allMissingCards = deduplicatedNotOwned + damagedOnlyCards

        return allMissingCards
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
    }

    private fun cardMatchesSubset(rarity: String?, collection: SetCollection) =
        CollectionFilterUtils.cardMatchesSubset(rarity, collection)

    private fun matchesLanguageFilter(cardLanguage: String, collection: SetCollection) =
        CollectionFilterUtils.matchesLanguageFilter(cardLanguage, collection)

    private fun matchesEditionFilter(cardEdition: String, filter: ProgressEditionFilter) =
        CollectionFilterUtils.matchesEditionFilter(cardEdition, filter)

    private fun matchesConditionFilter(cardCondition: String, minCondition: Condition?) =
        CollectionFilterUtils.matchesConditionFilter(cardCondition, minCondition)

    private suspend fun computeTradableCard(
        copies: List<TradableCardInfo>,
        collectionsBySet: Map<String, List<SetCollection>>,
        rarityCache: MutableMap<String, List<CardRarityInfo>>
    ): TradableCard? {
        if (copies.isEmpty()) return null

        val totalCount = copies.sumOf { it.count }
        if (totalCount <= 1) return null

        val setId = copies.first().setId
        val cardId = copies.first().cardId
        val collections = collectionsBySet[setId]

        val copiesNeeded = if (collections.isNullOrEmpty()) {
            1
        } else {
            val cardRarities = rarityCache.getOrPut(setId) {
                cardRepository.getCardRaritiesBySet(setId)
            }
            val cardRarity = cardRarities.firstOrNull { it.cardId == cardId }?.rarity

            var needed = 0
            for (collection in collections) {
                val inSubset = if (collection.isSubsetAll) {
                    true
                } else {
                    cardRarity != null && CollectionFilterUtils.matchesRaritySubset(cardRarity, collection.cardSubset)
                }
                if (inSubset) {
                    needed++
                }
            }
            maxOf(needed, 1)
        }

        val tradableCount = totalCount - copiesNeeded
        if (tradableCount <= 0) return null

        val sortedCopies = copies.sortedWith(
            compareByDescending<TradableCardInfo> { it.isGraded }
                .thenByDescending { getEditionPriority(it.edition) }
                .thenByDescending { getConditionPriority(it.condition) }
        )

        val bestCopy = sortedCopies.first()

        return TradableCard(
            cardId = bestCopy.cardId,
            cardName = bestCopy.cardName,
            cardNumber = bestCopy.cardNumber,
            setId = bestCopy.setId,
            setName = bestCopy.setName,
            rarity = bestCopy.rarity,
            imageUrl = bestCopy.imageUrl,
            sortKey = bestCopy.sortKey,
            keptEdition = formatEdition(bestCopy.edition),
            keptLanguage = bestCopy.language,
            keptCondition = formatCondition(bestCopy.condition),
            keptIsGraded = bestCopy.isGraded,
            keptGradingCompany = bestCopy.gradingCompany,
            keptGrade = bestCopy.grade,
            tradableCount = tradableCount
        )
    }

    private fun getEditionPriority(edition: String): Int {
        return when (edition) {
            "FIRST_EDITION" -> 3
            "SHADOWLESS" -> 2
            "UNLIMITED" -> 1
            else -> 0
        }
    }

    private fun getConditionPriority(condition: String): Int {
        return when (condition) {
            "MINT" -> 6
            "NEAR_MINT" -> 5
            "LIGHT_PLAYED" -> 4
            "MODERATE_PLAYED" -> 3
            "HEAVY_PLAYED" -> 2
            "DAMAGED" -> 1
            else -> 0
        }
    }

    private fun formatEdition(edition: String): String {
        return when (edition) {
            "FIRST_EDITION" -> "1st Ed"
            "SHADOWLESS" -> "Shadowless"
            "UNLIMITED" -> ""
            else -> ""
        }
    }

    private fun formatCondition(condition: String): String {
        return when (condition) {
            "MINT" -> "Mint"
            "NEAR_MINT" -> "Near Mint"
            "LIGHT_PLAYED" -> "Light Played"
            "MODERATE_PLAYED" -> "Moderate Played"
            "HEAVY_PLAYED" -> "Heavy Played"
            "DAMAGED" -> "Damaged"
            else -> condition
        }
    }

    fun refresh() {
        loadData()
    }
}
