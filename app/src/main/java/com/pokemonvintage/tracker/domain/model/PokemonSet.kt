package com.pokemonvintage.tracker.domain.model

data class PokemonSet(
    val setId: String,
    val region: Region,
    val name: String,
    val logoUrl: String?,
    val symbolUrl: String?,
    val totalCards: Int,
    val ownedCards: Int = 0,
    val sortOrder: Int = 0
) {
    val isJapanese: Boolean
        get() = region.isJapanese

    /**
     * Display name with [JP] prefix for Japanese sets.
     * Centralized — all UI should use this instead of raw `name`.
     */
    val displayName: String
        get() = if (isJapanese) "[JP] $name" else name

    val completionPercentage: Float
        get() = if (totalCards > 0) minOf((ownedCards.toFloat() / totalCards) * 100f, 100f) else 0f

    companion object {
        /**
         * Centralized [JP] prefix logic for contexts where only setId + setName are available.
         * Japanese set IDs always start with "jp-".
         */
        fun formatDisplayName(setId: String, setName: String): String {
            return if (setId.startsWith("jp-")) "[JP] $setName" else setName
        }
    }
}
