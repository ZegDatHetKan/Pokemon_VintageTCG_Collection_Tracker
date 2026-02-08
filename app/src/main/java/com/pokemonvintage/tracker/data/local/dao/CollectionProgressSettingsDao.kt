package com.pokemonvintage.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pokemonvintage.tracker.data.local.entity.CollectionProgressSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionProgressSettingsDao {
    @Query("SELECT * FROM collection_progress_settings WHERE id = 1")
    fun getSettings(): Flow<CollectionProgressSettingsEntity?>

    @Query("SELECT * FROM collection_progress_settings WHERE id = 1")
    suspend fun getSettingsOnce(): CollectionProgressSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: CollectionProgressSettingsEntity)

    @Query("UPDATE collection_progress_settings SET selectedLanguages = :languages WHERE id = 1")
    suspend fun updateSelectedLanguages(languages: String)

    @Query("UPDATE collection_progress_settings SET globalEdition = :edition WHERE id = 1")
    suspend fun updateGlobalEdition(edition: String)

    @Query("UPDATE collection_progress_settings SET hiddenSetIds = :hiddenIds WHERE id = 1")
    suspend fun updateHiddenSetIds(hiddenIds: String)

    @Query("UPDATE collection_progress_settings SET showWesternSets = :show WHERE id = 1")
    suspend fun updateShowWesternSets(show: Boolean)

    @Query("UPDATE collection_progress_settings SET showJapaneseSets = :show WHERE id = 1")
    suspend fun updateShowJapaneseSets(show: Boolean)

    @Query("UPDATE collection_progress_settings SET preferredLanguages = :languages WHERE id = 1")
    suspend fun updatePreferredLanguages(languages: String)

    @Query("UPDATE collection_progress_settings SET disabledLanguages = :languages WHERE id = 1")
    suspend fun updateDisabledLanguages(languages: String)

    @Query("UPDATE collection_progress_settings SET nerdModeEnabled = :enabled WHERE id = 1")
    suspend fun updateNerdModeEnabled(enabled: Boolean)

    @Query("UPDATE collection_progress_settings SET minimumCondition = :condition WHERE id = 1")
    suspend fun updateMinimumCondition(condition: String)

    @Query("UPDATE collection_progress_settings SET showTotalProgressBar = :show WHERE id = 1")
    suspend fun updateShowTotalProgressBar(show: Boolean)

    @Query("UPDATE collection_progress_settings SET tradeGridViewEnabled = :enabled WHERE id = 1")
    suspend fun updateTradeGridViewEnabled(enabled: Boolean)
}
