package com.pokemonvintage.tracker.domain.model

data class PokemonCard(
    val cardId: String,
    val setId: String,
    val number: String,
    val name: String,
    val imageUrl: String?,
    val imageUrlHiRes: String?,
    val rarity: String?,
    val sortKey: Int,
    val isOwned: Boolean = false,
    val ownedCount: Int = 0,
    val promotion: String? = null, // Distribution context for promo cards
    val year: Int? = null, // Year for promo cards (used for in-view grouping)
    val description: String? = null // Extended description for promo cards
)
