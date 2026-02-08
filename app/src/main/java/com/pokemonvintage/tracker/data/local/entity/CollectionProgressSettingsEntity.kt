package com.pokemonvintage.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persisted settings for Collection Progress section on Dashboard.
 * Single row with ID = 1 (singleton pattern).
 */
@Entity(tableName = "collection_progress_settings")
data class CollectionProgressSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    // Selected languages for progress tracking (comma-separated language names)
    // Empty string = ANY (ignore language). Non-empty = filter to those languages.
    val selectedLanguages: String = "",
    // Global edition constraint: ANY, FIRST_EDITION, UNLIMITED
    val globalEdition: String = "ANY",
    // Ordering mode: CHRONOLOGICAL, CLOSEST_TO_COMPLETION
    val orderingMode: String = "CHRONOLOGICAL",
    // Comma-separated list of hidden set IDs (e.g., "base1,jungle,fossil")
    val hiddenSetIds: String = "",
    // Global toggle: show Western sets (true by default)
    val showWesternSets: Boolean = true,
    // Global toggle: show Japanese sets (true by default)
    val showJapaneseSets: Boolean = true,
    // Comma-separated list of preferred language codes (e.g., "ENGLISH,ITALIAN")
    // These appear directly in language pickers, in order
    val preferredLanguages: String = "ENGLISH",
    // Comma-separated list of disabled language codes (e.g., "CHINESE,RUSSIAN")
    // These are hidden from all pickers
    val disabledLanguages: String = "",
    // Nerd Mode toggle: enables obscure variants, patterns, alt arts, known oddities
    val nerdModeEnabled: Boolean = false,
    // Minimum accepted card condition for completion tracking (default: LIGHT_PLAYED)
    val minimumCondition: String = "LIGHT_PLAYED",
    // Toggle: show total collection progress bar on dashboard (default: true)
    val showTotalProgressBar: Boolean = true,
    // Toggle: show Trade screen in grid view (default: false = list view)
    val tradeGridViewEnabled: Boolean = false
)
