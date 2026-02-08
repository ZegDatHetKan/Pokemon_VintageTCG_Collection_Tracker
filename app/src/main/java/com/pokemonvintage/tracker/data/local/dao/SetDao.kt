package com.pokemonvintage.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pokemonvintage.tracker.data.local.entity.SetEntity
import kotlinx.coroutines.flow.Flow

data class SetWithCompletion(
    val setId: String,
    val region: String,
    val name: String,
    val logoUrl: String?,
    val symbolUrl: String?,
    val totalCards: Int,
    val sortOrder: Int,
    val ownedCards: Int
)

@Dao
interface SetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<SetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: SetEntity)

    @Query("""
        SELECT s.*,
        (SELECT COUNT(DISTINCT c.cardId) FROM cards c
         INNER JOIN owned_cards oc ON c.cardId = oc.cardId
         WHERE c.setId = s.setId) as ownedCards
        FROM sets s
        WHERE s.region = :region
        ORDER BY s.sortOrder ASC
    """)
    fun getSetsByRegion(region: String): Flow<List<SetWithCompletion>>

    @Query("""
        SELECT s.*,
        (SELECT COUNT(DISTINCT c.cardId) FROM cards c
         INNER JOIN owned_cards oc ON c.cardId = oc.cardId
         WHERE c.setId = s.setId) as ownedCards
        FROM sets s
        ORDER BY s.sortOrder ASC
    """)
    fun getAllSetsWithCompletion(): Flow<List<SetWithCompletion>>

    @Query("""
        SELECT s.*,
        (SELECT COUNT(DISTINCT c.cardId) FROM cards c
         INNER JOIN owned_cards oc ON c.cardId = oc.cardId
         WHERE c.setId = s.setId
         AND oc.condition IN (:acceptableConditions)) as ownedCards
        FROM sets s
        WHERE s.region = :region
        ORDER BY s.sortOrder ASC
    """)
    fun getSetsByRegionFiltered(region: String, acceptableConditions: List<String>): Flow<List<SetWithCompletion>>

    @Query("""
        SELECT s.*,
        (SELECT COUNT(DISTINCT c.cardId) FROM cards c
         INNER JOIN owned_cards oc ON c.cardId = oc.cardId
         WHERE c.setId = s.setId
         AND oc.condition IN (:acceptableConditions)) as ownedCards
        FROM sets s
        ORDER BY s.sortOrder ASC
    """)
    fun getAllSetsWithCompletionFiltered(acceptableConditions: List<String>): Flow<List<SetWithCompletion>>

    @Query("SELECT * FROM sets WHERE setId = :setId")
    suspend fun getSetById(setId: String): SetEntity?

    @Query("SELECT COUNT(*) FROM sets")
    suspend fun getSetCount(): Int

    @Query("SELECT COUNT(*) FROM sets WHERE region = :region")
    suspend fun getSetCountByRegion(region: String): Int

    @Query("DELETE FROM sets")
    suspend fun deleteAllSets()
}
