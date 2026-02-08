package com.pokemonvintage.tracker.domain.model

/**
 * Collection target modes for completion tracking.
 * Defines what the user is trying to complete and how cards are matched.
 */
enum class CollectionTarget(
    val displayName: String,
    val shortName: String,
    val description: String,
    val edition: Edition?,
    val singleLanguage: Boolean,
    val isJapanese: Boolean
) {
    // Western targets
    T1_1ED_SINGLE_LANG(
        displayName = "1st Edition (Single Language)",
        shortName = "1ED Single",
        description = "Complete 1st Edition set in ITA or ENG only",
        edition = Edition.FIRST_EDITION,
        singleLanguage = true,
        isJapanese = false
    ),
    T2_1ED_MIXED_LANG(
        displayName = "1st Edition (Mixed Language)",
        shortName = "1ED Mixed",
        description = "Complete 1st Edition set mixing ITA and ENG",
        edition = Edition.FIRST_EDITION,
        singleLanguage = false,
        isJapanese = false
    ),
    T3_UNL_SINGLE_LANG(
        displayName = "Unlimited (Single Language)",
        shortName = "UNL Single",
        description = "Complete Unlimited set in ITA or ENG only",
        edition = Edition.UNLIMITED,
        singleLanguage = true,
        isJapanese = false
    ),
    T4_UNL_MIXED_LANG(
        displayName = "Unlimited (Mixed Language)",
        shortName = "UNL Mixed",
        description = "Complete Unlimited set mixing ITA and ENG",
        edition = Edition.UNLIMITED,
        singleLanguage = false,
        isJapanese = false
    ),
    // Japanese target
    T5_JP_FULL_SET(
        displayName = "Japanese Full Set",
        shortName = "JP Set",
        description = "Complete Japanese set (edition not tracked)",
        edition = null,  // Japanese doesn't track edition separately
        singleLanguage = true,
        isJapanese = true
    );

    companion object {
        /**
         * Get Western-only targets.
         */
        val westernTargets: List<CollectionTarget>
            get() = entries.filter { !it.isJapanese }

        /**
         * Get Japanese-only targets.
         */
        val japaneseTargets: List<CollectionTarget>
            get() = entries.filter { it.isJapanese }

        /**
         * Default target for Western collections.
         */
        val defaultWestern: CollectionTarget = T2_1ED_MIXED_LANG

        /**
         * Default target for Japanese collections.
         */
        val defaultJapanese: CollectionTarget = T5_JP_FULL_SET
    }

    /**
     * Check if a card matches this target based on its language and edition.
     */
    fun matchesCard(cardLanguage: Language, cardEdition: Edition): Boolean {
        // Japanese target only accepts Japanese cards
        if (isJapanese) {
            return cardLanguage == Language.JAPANESE
        }

        // Western targets don't accept Japanese cards
        if (cardLanguage == Language.JAPANESE) {
            return false
        }

        // Check edition match for Western targets
        val editionMatches = when (edition) {
            Edition.FIRST_EDITION -> cardEdition == Edition.FIRST_EDITION
            Edition.UNLIMITED -> cardEdition == Edition.UNLIMITED
            else -> true
        }

        // For single language, we'd need to know the user's preferred language
        // For mixed, any Western language works
        return editionMatches
    }

    /**
     * Check if this target should be downgraded based on missing count.
     * Rule: If missing > 10, 1ED goals become "Mixed/Not close"
     */
    fun shouldDowngrade(missingCount: Int): Boolean {
        return edition == Edition.FIRST_EDITION && missingCount > 10
    }

    /**
     * Get the effective target after applying downgrade rules.
     */
    fun getEffectiveTarget(missingCount: Int): CollectionTarget {
        if (!shouldDowngrade(missingCount)) return this

        // Downgrade 1ED to UNL equivalent
        return when (this) {
            T1_1ED_SINGLE_LANG -> T3_UNL_SINGLE_LANG
            T2_1ED_MIXED_LANG -> T4_UNL_MIXED_LANG
            else -> this
        }
    }
}
