package com.pokemonvintage.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pokemonvintage.tracker.data.local.entity.SetCollectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SetCollectionDao {

    @Query("SELECT * FROM set_collections WHERE setId = :setId ORDER BY sortOrder ASC")
    fun getCollectionsForSet(setId: String): Flow<List<SetCollectionEntity>>

    @Query("SELECT * FROM set_collections WHERE setId = :setId ORDER BY sortOrder ASC")
    suspend fun getCollectionsForSetOnce(setId: String): List<SetCollectionEntity>

    @Query("SELECT * FROM set_collections WHERE id = :id")
    suspend fun getCollectionById(id: Long): SetCollectionEntity?

    @Query("SELECT * FROM set_collections ORDER BY setId, sortOrder ASC")
    suspend fun getAllCollections(): List<SetCollectionEntity>

    @Query("SELECT COUNT(*) FROM set_collections WHERE setId = :setId")
    suspend fun getCollectionCountForSet(setId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: SetCollectionEntity): Long

    @Update
    suspend fun updateCollection(collection: SetCollectionEntity)

    @Query("DELETE FROM set_collections WHERE id = :id")
    suspend fun deleteCollection(id: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM set_collections WHERE setId = :setId")
    suspend fun getNextSortOrder(setId: String): Int

    @Query("UPDATE set_collections SET sortOrder = :newSortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, newSortOrder: Int)
}
