package com.pokemonvintage.tracker.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.pokemonvintage.tracker.data.local.dao.BucketOwnershipCount
import com.pokemonvintage.tracker.data.local.dao.CUCardBucketCount
import com.pokemonvintage.tracker.data.local.dao.CardDao
import com.pokemonvintage.tracker.data.local.dao.CardRarityInfo
import com.pokemonvintage.tracker.data.local.dao.CardWithOwnership
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDetail
import com.pokemonvintage.tracker.data.local.dao.SetDao
import com.pokemonvintage.tracker.data.local.entity.CardEntity
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.MasterSetFrame
import com.pokemonvintage.tracker.domain.model.PokemonCard
import com.pokemonvintage.tracker.domain.rules.CollectionRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CardRepositoryImpl @Inject constructor(
    private val cardDao: CardDao,
    private val setDao: SetDao
) : CardRepository {

    companion object {
        private const val PAGE_SIZE = 30
    }

    override fun getCardsBySetPaged(setId: String): Flow<PagingData<PokemonCard>> {
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                enablePlaceholders = false
            ),
            pagingSourceFactory = { cardDao.getCardsBySetPaged(setId) }
        ).flow.map { pagingData ->
            pagingData.map { it.toDomain() }
        }
    }

    override fun searchCardsInSet(setId: String, query: String): Flow<PagingData<PokemonCard>> {
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                enablePlaceholders = false
            ),
            pagingSourceFactory = { cardDao.searchCardsInSet(setId, query) }
        ).flow.map { pagingData ->
            pagingData.map { it.toDomain() }
        }
    }

    override fun getCardById(cardId: String): Flow<PokemonCard?> {
        return cardDao.getCardById(cardId).map { it?.toDomain() }
    }

    override suspend fun getCardCountBySet(setId: String): Int {
        return cardDao.getCardCountBySet(setId)
    }

    override fun getOwnershipBySet(setId: String): Flow<Map<String, CardOwnershipInfo>> {
        return cardDao.getOwnershipBySet(setId).map { ownershipList ->
            ownershipList.associate { it.cardId to CardOwnershipInfo(it.count, it.hasDamaged) }
        }
    }

    override suspend fun getCardIdsBySet(setId: String): List<String> {
        return cardDao.getCardIdsBySet(setId)
    }

    override suspend fun getCardsBySet(setId: String): List<PokemonCard> {
        return cardDao.getCardsBySet(setId).map { it.toDomainSimple() }
    }

    override suspend fun searchCardsBySet(setId: String, query: String): List<PokemonCard> {
        return cardDao.searchCardsBySet(setId, query).map { it.toDomainSimple() }
    }

    override suspend fun getCUCardCountBySet(setId: String): Int {
        return cardDao.getCUCardCountBySet(setId)
    }

    override suspend fun getOwnedCUCardCountBySet(setId: String): Int {
        return cardDao.getOwnedCUCardCountBySet(setId)
    }

    override suspend fun getExtraCUCardCountBySet(setId: String, acceptableConditions: List<String>?): Int {
        return withConditionFilter(acceptableConditions,
            filtered = { cardDao.getExtraCUCardCountBySetFiltered(setId, it) },
            unfiltered = { cardDao.getExtraCUCardCountBySet(setId) }
        )
    }

    override suspend fun computeExtraCUSets(setId: String, acceptableConditions: List<String>?): ExtraCUSetsResult {
        val bucketCounts = withConditionFilter(acceptableConditions,
            filtered = { cardDao.getCUCardsWithBucketCountsFiltered(setId, it) },
            unfiltered = { cardDao.getCUCardsWithBucketCounts(setId) }
        )
        val totalCUCards = cardDao.getCUCardCountBySet(setId)
        return computeExtraCUSetsFromBuckets(bucketCounts, totalCUCards)
    }

    override suspend fun getMissingForNextExtraCUSet(setId: String): List<MissingForExtraCU> {
        val bucketCounts = cardDao.getCUCardsWithBucketCounts(setId)
        val cards = cardDao.getCardsBySet(setId)
        val cardsMap = cards.associateBy { it.cardId }
        val setName = setDao.getSetById(setId)?.name ?: setId

        val cuCardIds = bucketCounts.map { it.cardId }.distinct()
        if (cuCardIds.isEmpty()) {
            return emptyList()
        }

        val bucketData = groupBucketCounts(bucketCounts, includeZeroCounts = true)
        val missingCards = mutableListOf<MissingForExtraCU>()

        for ((bucketKey, cardCounts) in bucketData) {
            val minCount = cuCardIds.minOf { cardCounts[it] ?: 0 }
            val targetCount = minCount + 1

            for (cardId in cuCardIds) {
                val currentCount = cardCounts[cardId] ?: 0
                if (currentCount < targetCount) {
                    val cardEntity = cardsMap[cardId]
                    if (cardEntity != null) {
                        missingCards.add(
                            MissingForExtraCU(
                                cardId = cardId,
                                cardName = cardEntity.name,
                                cardNumber = cardEntity.number,
                                setId = setId,
                                setName = setName,
                                rarity = cardEntity.rarity,
                                imageUrl = cardEntity.imageUrl,
                                bucket = bucketKey,
                                currentCount = currentCount,
                                neededCount = targetCount
                            )
                        )
                    }
                }
            }
        }

        return missingCards.sortedBy { it.cardNumber.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    }

    override suspend fun computeMasterSetFrame(setId: String, totalCards: Int, acceptableConditions: List<String>?): MasterSetFrame? {
        if (totalCards == 0) return null
        val bucketCounts = withConditionFilter(acceptableConditions,
            filtered = { cardDao.getOwnershipByBucketFiltered(setId, it) },
            unfiltered = { cardDao.getOwnershipByBucket(setId) }
        )
        if (bucketCounts.isEmpty()) return null
        return MasterSetFrame.compute(parseBucketOwnership(bucketCounts), totalCards)
    }

    override suspend fun getOwnedMixDistribution(setId: String, acceptableConditions: List<String>?): Map<CollectionRules.CollectionBucket, Int> {
        val bucketCounts = withConditionFilter(acceptableConditions,
            filtered = { cardDao.getOwnershipByBucketFiltered(setId, it) },
            unfiltered = { cardDao.getOwnershipByBucket(setId) }
        )
        return parseBucketOwnership(bucketCounts).map { (key, count) ->
            CollectionRules.CollectionBucket(key.second, key.first) to count
        }.toMap()
    }

    override suspend fun hasDamagedCardsInSet(setId: String): Boolean {
        return cardDao.hasDamagedCardsInSet(setId)
    }

    override suspend fun getOwned1EDCardCountBySet(setId: String, acceptableConditions: List<String>?): Int {
        return withConditionFilter(acceptableConditions,
            filtered = { cardDao.getOwned1EDCardCountBySetFiltered(setId, it) },
            unfiltered = { cardDao.getOwned1EDCardCountBySet(setId) }
        )
    }

    override suspend fun getCUCompletionByBucket(setId: String, acceptableConditions: List<String>?): CUCompletionByBucket {
        val totalCUCards = cardDao.getCUCardCountBySet(setId)
        if (totalCUCards == 0) {
            return CUCompletionByBucket(totalCUCards = 0)
        }
        val bucketCounts = withConditionFilter(acceptableConditions,
            filtered = { cardDao.getCUCardsWithBucketCountsFiltered(setId, it) },
            unfiltered = { cardDao.getCUCardsWithBucketCounts(setId) }
        )
        return computeCUCompletionFromBuckets(bucketCounts, totalCUCards)
    }

    override suspend fun hasBelowConditionCardsInSet(setId: String, acceptableConditions: List<String>): Boolean {
        return cardDao.hasBelowConditionCardsInSet(setId, acceptableConditions)
    }

    override suspend fun getCardRaritiesBySet(setId: String): List<CardRarityInfo> {
        return cardDao.getCardRaritiesBySet(setId)
    }

    override suspend fun getOwnedCardDetailsForSet(setId: String): List<OwnedCardDetail> {
        return cardDao.getOwnedCardDetailsForSet(setId)
    }

    override suspend fun getOwnedCardDetailsBySetIds(setIds: List<String>): Map<String, List<OwnedCardDetail>> {
        if (setIds.isEmpty()) return emptyMap()
        return cardDao.getOwnedCardDetailsBySetIds(setIds)
            .groupBy({ it.setId }) { OwnedCardDetail(it.cardId, it.rarity, it.language, it.edition, it.condition) }
    }

    // ==================== Shared query helpers ====================

    /**
     * Selects between a condition-filtered or unfiltered DAO query
     * based on whether acceptable conditions are provided.
     */
    private inline fun <T> withConditionFilter(
        acceptableConditions: List<String>?,
        filtered: (List<String>) -> T,
        unfiltered: () -> T
    ): T = if (acceptableConditions != null) filtered(acceptableConditions) else unfiltered()

    // ==================== Shared bucket helpers ====================

    /**
     * Parse bucket ownership counts into a typed map, skipping rows with invalid enum values.
     */
    private fun parseBucketOwnership(bucketCounts: List<BucketOwnershipCount>): Map<Pair<Language, Edition>, Int> {
        val result = mutableMapOf<Pair<Language, Edition>, Int>()
        for (bc in bucketCounts) {
            val language = try { Language.valueOf(bc.language) } catch (_: Exception) { continue }
            val edition = try { Edition.valueOf(bc.edition) } catch (_: Exception) { continue }
            result[Pair(language, edition)] = bc.ownedCount
        }
        return result
    }

    /**
     * Group CU card bucket counts into a map of bucket key -> (cardId -> count).
     * @param includeZeroCounts if true, includes entries with count=0 or null (for missing card analysis)
     */
    private fun groupBucketCounts(
        bucketCounts: List<CUCardBucketCount>,
        includeZeroCounts: Boolean = false
    ): Map<String, MutableMap<String, Int>> {
        val bucketData = mutableMapOf<String, MutableMap<String, Int>>()
        for (bc in bucketCounts) {
            if (bc.language != null && bc.edition != null) {
                if (!includeZeroCounts && (bc.count == null || bc.count <= 0)) continue
                val bucketKey = "${bc.language}_${bc.edition}"
                val cardCounts = bucketData.getOrPut(bucketKey) { mutableMapOf() }
                cardCounts[bc.cardId] = (cardCounts[bc.cardId] ?: 0) + (bc.count ?: 0)
            }
        }
        return bucketData
    }

    /**
     * Compute extra CU sets from bucket counts.
     * For each bucket with all CU cards present, extra sets = min(count) - 1.
     */
    private fun computeExtraCUSetsFromBuckets(
        bucketCounts: List<CUCardBucketCount>,
        totalCUCards: Int
    ): ExtraCUSetsResult {
        if (totalCUCards == 0) return ExtraCUSetsResult()

        val allCUCardIds = bucketCounts.map { it.cardId }.distinct()
        val bucketData = groupBucketCounts(bucketCounts)
        val extraCUSetsByBucket = mutableMapOf<String, Int>()

        for ((bucketKey, cardCounts) in bucketData) {
            if (cardCounts.keys.containsAll(allCUCardIds)) {
                val minCount = cardCounts.values.minOrNull() ?: 0
                val extraSets = maxOf(0, minCount - 1)
                if (extraSets > 0) {
                    extraCUSetsByBucket[bucketKey] = extraSets
                }
            }
        }

        return ExtraCUSetsResult(
            extraCUSetsByBucket = extraCUSetsByBucket,
            totalExtraCUSets = extraCUSetsByBucket.values.sum()
        )
    }

    /**
     * Compute CU completion per bucket from bucket counts.
     * Groups owned cards by bucket and computes completion percentage.
     */
    private fun computeCUCompletionFromBuckets(
        bucketCounts: List<CUCardBucketCount>,
        totalCUCards: Int
    ): CUCompletionByBucket {
        val ownedPerBucket = mutableMapOf<String, MutableSet<String>>()
        for (bc in bucketCounts) {
            if (bc.language != null && bc.edition != null && bc.count != null && bc.count > 0) {
                val bucketKey = "${bc.language}_${bc.edition}"
                ownedPerBucket.getOrPut(bucketKey) { mutableSetOf() }.add(bc.cardId)
            }
        }

        val bucketCompletion = mutableMapOf<CollectionRules.CollectionBucket, CUBucketCompletion>()
        for ((bucketKey, cardIds) in ownedPerBucket) {
            val bucket = CollectionRules.parseBucketKey(bucketKey) ?: continue
            val ownedCount = cardIds.size
            val percentage = minOf((ownedCount.toFloat() / totalCUCards) * 100f, 100f)
            val isComplete = ownedCount >= totalCUCards
            bucketCompletion[bucket] = CUBucketCompletion(
                ownedCount = ownedCount,
                percentage = percentage,
                isComplete = isComplete
            )
        }

        return CUCompletionByBucket(
            totalCUCards = totalCUCards,
            bucketCompletion = bucketCompletion
        )
    }

    private fun CardWithOwnership.toDomain(): PokemonCard {
        return PokemonCard(
            cardId = cardId,
            setId = setId,
            number = number,
            name = name,
            imageUrl = imageUrl,
            imageUrlHiRes = imageUrlHiRes,
            rarity = rarity,
            sortKey = sortKey,
            isOwned = isOwned,
            ownedCount = ownedCount,
            promotion = promotion,
            year = year,
            description = description
        )
    }

    private fun CardEntity.toDomainSimple(): PokemonCard {
        return PokemonCard(
            cardId = cardId,
            setId = setId,
            number = number,
            name = name,
            imageUrl = imageUrl,
            imageUrlHiRes = imageUrlHiRes,
            rarity = rarity,
            sortKey = sortKey,
            isOwned = false,
            ownedCount = 0,
            promotion = promotion,
            year = year,
            description = description
        )
    }
}
