package com.pokemonvintage.tracker.domain.model

/**
 * Priority levels for missing cards in the hunt list.
 * AAA = Highest priority (totally missing cards)
 * AA = Damaged cards needing replacement
 * A = Upgrade UNL -> 1ED for completion
 * Low = Cards for minor/extra sets only
 */
enum class MissingCardPriority(val level: Int, val displayName: String, val description: String) {
    P0_MISSING(0, "AAA", "Totally missing - not owned at all"),
    P1_DAMAGED_ONLY(1, "AA", "Damaged only - needs replacement"),
    P2_UPGRADE_NEAR_TARGET(2, "A", "Upgrade UNL → 1ED for completion"),
    P3_EXTRA_SETS(3, "Low", "For minor/extra sets only")
}

/**
 * Represents a card that is missing or needs upgrading for the collection.
 */
data class MissingCard(
    val cardId: String,
    val cardName: String,
    val cardNumber: String,
    val setId: String,
    val setName: String,
    val rarity: String?,
    val imageUrl: String?,
    val priority: MissingCardPriority,
    val reason: String,
    val targetEdition: String?, // e.g., "1st Edition" (UNL is implicit, never displayed)
    val targetLanguage: String?, // e.g., "ITA", "ENG", "JP"
    val collectionId: Long? = null,
    val collectionName: String? = null
) {
    /**
     * Display string for the target (edition + language).
     */
    val targetDisplay: String
        get() {
            val parts = listOfNotNull(targetEdition, targetLanguage)
            return if (parts.isNotEmpty()) parts.joinToString(" ") else "Any"
        }
}

/**
 * Grouped missing cards by collection within a set.
 */
data class MissingCardsByCollection(
    val collectionId: Long,
    val collectionName: String,
    val cards: List<MissingCard>
) {
    val count: Int get() = cards.size
}

/**
 * Grouped missing cards by set within a priority tier.
 */
data class MissingCardsBySet(
    val setId: String,
    val setName: String,
    val cards: List<MissingCard>
) {
    val count: Int get() = cards.size
}

/**
 * Grouped missing cards by priority for display.
 * Within each priority, cards are further grouped by set.
 */
data class MissingCardsByPriority(
    val priority: MissingCardPriority,
    val cardsBySet: List<MissingCardsBySet>
) {
    val count: Int get() = cardsBySet.sumOf { it.count }

    // Legacy accessor for backward compatibility
    val cards: List<MissingCard> get() = cardsBySet.flatMap { it.cards }
}
