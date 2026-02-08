package com.pokemonvintage.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pokemonvintage.tracker.data.local.entity.SetOverrideEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SetOverrideDao {
    @Query("SELECT * FROM set_overrides WHERE setId = :setId")
    fun getOverrideForSet(setId: String): Flow<SetOverrideEntity?>

    @Query("SELECT * FROM set_overrides WHERE setId = :setId")
    suspend fun getOverrideForSetOnce(setId: String): SetOverrideEntity?

    @Query("SELECT * FROM set_overrides WHERE isEnabled = 1")
    fun getAllEnabledOverrides(): Flow<List<SetOverrideEntity>>

    @Query("SELECT * FROM set_overrides WHERE isEnabled = 1")
    suspend fun getAllEnabledOverridesOnce(): List<SetOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveOverride(override: SetOverrideEntity)

    @Query("DELETE FROM set_overrides WHERE setId = :setId")
    suspend fun deleteOverride(setId: String)

    @Query("UPDATE set_overrides SET isEnabled = :enabled WHERE setId = :setId")
    suspend fun setOverrideEnabled(setId: String, enabled: Boolean)
}
