package com.pokemonvintage.tracker.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pokemonvintage.tracker.data.local.entity.CardEntity
import kotlinx.coroutines.flow.Flow

data class CardWithOwnership(
    val cardId: String,
    val setId: String,
    val number: String,
    val name: String,
    val imageUrl: String?,
    val imageUrlHiRes: String?,
    val rarity: String?,
    val sortKey: Int,
    val isOwned: Boolean,
    val ownedCount: Int,
    val promotion: String? = null,
    val year: Int? = null,
    val description: String? = null
)

data class CardOwnership(
    val cardId: String,
    val count: Int,
    val hasDamaged: Boolean = false
)

@Dao
interface CardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<CardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardEntity)

    @Query("""
        SELECT c.*, 0 as isOwned, 0 as ownedCount
        FROM cards c
        WHERE c.setId = :setId
        ORDER BY c.sortKey ASC
    """)
    fun getCardsBySetPaged(setId: String): PagingSource<Int, CardWithOwnership>

    @Query("""
        SELECT c.*, 0 as isOwned, 0 as ownedCount
        FROM cards c
        WHERE c.setId = :setId
        AND (c.name LIKE '%' || :query || '%' OR c.number LIKE '%' || :query || '%')
        ORDER BY c.sortKey ASC
    """)
    fun searchCardsInSet(setId: String, query: String): PagingSource<Int, CardWithOwnership>

    @Query("""
        SELECT oc.cardId,
               SUM(oc.count) as count,
               MAX(CASE WHEN oc.condition IN ('HEAVY_PLAYED', 'DAMAGED') THEN 1 ELSE 0 END) as hasDamaged
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        WHERE c.setId = :setId
        GROUP BY oc.cardId
    """)
    fun getOwnershipBySet(setId: String): Flow<List<CardOwnership>>

    @Query("""
        SELECT c.*,
        CASE WHEN EXISTS(SELECT 1 FROM owned_cards oc WHERE oc.cardId = c.cardId) THEN 1 ELSE 0 END as isOwned,
        COALESCE((SELECT SUM(oc.count) FROM owned_cards oc WHERE oc.cardId = c.cardId), 0) as ownedCount
        FROM cards c
        WHERE c.cardId = :cardId
    """)
    fun getCardById(cardId: String): Flow<CardWithOwnership?>

    @Query("SELECT COUNT(*) FROM cards WHERE setId = :setId")
    suspend fun getCardCountBySet(setId: String): Int

    @Query("""
        SELECT c.* FROM cards c
        WHERE c.setId = :setId
        AND NOT EXISTS(SELECT 1 FROM owned_cards oc WHERE oc.cardId = c.cardId)
        ORDER BY c.sortKey ASC
    """)
    fun getMissingCardsBySet(setId: String): Flow<List<CardEntity>>

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun getTotalCardCount(): Int

    @Query("DELETE FROM cards")
    suspend fun deleteAllCards()

    @Query("UPDATE cards SET imageUrl = :imageUrl, imageUrlHiRes = :imageUrlHiRes WHERE cardId = :cardId")
    suspend fun updateCardImages(cardId: String, imageUrl: String?, imageUrlHiRes: String?)

    @Query("""
        SELECT c.cardId
        FROM cards c
        WHERE c.setId = :setId
        ORDER BY c.sortKey ASC
    """)
    suspend fun getCardIdsBySet(setId: String): List<String>

    @Query("""
        SELECT * FROM cards
        WHERE setId = :setId
        ORDER BY sortKey ASC
    """)
    suspend fun getCardsBySet(setId: String): List<CardEntity>

    @Query("""
        SELECT * FROM cards
        WHERE setId = :setId
        AND (name LIKE '%' || :query || '%' OR number LIKE '%' || :query || '%')
        ORDER BY sortKey ASC
    """)
    suspend fun searchCardsBySet(setId: String, query: String): List<CardEntity>

    /**
     * Get count of Common/Uncommon cards in a set.
     */
    @Query("""
        SELECT COUNT(*) FROM cards
        WHERE setId = :setId
        AND (rarity IN ('Common', 'Uncommon', 'C', 'U') OR rarity LIKE '%common%' OR rarity LIKE '%uncommon%')
    """)
    suspend fun getCUCardCountBySet(setId: String): Int

    /**
     * Get count of owned Common/Uncommon cards in a set.
     * Note: This counts distinct cards, not considering duplicates.
     */
    @Query("""
        SELECT COUNT(DISTINCT c.cardId) FROM cards c
        INNER JOIN owned_cards oc ON c.cardId = oc.cardId
        WHERE c.setId = :setId
        AND (c.rarity IN ('Common', 'Uncommon', 'C', 'U') OR c.rarity LIKE '%common%' OR c.rarity LIKE '%uncommon%')
    """)
    suspend fun getOwnedCUCardCountBySet(setId: String): Int

    /**
     * Get count of EXTRA Common/Uncommon cards in a set (surplus beyond Master Set).
     * This counts (total_copies - 1) for each CU card, clamped at 0.
     * Extra CU cards are duplicates beyond the first copy allocated to Master Set.
     */
    @Query("""
        SELECT COALESCE(SUM(extra_count), 0) FROM (
            SELECT MAX(0, SUM(oc.count) - 1) as extra_count
            FROM cards c
            INNER JOIN owned_cards oc ON c.cardId = oc.cardId
            WHERE c.setId = :setId
            AND (c.rarity IN ('Common', 'Uncommon', 'C', 'U') OR c.rarity LIKE '%common%' OR c.rarity LIKE '%uncommon%')
            GROUP BY c.cardId
        )
    """)
    suspend fun getExtraCUCardCountBySet(setId: String): Int

    /**
     * Get all CU cards with their ownership counts per language/edition bucket.
     */
    @Query("""
        SELECT c.cardId, c.rarity, oc.language, oc.edition, SUM(oc.count) as count
        FROM cards c
        LEFT JOIN owned_cards oc ON c.cardId = oc.cardId
        WHERE c.setId = :setId
        AND (c.rarity IN ('Common', 'Uncommon', 'C', 'U') OR c.rarity LIKE '%common%' OR c.rarity LIKE '%uncommon%')
        GROUP BY c.cardId, c.rarity, oc.language, oc.edition
    """)
    suspend fun getCUCardsWithBucketCounts(setId: String): List<CUCardBucketCount>

    /**
     * Condition-filtered: Get extra CU card count, only counting cards in acceptable conditions.
     */
    @Query("""
        SELECT COALESCE(SUM(extra_count), 0) FROM (
            SELECT MAX(0, SUM(oc.count) - 1) as extra_count
            FROM cards c
            INNER JOIN owned_cards oc ON c.cardId = oc.cardId
            WHERE c.setId = :setId
            AND (c.rarity IN ('Common', 'Uncommon', 'C', 'U') OR c.rarity LIKE '%common%' OR c.rarity LIKE '%uncommon%')
            AND oc.condition IN (:acceptableConditions)
            GROUP BY c.cardId
        )
    """)
    suspend fun getExtraCUCardCountBySetFiltered(setId: String, acceptableConditions: List<String>): Int

    /**
     * Condition-filtered: Get CU cards with bucket counts, only counting acceptable conditions.
     */
    @Query("""
        SELECT c.cardId, c.rarity, oc.language, oc.edition, SUM(oc.count) as count
        FROM cards c
        LEFT JOIN owned_cards oc ON c.cardId = oc.cardId AND oc.condition IN (:acceptableConditions)
        WHERE c.setId = :setId
        AND (c.rarity IN ('Common', 'Uncommon', 'C', 'U') OR c.rarity LIKE '%common%' OR c.rarity LIKE '%uncommon%')
        GROUP BY c.cardId, c.rarity, oc.language, oc.edition
    """)
    suspend fun getCUCardsWithBucketCountsFiltered(setId: String, acceptableConditions: List<String>): List<CUCardBucketCount>

    /**
     * Get all missing cards (not owned at all) across all sets.
     * Excludes cards from sets where Master Set is complete (owned >= totalCards).
     */
    @Query("""
        SELECT c.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.rarity, c.imageUrl, c.sortKey
        FROM cards c
        INNER JOIN sets s ON c.setId = s.setId
        WHERE NOT EXISTS(SELECT 1 FROM owned_cards oc WHERE oc.cardId = c.cardId)
        AND (
            SELECT COUNT(DISTINCT oc2.cardId)
            FROM owned_cards oc2
            INNER JOIN cards c2 ON oc2.cardId = c2.cardId
            WHERE c2.setId = c.setId
        ) < s.totalCards
        ORDER BY s.sortOrder ASC, c.sortKey ASC
    """)
    suspend fun getAllMissingCards(): List<MissingCardInfo>

    /**
     * Get cards that are only owned in damaged condition.
     * Excludes cards from sets where Master Set is complete (owned >= totalCards).
     */
    @Query("""
        SELECT c.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.rarity, c.imageUrl, c.sortKey
        FROM cards c
        INNER JOIN sets s ON c.setId = s.setId
        WHERE EXISTS(
            SELECT 1 FROM owned_cards oc
            WHERE oc.cardId = c.cardId
            AND oc.condition IN ('HEAVY_PLAYED', 'DAMAGED')
        )
        AND NOT EXISTS(
            SELECT 1 FROM owned_cards oc
            WHERE oc.cardId = c.cardId
            AND oc.condition NOT IN ('HEAVY_PLAYED', 'DAMAGED')
        )
        AND (
            SELECT COUNT(DISTINCT oc2.cardId)
            FROM owned_cards oc2
            INNER JOIN cards c2 ON oc2.cardId = c2.cardId
            WHERE c2.setId = c.setId
        ) < s.totalCards
        ORDER BY s.sortOrder ASC, c.sortKey ASC
    """)
    suspend fun getDamagedOnlyCards(): List<MissingCardInfo>

    /**
     * Get distinct owned card counts per language/edition bucket for a set.
     * This is used to compute the Master Set Frame (dominant composition).
     */
    @Query("""
        SELECT oc.language, oc.edition, COUNT(DISTINCT oc.cardId) as ownedCount
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        WHERE c.setId = :setId
        GROUP BY oc.language, oc.edition
    """)
    suspend fun getOwnershipByBucket(setId: String): List<BucketOwnershipCount>

    /**
     * Condition-filtered: Get ownership by bucket, only counting acceptable conditions.
     */
    @Query("""
        SELECT oc.language, oc.edition, COUNT(DISTINCT oc.cardId) as ownedCount
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        WHERE c.setId = :setId
        AND oc.condition IN (:acceptableConditions)
        GROUP BY oc.language, oc.edition
    """)
    suspend fun getOwnershipByBucketFiltered(setId: String, acceptableConditions: List<String>): List<BucketOwnershipCount>

    /**
     * Check if any owned card in the set is marked as damaged (HEAVY_PLAYED or DAMAGED condition).
     */
    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM owned_cards oc
            INNER JOIN cards c ON oc.cardId = c.cardId
            WHERE c.setId = :setId
            AND oc.condition IN ('HEAVY_PLAYED', 'DAMAGED')
        )
    """)
    suspend fun hasDamagedCardsInSet(setId: String): Boolean

    /**
     * Check if any owned card in the set has a condition below the acceptable threshold.
     * Used to mark cards as "needs replacement".
     */
    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM owned_cards oc
            INNER JOIN cards c ON oc.cardId = c.cardId
            WHERE c.setId = :setId
            AND oc.condition NOT IN (:acceptableConditions)
        )
    """)
    suspend fun hasBelowConditionCardsInSet(setId: String, acceptableConditions: List<String>): Boolean

    /**
     * Get count of distinct cards owned in 1st Edition (any language) for a set.
     * Used for 1ED completion tracking.
     */
    @Query("""
        SELECT COUNT(DISTINCT oc.cardId)
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        WHERE c.setId = :setId
        AND oc.edition = 'FIRST_EDITION'
    """)
    suspend fun getOwned1EDCardCountBySet(setId: String): Int

    /**
     * Condition-filtered: Get 1ED card count, only counting acceptable conditions.
     */
    @Query("""
        SELECT COUNT(DISTINCT oc.cardId)
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        WHERE c.setId = :setId
        AND oc.edition = 'FIRST_EDITION'
        AND oc.condition IN (:acceptableConditions)
    """)
    suspend fun getOwned1EDCardCountBySetFiltered(setId: String, acceptableConditions: List<String>): Int

    /**
     * Global search: find cards across all sets by name substring (case-insensitive).
     */
    @Query("""
        SELECT c.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.rarity, c.imageUrl, c.sortKey
        FROM cards c
        INNER JOIN sets s ON c.setId = s.setId
        WHERE c.name LIKE '%' || :query || '%'
        ORDER BY c.name ASC, s.sortOrder ASC
        LIMIT 100
    """)
    suspend fun searchAllCards(query: String): List<MissingCardInfo>

    /**
     * Get all cards in a set with their rarity (for rarity-based subset filtering).
     */
    @Query("""
        SELECT cardId, rarity FROM cards
        WHERE setId = :setId
    """)
    suspend fun getCardRaritiesBySet(setId: String): List<CardRarityInfo>

    /**
     * Get distinct owned cards in a set with their ownership details
     * (language, edition, condition) for collection constraint matching.
     */
    @Query("""
        SELECT DISTINCT c.cardId, c.rarity, oc.language, oc.edition, oc.condition
        FROM cards c
        INNER JOIN owned_cards oc ON c.cardId = oc.cardId
        WHERE c.setId = :setId
    """)
    suspend fun getOwnedCardDetailsForSet(setId: String): List<OwnedCardDetail>

    /**
     * Batch version: get owned card details for multiple sets in one query.
     * Avoids N+1 query pattern when checking many sets at once.
     */
    @Query("""
        SELECT DISTINCT c.setId, c.cardId, c.rarity, oc.language, oc.edition, oc.condition
        FROM cards c
        INNER JOIN owned_cards oc ON c.cardId = oc.cardId
        WHERE c.setId IN (:setIds)
    """)
    suspend fun getOwnedCardDetailsBySetIds(setIds: List<String>): List<OwnedCardDetailWithSet>

    /**
     * Get all cards with their ownership rows for CSV export.
     * Uses LEFT JOIN so unowned cards appear with NULL ownership fields.
     * Each owned variant (language/edition/condition) produces a separate row.
     */
    @Query("""
        SELECT c.name as cardName, s.name as setName, c.number as cardNumber,
               oc.edition, oc.language, oc.condition, oc.count,
               oc.isShadowless
        FROM cards c
        INNER JOIN sets s ON c.setId = s.setId
        LEFT JOIN owned_cards oc ON c.cardId = oc.cardId
        ORDER BY s.sortOrder ASC, c.sortKey ASC,
            oc.edition ASC, oc.language ASC, oc.condition ASC
    """)
    suspend fun getAllCardsForCsvExport(): List<CsvExportRow>
}

data class CardRarityInfo(
    val cardId: String,
    val rarity: String?
)

data class OwnedCardDetail(
    val cardId: String,
    val rarity: String?,
    val language: String,
    val edition: String,
    val condition: String
)

data class OwnedCardDetailWithSet(
    val setId: String,
    val cardId: String,
    val rarity: String?,
    val language: String,
    val edition: String,
    val condition: String
)

/**
 * Data class for missing card information.
 */
data class MissingCardInfo(
    val cardId: String,
    val cardName: String,
    val cardNumber: String,
    val setId: String,
    val setName: String,
    val rarity: String?,
    val imageUrl: String?,
    val sortKey: Int = 0
)

/**
 * Data class for CU card counts per language/edition bucket.
 */
data class CUCardBucketCount(
    val cardId: String,
    val rarity: String?,
    val language: String?,
    val edition: String?,
    val count: Int?
)

/**
 * Data class for owned card counts per language/edition bucket.
 */
data class BucketOwnershipCount(
    val language: String,
    val edition: String,
    val ownedCount: Int
)

/**
 * Data class for CSV export rows.
 * NULL fields indicate the card is not owned.
 */
data class CsvExportRow(
    val cardName: String,
    val setName: String,
    val cardNumber: String,
    val edition: String?,
    val language: String?,
    val condition: String?,
    val count: Int?,
    val isShadowless: Boolean?
)
