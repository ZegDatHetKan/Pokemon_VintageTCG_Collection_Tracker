package com.pokemonvintage.tracker.domain.model

/**
 * Card rarity categories for collection subset filtering.
 */
enum class CardRarityCategory(val displayName: String) {
    RARE("Rare"),
    HOLO("Holo"),
    COMMON("Common"),
    UNCOMMON("Uncommon")
}

/**
 * A user-defined collection for a specific set.
 * Each set can have multiple collections with different constraints.
 * Progress is computed per-collection based on its constraints.
 */
data class SetCollection(
    val id: Long = 0,
    val setId: String,
    val name: String = "Full Set",
    /** Empty set = ANY language. Non-empty = filter to those languages. */
    val languages: Set<Language> = emptySet(),
    /** Edition filter: ANY, FIRST_EDITION, or UNLIMITED. */
    val edition: ProgressEditionFilter = ProgressEditionFilter.ANY,
    /** Minimum condition threshold, null = ANY (no condition filter). */
    val minCondition: Condition? = null,
    /** Empty set = ALL card rarities. Non-empty = filter to those rarities. */
    val cardSubset: Set<CardRarityCategory> = emptySet(),
    /** Display order within the set. Lower = higher. */
    val sortOrder: Int = 0,
    /** Whether this is the auto-created default collection. */
    val isDefault: Boolean = false
) {
    val isLanguageAny: Boolean
        get() = languages.isEmpty()

    val isSubsetAll: Boolean
        get() = cardSubset.isEmpty()

    val isEditionAny: Boolean
        get() = edition == ProgressEditionFilter.ANY

    val isConditionAny: Boolean
        get() = minCondition == null
}
