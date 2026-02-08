package com.pokemonvintage.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Per-set override settings for Collection Progress.
 * Each row represents an override for a specific set.
 * If no row exists for a set, global/default rules apply.
 */
@Entity(tableName = "set_overrides")
data class SetOverrideEntity(
    @PrimaryKey
    val setId: String,
    // Selected languages for override (comma-separated language names)
    // Empty string = ANY (ignore language). Non-empty = filter to those languages.
    val selectedLanguages: String = "",
    // Override edition constraint: ANY, FIRST_EDITION, UNLIMITED
    val editionOverride: String = "ANY",
    // Whether override is enabled (if false, global/default applies)
    val isEnabled: Boolean = true,
    // Per-set minimum condition override (empty string = use global setting)
    val conditionOverride: String = ""
)
