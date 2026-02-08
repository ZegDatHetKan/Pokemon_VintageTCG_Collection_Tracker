package com.pokemonvintage.tracker.domain.model

/**
 * Represents tradable cards for a specific card in the collection.
 * The best copy is always kept, and all extras are available for trade.
 */
data class TradableCard(
    val cardId: String,
    val cardName: String,
    val cardNumber: String,
    val setId: String,
    val setName: String,
    val rarity: String?,
    val imageUrl: String?,
    val sortKey: Int,
    // The kept copy details
    val keptEdition: String,
    val keptLanguage: String,
    val keptCondition: String,
    val keptIsGraded: Boolean = false,
    val keptGradingCompany: String? = null,
    val keptGrade: Float? = null,
    // Tradable count (total copies - 1 kept)
    val tradableCount: Int
) {
    /**
     * Display string for kept copy details.
     * Edition is only shown for 1st Ed/Shadowless; Unlimited is implicit.
     */
    val keptDescription: String
        get() {
            val parts = mutableListOf<String>()
            // Only add edition if it's not empty (Unlimited is implicit, returns empty)
            if (keptEdition.isNotEmpty()) {
                parts.add(keptEdition)
            }
            parts.add(keptLanguage)
            if (keptIsGraded && keptGrade != null) {
                val prefix = keptGradingCompany ?: "Graded"
                parts.add("$prefix ${keptGrade.toInt()}")
            } else {
                parts.add(keptCondition)
            }
            return parts.joinToString(" • ")
        }
}

/**
 * Summary of tradable cards grouped by set.
 */
data class TradablesBySet(
    val setId: String,
    val setName: String,
    val tradableCards: List<TradableCard>,
    val totalTradableCount: Int
)
