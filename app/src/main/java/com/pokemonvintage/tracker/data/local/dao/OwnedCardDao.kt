package com.pokemonvintage.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.pokemonvintage.tracker.data.local.entity.OwnedCardEntity
import kotlinx.coroutines.flow.Flow

data class OwnedCardWithDetails(
    val id: Long,
    val cardId: String,
    val cardName: String,
    val cardNumber: String,
    val setId: String,
    val setName: String,
    val imageUrl: String?,
    val language: String,
    val edition: String,
    val condition: String,
    val count: Int,
    val isShadowless: Boolean,
    val isNoRarity: Boolean,
    val updatedAt: Long
)

@Dao
interface OwnedCardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOwnedCard(ownedCard: OwnedCardEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOwnedCardsIgnoreDuplicates(ownedCards: List<OwnedCardEntity>): List<Long>

    @Update
    suspend fun updateOwnedCard(ownedCard: OwnedCardEntity)

    @Update
    suspend fun updateOwnedCards(ownedCards: List<OwnedCardEntity>)

    @Query("DELETE FROM owned_cards WHERE id = :id")
    suspend fun deleteOwnedCard(id: Long)

    @Query("SELECT * FROM owned_cards WHERE id = :id")
    suspend fun getOwnedCardById(id: Long): OwnedCardEntity?

    @Query("SELECT * FROM owned_cards WHERE cardId = :cardId")
    fun getOwnedCardsByCardId(cardId: String): Flow<List<OwnedCardEntity>>

    @Query("""
        SELECT * FROM owned_cards
        WHERE cardId = :cardId
        AND language = :language
        AND edition = :edition
        AND condition = :condition
    """)
    suspend fun findOwnedCard(
        cardId: String,
        language: String,
        edition: String,
        condition: String
    ): OwnedCardEntity?

    @Query("""
        SELECT oc.id, oc.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.imageUrl,
               oc.language, oc.edition, oc.condition, oc.count,
               oc.isShadowless, oc.isNoRarity, oc.updatedAt
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        INNER JOIN sets s ON c.setId = s.setId
        WHERE oc.condition IN ('HEAVY_PLAYED', 'DAMAGED')
        ORDER BY s.sortOrder ASC, c.sortKey ASC
    """)
    fun getReplacementCards(): Flow<List<OwnedCardWithDetails>>

    @Query("""
        SELECT oc.id, oc.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.imageUrl,
               oc.language, oc.edition, oc.condition, oc.count,
               oc.isShadowless, oc.isNoRarity, oc.updatedAt
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        INNER JOIN sets s ON c.setId = s.setId
        WHERE oc.edition = :edition
        ORDER BY s.sortOrder ASC, c.sortKey ASC
    """)
    fun getOwnedCardsByEdition(edition: String): Flow<List<OwnedCardWithDetails>>

    @Query("""
        SELECT oc.id, oc.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.imageUrl,
               oc.language, oc.edition, oc.condition, oc.count,
               oc.isShadowless, oc.isNoRarity, oc.updatedAt
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        INNER JOIN sets s ON c.setId = s.setId
        WHERE oc.language = :language
        ORDER BY s.sortOrder ASC, c.sortKey ASC
    """)
    fun getOwnedCardsByLanguage(language: String): Flow<List<OwnedCardWithDetails>>

    @Query("""
        SELECT oc.id, oc.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.imageUrl,
               oc.language, oc.edition, oc.condition, oc.count,
               oc.isShadowless, oc.isNoRarity, oc.updatedAt
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        INNER JOIN sets s ON c.setId = s.setId
        ORDER BY s.sortOrder ASC, c.sortKey ASC
    """)
    suspend fun getAllOwnedCardsWithDetails(): List<OwnedCardWithDetails>

    @Query("SELECT COUNT(DISTINCT cardId) FROM owned_cards")
    fun getTotalUniqueOwnedCards(): Flow<Int>

    @Query("SELECT SUM(count) FROM owned_cards")
    fun getTotalOwnedCardCount(): Flow<Int?>

    @Query("""
        SELECT COUNT(DISTINCT oc.cardId)
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        WHERE c.setId = :setId
    """)
    fun getOwnedCardCountBySet(setId: String): Flow<Int>

    /**
     * Atomically increments count for existing card or creates new entry.
     * Uses upsert-style operation with INSERT OR REPLACE.
     */
    @Transaction
    @Query("""
        INSERT INTO owned_cards (cardId, language, edition, `condition`, count, isShadowless, isNoRarity, isGraded, gradingCompany, grade, updatedAt)
        VALUES (:cardId, :language, :edition, :condition, 1, 0, 0, 0, NULL, NULL, :updatedAt)
        ON CONFLICT(cardId, language, edition, `condition`) DO UPDATE SET
            count = count + 1,
            updatedAt = :updatedAt
    """)
    suspend fun quickAddCardAtomic(
        cardId: String,
        language: String,
        edition: String,
        condition: String,
        updatedAt: Long
    )

    /**
     * Get all owned cards grouped by cardId with total count > 1 (potential tradables).
     * Returns all copies for cards where we have duplicates.
     */
    @Query("""
        SELECT oc.id, oc.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.imageUrl, c.rarity, c.sortKey,
               oc.language, oc.edition, oc.condition, oc.count,
               oc.isShadowless, oc.isNoRarity, oc.isGraded, oc.gradingCompany, oc.grade, oc.updatedAt
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        INNER JOIN sets s ON c.setId = s.setId
        WHERE oc.cardId IN (
            SELECT cardId FROM owned_cards GROUP BY cardId HAVING SUM(count) > 1
        )
        ORDER BY s.sortOrder ASC, c.sortKey ASC,
            CASE oc.edition
                WHEN 'FIRST_EDITION' THEN 1
                WHEN 'SHADOWLESS' THEN 2
                ELSE 3
            END,
            CASE oc.condition
                WHEN 'MINT' THEN 1
                WHEN 'NEAR_MINT' THEN 2
                WHEN 'LIGHT_PLAYED' THEN 3
                WHEN 'MODERATE_PLAYED' THEN 4
                WHEN 'HEAVY_PLAYED' THEN 5
                WHEN 'DAMAGED' THEN 6
                ELSE 7
            END
    """)
    suspend fun getCardsWithDuplicates(): List<TradableCardInfo>

    /**
     * Get damaged cards in a specific set.
     */
    @Query("""
        SELECT oc.id, oc.cardId, c.name as cardName, c.number as cardNumber,
               c.setId, s.name as setName, c.imageUrl,
               oc.language, oc.edition, oc.condition, oc.count,
               oc.isShadowless, oc.isNoRarity, oc.updatedAt
        FROM owned_cards oc
        INNER JOIN cards c ON oc.cardId = c.cardId
        INNER JOIN sets s ON c.setId = s.setId
        WHERE c.setId = :setId
        AND oc.condition IN ('HEAVY_PLAYED', 'DAMAGED')
        ORDER BY c.sortKey ASC
    """)
    suspend fun getDamagedCardsInSet(setId: String): List<OwnedCardWithDetails>
}

/**
 * Data class for tradable card query results.
 */
data class TradableCardInfo(
    val id: Long,
    val cardId: String,
    val cardName: String,
    val cardNumber: String,
    val setId: String,
    val setName: String,
    val imageUrl: String?,
    val rarity: String?,
    val sortKey: Int,
    val language: String,
    val edition: String,
    val condition: String,
    val count: Int,
    val isShadowless: Boolean,
    val isNoRarity: Boolean,
    val isGraded: Boolean,
    val gradingCompany: String?,
    val grade: Float?,
    val updatedAt: Long
)
