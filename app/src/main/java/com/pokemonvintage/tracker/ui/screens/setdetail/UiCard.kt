package com.pokemonvintage.tracker.ui.screens.setdetail

import androidx.compose.runtime.Immutable

/**
 * Immutable UI model for card grid/list items.
 * Contains only primitive values and precomputed asset path.
 * No DB lookups or computations needed at render time.
 */
@Immutable
data class UiCard(
    val cardId: String,
    val setId: String,
    val number: String,
    val name: String,
    val sortKey: Int,
    val thumbAssetPath: String,
    val year: Int? = null
)

/**
 * Ownership state for a card. Stored separately for O(1) lookup.
 */
@Immutable
data class OwnedState(
    val count: Int,
    val hasDamaged: Boolean
)
