package com.pokemonvintage.tracker.data.repository

import androidx.paging.PagingData
import com.pokemonvintage.tracker.data.local.dao.CardRarityInfo
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDetail
import com.pokemonvintage.tracker.domain.model.MasterSetFrame
import com.pokemonvintage.tracker.domain.model.PokemonCard
import com.pokemonvintage.tracker.domain.rules.CollectionRules
import kotlinx.coroutines.flow.Flow

data class CardOwnershipInfo(
    val count: Int,
    val hasDamaged: Boolean
)

interface CardRepository {
    fun getCardsBySetPaged(setId: String): Flow<PagingData<PokemonCard>>
    fun searchCardsInSet(setId: String, query: String): Flow<PagingData<PokemonCard>>
    fun getCardById(cardId: String): Flow<PokemonCard?>
    fun getOwnershipBySet(setId: String): Flow<Map<String, CardOwnershipInfo>>
    suspend fun getCardCountBySet(setId: String): Int
    suspend fun getCardIdsBySet(setId: String): List<String>
    suspend fun getCardsBySet(setId: String): List<PokemonCard>
    suspend fun searchCardsBySet(setId: String, query: String): List<PokemonCard>
    suspend fun getCUCardCountBySet(setId: String): Int
    suspend fun getOwnedCUCardCountBySet(setId: String): Int
    suspend fun getExtraCUCardCountBySet(setId: String, acceptableConditions: List<String>? = null): Int
    suspend fun computeExtraCUSets(setId: String, acceptableConditions: List<String>? = null): ExtraCUSetsResult
    suspend fun getMissingForNextExtraCUSet(setId: String): List<MissingForExtraCU>
    suspend fun computeMasterSetFrame(setId: String, totalCards: Int, acceptableConditions: List<String>? = null): MasterSetFrame?
    suspend fun getOwnedMixDistribution(setId: String, acceptableConditions: List<String>? = null): Map<CollectionRules.CollectionBucket, Int>
    suspend fun hasDamagedCardsInSet(setId: String): Boolean
    suspend fun getCUCompletionByBucket(setId: String, acceptableConditions: List<String>? = null): CUCompletionByBucket
    suspend fun getOwned1EDCardCountBySet(setId: String, acceptableConditions: List<String>? = null): Int
    suspend fun hasBelowConditionCardsInSet(setId: String, acceptableConditions: List<String>): Boolean

    // Collection-aggregated progress queries
    suspend fun getCardRaritiesBySet(setId: String): List<CardRarityInfo>
    suspend fun getOwnedCardDetailsForSet(setId: String): List<OwnedCardDetail>
    suspend fun getOwnedCardDetailsBySetIds(setIds: List<String>): Map<String, List<OwnedCardDetail>>
}

/**
 * CU completion percentage and count per language/edition bucket.
 */
data class CUCompletionByBucket(
    val totalCUCards: Int,
    val bucketCompletion: Map<CollectionRules.CollectionBucket, CUBucketCompletion> = emptyMap()
)

/**
 * CU completion info for a specific bucket.
 */
data class CUBucketCompletion(
    val ownedCount: Int,
    val percentage: Float,
    val isComplete: Boolean
)

/**
 * Result of extra CU sets computation per bucket.
 */
data class ExtraCUSetsResult(
    val extraCUSetsByBucket: Map<String, Int> = emptyMap(),  // bucket key -> extra sets count
    val totalExtraCUSets: Int = 0
)

/**
 * Card missing for the next extra CU set.
 */
data class MissingForExtraCU(
    val cardId: String,
    val cardName: String,
    val cardNumber: String,
    val setId: String,
    val setName: String,
    val rarity: String?,
    val imageUrl: String?,
    val bucket: String,
    val currentCount: Int,
    val neededCount: Int
)
