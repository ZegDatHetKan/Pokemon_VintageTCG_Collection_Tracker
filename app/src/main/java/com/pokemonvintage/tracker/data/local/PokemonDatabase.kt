package com.pokemonvintage.tracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pokemonvintage.tracker.data.local.dao.CardDao
import com.pokemonvintage.tracker.data.local.dao.CollectionProgressSettingsDao
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDao
import com.pokemonvintage.tracker.data.local.dao.SetCollectionDao
import com.pokemonvintage.tracker.data.local.dao.SetDao
import com.pokemonvintage.tracker.data.local.dao.SetOverrideDao
import com.pokemonvintage.tracker.data.local.entity.CardEntity
import com.pokemonvintage.tracker.data.local.entity.CollectionProgressSettingsEntity
import com.pokemonvintage.tracker.data.local.entity.OwnedCardEntity
import com.pokemonvintage.tracker.data.local.entity.SetCollectionEntity
import com.pokemonvintage.tracker.data.local.entity.SetEntity
import com.pokemonvintage.tracker.data.local.entity.SetOverrideEntity

@Database(
    entities = [
        SetEntity::class,
        CardEntity::class,
        OwnedCardEntity::class,
        CollectionProgressSettingsEntity::class,
        SetOverrideEntity::class,
        SetCollectionEntity::class
    ],
    version = 28,
    exportSchema = true
)
abstract class PokemonDatabase : RoomDatabase() {
    abstract fun setDao(): SetDao
    abstract fun cardDao(): CardDao
    abstract fun ownedCardDao(): OwnedCardDao
    abstract fun collectionProgressSettingsDao(): CollectionProgressSettingsDao
    abstract fun setOverrideDao(): SetOverrideDao
    abstract fun setCollectionDao(): SetCollectionDao

    companion object {
        const val DATABASE_NAME = "pokemon_vintage_tracker.db"

        /**
         * Migration from version 1 to 2:
         * Clears sets and cards tables to force re-seed with corrected data.
         * Preserves owned_cards to maintain user's collection.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Clear cards table (will be re-seeded)
                db.execSQL("DELETE FROM cards")
                // Clear sets table (will be re-seeded)
                db.execSQL("DELETE FROM sets")
            }
        }

        /**
         * Migration from version 2 to 3:
         * Complete database reset to fix any data integrity issues.
         * Clears all data except owned_cards.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Clear cards table (will be re-seeded)
                db.execSQL("DELETE FROM cards")
                // Clear sets table (will be re-seeded)
                db.execSQL("DELETE FROM sets")
            }
        }

        /**
         * Migration from version 3 to 4:
         * Adds promotion column for distribution context on promo cards.
         * Clears sets and cards to force re-seed with promo data.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add promotion column to cards table
                db.execSQL("ALTER TABLE cards ADD COLUMN promotion TEXT DEFAULT NULL")
                // Clear cards table (will be re-seeded with promo data)
                db.execSQL("DELETE FROM cards")
                // Clear sets table (will be re-seeded with promo sets)
                db.execSQL("DELETE FROM sets")
            }
        }

        /**
         * Migration from version 4 to 5:
         * Adds collection_progress_settings table for dashboard settings persistence.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS collection_progress_settings (
                        id INTEGER NOT NULL PRIMARY KEY,
                        globalLanguage TEXT NOT NULL DEFAULT 'ANY',
                        globalEdition TEXT NOT NULL DEFAULT 'ANY',
                        orderingMode TEXT NOT NULL DEFAULT 'CHRONOLOGICAL',
                        hiddenSetIds TEXT NOT NULL DEFAULT ''
                    )
                """)
            }
        }

        /**
         * Migration from version 5 to 6:
         * Adds set_overrides table for per-set language/edition override settings.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS set_overrides (
                        setId TEXT NOT NULL PRIMARY KEY,
                        languageOverride TEXT NOT NULL DEFAULT 'ANY',
                        editionOverride TEXT NOT NULL DEFAULT 'ANY',
                        isEnabled INTEGER NOT NULL DEFAULT 1
                    )
                """)
            }
        }

        /**
         * Migration from version 6 to 7:
         * Adds showWesternSets and showJapaneseSets columns to collection_progress_settings.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN showWesternSets INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN showJapaneseSets INTEGER NOT NULL DEFAULT 1")
            }
        }

        /**
         * Migration from version 7 to 8:
         * Adds preferredLanguages and disabledLanguages columns to collection_progress_settings.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN preferredLanguages TEXT NOT NULL DEFAULT 'ENGLISH'")
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN disabledLanguages TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Migration from version 8 to 9:
         * Adds nerdModeEnabled column to collection_progress_settings.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN nerdModeEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migration from version 9 to 10:
         * Adds obsessiveNerdModeEnabled column to collection_progress_settings.
         */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN obsessiveNerdModeEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migration from version 10 to 11:
         * Renames globalLanguage to selectedLanguages and changes semantics:
         * - Empty string = ANY (ignore language)
         * - Non-empty = comma-separated language names to filter
         * Old "ANY" values are converted to empty string.
         * Old specific languages (ENGLISH, ITALIAN, JAPANESE) are preserved.
         * Also renames languageOverride to selectedLanguages in set_overrides table.
         *
         * Uses table recreation to ensure schema matches Room's expected structure
         * (Room validates columns strictly and fails if extra columns exist).
         */
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // === collection_progress_settings ===
                // 1. Create new table with correct schema (no globalLanguage column)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS collection_progress_settings_new (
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
                        obsessiveNerdModeEnabled INTEGER NOT NULL DEFAULT 0
                    )
                """)
                // 2. Copy data, transforming globalLanguage -> selectedLanguages
                db.execSQL("""
                    INSERT INTO collection_progress_settings_new (
                        id, selectedLanguages, globalEdition, orderingMode, hiddenSetIds,
                        showWesternSets, showJapaneseSets, preferredLanguages, disabledLanguages,
                        nerdModeEnabled, obsessiveNerdModeEnabled
                    )
                    SELECT
                        id,
                        CASE WHEN globalLanguage = 'ANY' THEN '' ELSE globalLanguage END,
                        globalEdition, orderingMode, hiddenSetIds,
                        showWesternSets, showJapaneseSets, preferredLanguages, disabledLanguages,
                        nerdModeEnabled, obsessiveNerdModeEnabled
                    FROM collection_progress_settings
                """)
                // 3. Drop old table
                db.execSQL("DROP TABLE collection_progress_settings")
                // 4. Rename new table
                db.execSQL("ALTER TABLE collection_progress_settings_new RENAME TO collection_progress_settings")

                // === set_overrides ===
                // 1. Create new table with correct schema (no languageOverride column)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS set_overrides_new (
                        setId TEXT NOT NULL PRIMARY KEY,
                        selectedLanguages TEXT NOT NULL DEFAULT '',
                        editionOverride TEXT NOT NULL DEFAULT 'ANY',
                        isEnabled INTEGER NOT NULL DEFAULT 1
                    )
                """)
                // 2. Copy data, transforming languageOverride -> selectedLanguages
                db.execSQL("""
                    INSERT INTO set_overrides_new (setId, selectedLanguages, editionOverride, isEnabled)
                    SELECT
                        setId,
                        CASE WHEN languageOverride = 'ANY' THEN '' ELSE languageOverride END,
                        editionOverride, isEnabled
                    FROM set_overrides
                """)
                // 3. Drop old table
                db.execSQL("DROP TABLE set_overrides")
                // 4. Rename new table
                db.execSQL("ALTER TABLE set_overrides_new RENAME TO set_overrides")
            }
        }

        /**
         * Migration from version 11 to 12:
         * Adds minimumCondition column to collection_progress_settings.
         * Default is LIGHT_PLAYED (LP).
         */
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN minimumCondition TEXT NOT NULL DEFAULT 'LIGHT_PLAYED'")
            }
        }

        /**
         * Migration from version 12 to 13:
         * Adds conditionOverride column to set_overrides table.
         * Empty string = use global setting, otherwise a Condition enum name.
         */
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE set_overrides ADD COLUMN conditionOverride TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Migration from version 13 to 14:
         * Adds index on owned_cards.language to optimize language-based queries.
         */
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_owned_cards_language ON owned_cards (language)")
            }
        }

        /**
         * Migration from version 14 to 15:
         * Adds index on owned_cards.edition to optimize edition-based queries.
         */
        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_owned_cards_edition ON owned_cards (edition)")
            }
        }

        /**
         * Migration from version 15 to 16:
         * Adds index on owned_cards.condition to optimize replacement/condition queries.
         */
        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_owned_cards_condition ON owned_cards (condition)")
            }
        }

        /**
         * Migration from version 16 to 17:
         * Creates set_collections table for per-set user-defined collections.
         */
        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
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
                db.execSQL("CREATE INDEX IF NOT EXISTS index_set_collections_setId_sortOrder ON set_collections (setId, sortOrder)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_set_collections_setId ON set_collections (setId)")
            }
        }

        /**
         * Migration from version 17 to 18:
         * Consolidates obsessiveNerdModeEnabled into nerdModeEnabled.
         * nerdModeEnabled = nerdModeEnabled OR obsessiveNerdModeEnabled (preserves user preference).
         * Drops the obsessiveNerdModeEnabled column via table recreation.
         */
        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS collection_progress_settings_new (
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
                        minimumCondition TEXT NOT NULL DEFAULT 'LIGHT_PLAYED'
                    )
                """)
                db.execSQL("""
                    INSERT INTO collection_progress_settings_new (
                        id, selectedLanguages, globalEdition, orderingMode, hiddenSetIds,
                        showWesternSets, showJapaneseSets, preferredLanguages, disabledLanguages,
                        nerdModeEnabled, minimumCondition
                    )
                    SELECT
                        id, selectedLanguages, globalEdition, orderingMode, hiddenSetIds,
                        showWesternSets, showJapaneseSets, preferredLanguages, disabledLanguages,
                        MAX(nerdModeEnabled, obsessiveNerdModeEnabled),
                        minimumCondition
                    FROM collection_progress_settings
                """)
                db.execSQL("DROP TABLE collection_progress_settings")
                db.execSQL("ALTER TABLE collection_progress_settings_new RENAME TO collection_progress_settings")
            }
        }

        /**
         * Migration from version 18 to 19:
         * Removes redundant/ineffective indices:
         * - index_cards_setId: redundant, covered by composite index_cards_setId_sortKey
         * - index_cards_name: ineffective for LIKE '%query%' pattern searches
         * - index_set_collections_setId: redundant, covered by composite index_set_collections_setId_sortOrder
         * Adds new composite index:
         * - index_cards_setId_rarity: optimizes queries filtering by setId AND rarity
         */
        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_cards_setId")
                db.execSQL("DROP INDEX IF EXISTS index_cards_name")
                db.execSQL("DROP INDEX IF EXISTS index_set_collections_setId")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cards_setId_rarity ON cards (setId, rarity)")
            }
        }

        /**
         * Migration from version 19 to 20:
         * Adds showTotalProgressBar column to collection_progress_settings.
         * Default is true (enabled).
         */
        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN showTotalProgressBar INTEGER NOT NULL DEFAULT 1")
            }
        }

        /**
         * Migration from version 20 to 21:
         * Restructures JP unnumbered promos from a single flat set into per-year sets.
         * Deletes the old jp_unnumbered_promos set and its cards so they can be re-seeded
         * as jp-unp-1996, jp-unp-1997, ..., jp-unp-2001.
         * User-owned cards for the old set are preserved in owned_cards but will be orphaned
         * (the old cardIds no longer map to a set). The new seed will re-create them.
         */
        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Delete cards belonging to the old single JP promo set
                db.execSQL("DELETE FROM cards WHERE setId = 'jp_unnumbered_promos'")
                // Delete the old single JP promo set
                db.execSQL("DELETE FROM sets WHERE setId = 'jp_unnumbered_promos'")
            }
        }

        /**
         * Migration from version 21 to 22:
         * Moves Vending Machine sets from JAPANESE region to JP_EXTRAS region
         * so they appear under the Japanese Extras & Promos section.
         */
        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE sets SET region = 'JP_EXTRAS' WHERE setId IN ('jp-vending1', 'jp-vending2', 'jp-vending3')")
            }
        }

        /**
         * Migration from version 22 to 23:
         * Adds year column to cards table for promo card year grouping.
         * Consolidates per-year JP promo sets (jp-unp-1996..jp-unp-2001) back into
         * a single set. Cards and sets are deleted so they can be re-seeded as one set.
         */
        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add year column to cards table
                db.execSQL("ALTER TABLE cards ADD COLUMN year INTEGER DEFAULT NULL")
                // Delete per-year JP promo cards and sets so reseed creates single set
                db.execSQL("DELETE FROM cards WHERE setId LIKE 'jp-unp-%'")
                db.execSQL("DELETE FROM sets WHERE setId LIKE 'jp-unp-%'")
            }
        }

        /**
         * Migration from version 23 to 24:
         * Moves Vending Machine sets from JP_EXTRAS to dedicated JP_VENDING region
         * so they appear under the "Vending Machine Promos" category.
         */
        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE sets SET region = 'JP_VENDING' WHERE setId IN ('jp-vending1', 'jp-vending2', 'jp-vending3')")
            }
        }

        /**
         * Migration from version 24 to 25:
         * Fixes sortOrder for chronological dashboard ordering:
         * Western main sets 1-11 (Rocket=4, Base2=5), Western promos 12+,
         * Japanese main sets 100+, JP promos/extras 200+.
         */
        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Swap Base Set 2 and Team Rocket sort order
                db.execSQL("UPDATE sets SET sortOrder = 4 WHERE setId = 'base5'")
                db.execSQL("UPDATE sets SET sortOrder = 5 WHERE setId = 'base2'")
                // Move Western promo/extras sets after Neo 4 (sortOrder 12+)
                db.execSQL("UPDATE sets SET sortOrder = 12 WHERE region IN ('PROMOS', 'EXTRAS') AND sortOrder < 12")
                // Move JP unnumbered promos to 200
                db.execSQL("UPDATE sets SET sortOrder = 200 WHERE setId = 'jp_unnumbered_promos'")
                // Move JP Southern Islands to 201
                db.execSQL("UPDATE sets SET sortOrder = 201 WHERE setId = 'jp_southern_islands'")
            }
        }

        /**
         * Migration from version 25 to 26:
         * Converts edition=SHADOWLESS rows to edition=UNLIMITED with isShadowless=1.
         * Shadowless is now an independent boolean flag, not an edition value.
         * A Base Set 1st Edition English card is always Shadowless; an Unlimited
         * English card can optionally be Shadowless. This migration preserves
         * all existing Shadowless data by moving it to the boolean flag.
         */
        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    UPDATE owned_cards
                    SET edition = 'UNLIMITED', isShadowless = 1
                    WHERE edition = 'SHADOWLESS'
                """)
            }
        }

        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE collection_progress_settings ADD COLUMN tradeGridViewEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migration from version 27 to 28:
         * Adds description column to cards table for extended promo card descriptions.
         * Reseeds JP unnumbered promos to populate the new descriptions.
         */
        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN description TEXT DEFAULT NULL")
                // Clear JP unnumbered promos so they get re-seeded with descriptions
                db.execSQL("DELETE FROM cards WHERE setId = 'jp_unnumbered_promos'")
                db.execSQL("DELETE FROM sets WHERE setId = 'jp_unnumbered_promos'")
            }
        }
    }
}
