package com.pokemonvintage.tracker.di

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pokemonvintage.tracker.BuildConfig
import com.pokemonvintage.tracker.data.local.PokemonDatabase
import com.pokemonvintage.tracker.data.local.dao.CardDao
import com.pokemonvintage.tracker.data.local.dao.CollectionProgressSettingsDao
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDao
import com.pokemonvintage.tracker.data.local.dao.SetCollectionDao
import com.pokemonvintage.tracker.data.local.dao.SetDao
import com.pokemonvintage.tracker.data.local.dao.SetOverrideDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val TAG = "DatabaseModule"

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PokemonDatabase {
        return try {
            buildDatabase(context)
        } catch (e: Exception) {
            try {
                if (BuildConfig.DEBUG) Log.e(TAG, "Database open failed, attempting settings reset", e)
                resetSettingsTablesOnly(context)
                buildDatabase(context)
            } catch (e2: Exception) {
                // Nuclear option: delete and recreate to prevent crash loop
                if (BuildConfig.DEBUG) Log.e(TAG, "Database unrecoverable, deleting and recreating", e2)
                context.deleteDatabase(PokemonDatabase.DATABASE_NAME)
                buildDatabase(context)
            }
        }
    }

    private fun buildDatabase(context: Context): PokemonDatabase {
        val builder = Room.databaseBuilder(
            context,
            PokemonDatabase::class.java,
            PokemonDatabase.DATABASE_NAME
        )
            .addMigrations(
                PokemonDatabase.MIGRATION_1_2,
                PokemonDatabase.MIGRATION_2_3,
                PokemonDatabase.MIGRATION_3_4,
                PokemonDatabase.MIGRATION_4_5,
                PokemonDatabase.MIGRATION_5_6,
                PokemonDatabase.MIGRATION_6_7,
                PokemonDatabase.MIGRATION_7_8,
                PokemonDatabase.MIGRATION_8_9,
                PokemonDatabase.MIGRATION_9_10,
                PokemonDatabase.MIGRATION_10_11,
                PokemonDatabase.MIGRATION_11_12,
                PokemonDatabase.MIGRATION_12_13,
                PokemonDatabase.MIGRATION_13_14,
                PokemonDatabase.MIGRATION_14_15,
                PokemonDatabase.MIGRATION_15_16,
                PokemonDatabase.MIGRATION_16_17,
                PokemonDatabase.MIGRATION_17_18,
                PokemonDatabase.MIGRATION_18_19,
                PokemonDatabase.MIGRATION_19_20,
                PokemonDatabase.MIGRATION_20_21,
                PokemonDatabase.MIGRATION_21_22,
                PokemonDatabase.MIGRATION_22_23,
                PokemonDatabase.MIGRATION_23_24,
                PokemonDatabase.MIGRATION_24_25,
                PokemonDatabase.MIGRATION_25_26,
                PokemonDatabase.MIGRATION_26_27,
                PokemonDatabase.MIGRATION_27_28
            )

        // Only allow destructive migration in debug builds to protect user data in release
        if (BuildConfig.DEBUG) {
            builder.fallbackToDestructiveMigration()
        }

        return builder.build()
    }

    /**
     * Emergency fallback: Reset only settings tables while preserving owned_cards.
     * This runs raw SQL to drop and recreate collection_progress_settings and set_overrides
     * tables with the expected schema, then updates the Room metadata to match version 11.
     */
    private fun resetSettingsTablesOnly(context: Context) {
        try {
            val dbFile = context.getDatabasePath(PokemonDatabase.DATABASE_NAME)
            if (!dbFile.exists()) return

            val db = android.database.sqlite.SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
            )

            db.use { database ->
                // Drop old settings tables (if they exist)
                database.execSQL("DROP TABLE IF EXISTS collection_progress_settings")
                database.execSQL("DROP TABLE IF EXISTS set_overrides")

                // Recreate with correct schema for version 23
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS collection_progress_settings (
                        id INTEGER NOT NULL PRIMARY KEY,
                        selectedLanguages TEXT NOT NULL DEFAULT '',
                        globalEdition TEXT NOT NULL DEFAULT 'ANY',
                        orderingMode TEXT NOT NULL DEFAULT 'CHRONOLOGICAL',
                        hiddenSetIds TEXT NOT NULL DEFAULT '',
                        showWesternSets INTEGER NOT NULL DEFAULT 1,
                        showJapaneseSets INTEGER NOT NULL DEFAULT 1,
                        preferredLanguages TEXT NOT NULL DEFAULT 'ENGLISH',
                        disabledLanguages TEXT NOT NULL DEFAULT '',
                        nerdModeEnabled INTEGER NOT NULL DEFAULT 0,
                        minimumCondition TEXT NOT NULL DEFAULT 'LIGHT_PLAYED',
                        showTotalProgressBar INTEGER NOT NULL DEFAULT 1
                    )
                """)

                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS set_overrides (
                        setId TEXT NOT NULL PRIMARY KEY,
                        selectedLanguages TEXT NOT NULL DEFAULT '',
                        editionOverride TEXT NOT NULL DEFAULT 'ANY',
                        isEnabled INTEGER NOT NULL DEFAULT 1,
                        conditionOverride TEXT NOT NULL DEFAULT ''
                    )
                """)

                // Create set_collections table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS set_collections (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        setId TEXT NOT NULL,
                        name TEXT NOT NULL DEFAULT 'Full Set',
                        languages TEXT NOT NULL DEFAULT '',
                        edition TEXT NOT NULL DEFAULT 'ANY',
                        minCondition TEXT NOT NULL DEFAULT '',
                        cardSubset TEXT NOT NULL DEFAULT '',
                        sortOrder INTEGER NOT NULL DEFAULT 0,
                        isDefault INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY (setId) REFERENCES sets(setId) ON DELETE CASCADE
                    )
                """)
                database.execSQL("CREATE INDEX IF NOT EXISTS index_set_collections_setId_sortOrder ON set_collections (setId, sortOrder)")

                // Create indices on owned_cards for optimized queries
                database.execSQL("CREATE INDEX IF NOT EXISTS index_owned_cards_language ON owned_cards (language)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_owned_cards_edition ON owned_cards (edition)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_owned_cards_condition ON owned_cards (condition)")

                // Update Room's internal version tracking
                database.execSQL("PRAGMA user_version = 24")

                if (BuildConfig.DEBUG) Log.i(TAG, "Settings tables reset successfully. Card collection preserved.")
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to reset settings tables", e)
            // If this also fails, let the original exception propagate
        }
    }

    @Provides
    @Singleton
    fun provideSetDao(database: PokemonDatabase): SetDao {
        return database.setDao()
    }

    @Provides
    @Singleton
    fun provideCardDao(database: PokemonDatabase): CardDao {
        return database.cardDao()
    }

    @Provides
    @Singleton
    fun provideOwnedCardDao(database: PokemonDatabase): OwnedCardDao {
        return database.ownedCardDao()
    }

    @Provides
    @Singleton
    fun provideCollectionProgressSettingsDao(database: PokemonDatabase): CollectionProgressSettingsDao {
        return database.collectionProgressSettingsDao()
    }

    @Provides
    @Singleton
    fun provideSetOverrideDao(database: PokemonDatabase): SetOverrideDao {
        return database.setOverrideDao()
    }

    @Provides
    @Singleton
    fun provideSetCollectionDao(database: PokemonDatabase): SetCollectionDao {
        return database.setCollectionDao()
    }
}
