package com.pokemonvintage.tracker.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    companion object {
        private const val TEST_DB = "migration-test"
    }

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PokemonDatabase::class.java
    )

    /**
     * Test migration 17→18: consolidates nerdModeEnabled.
     * When obsessiveNerdModeEnabled=1, the consolidated nerdModeEnabled should be 1.
     */
    @Test
    fun migrate17To18_consolidatesNerdMode() {
        // Create DB at version 17
        val db = helper.createDatabase(TEST_DB, 17)

        // Insert a settings row with obsessiveNerdModeEnabled = 1, nerdModeEnabled = 0
        db.execSQL("""
            INSERT INTO collection_progress_settings (
                id, selectedLanguages, globalEdition, orderingMode, hiddenSetIds,
                showWesternSets, showJapaneseSets, preferredLanguages, disabledLanguages,
                nerdModeEnabled, obsessiveNerdModeEnabled, minimumCondition
            ) VALUES (
                1, '', 'ANY', 'CHRONOLOGICAL', '',
                1, 1, 'ENGLISH', '',
                0, 1, 'LIGHT_PLAYED'
            )
        """)
        db.close()

        // Run migration 17→18
        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB, 18, true,
            PokemonDatabase.MIGRATION_17_18
        )

        // Verify consolidated nerdModeEnabled = MAX(0, 1) = 1
        val cursor = migratedDb.query("SELECT nerdModeEnabled FROM collection_progress_settings WHERE id = 1")
        cursor.moveToFirst()
        assertEquals(1, cursor.getInt(cursor.getColumnIndexOrThrow("nerdModeEnabled")))
        cursor.close()
        migratedDb.close()
    }

    /**
     * Test migration 17→18: when both nerd modes are false, result is 0.
     */
    @Test
    fun migrate17To18_preservesBothFalse() {
        val db = helper.createDatabase(TEST_DB, 17)

        db.execSQL("""
            INSERT INTO collection_progress_settings (
                id, selectedLanguages, globalEdition, orderingMode, hiddenSetIds,
                showWesternSets, showJapaneseSets, preferredLanguages, disabledLanguages,
                nerdModeEnabled, obsessiveNerdModeEnabled, minimumCondition
            ) VALUES (
                1, '', 'ANY', 'CHRONOLOGICAL', '',
                1, 1, 'ENGLISH', '',
                0, 0, 'LIGHT_PLAYED'
            )
        """)
        db.close()

        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB, 18, true,
            PokemonDatabase.MIGRATION_17_18
        )

        val cursor = migratedDb.query("SELECT nerdModeEnabled FROM collection_progress_settings WHERE id = 1")
        cursor.moveToFirst()
        assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("nerdModeEnabled")))
        cursor.close()
        migratedDb.close()
    }

    /**
     * Test full migration chain from version 1 to version 19.
     * Validates that all migrations can be applied sequentially without errors.
     */
    @Test
    fun migrateAllVersions_fullChain() {
        // Create DB at version 1
        helper.createDatabase(TEST_DB, 1).close()

        // Run all migrations from 1 → 19
        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB, 19, true,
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
            PokemonDatabase.MIGRATION_18_19
        )

        // If we get here without exception, the full chain is valid
        migratedDb.close()
    }
}
