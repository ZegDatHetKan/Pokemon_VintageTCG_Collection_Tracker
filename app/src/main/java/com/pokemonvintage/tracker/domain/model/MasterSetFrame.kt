package com.pokemonvintage.tracker.domain.model

import com.pokemonvintage.tracker.domain.rules.CollectionRules

/**
 * Represents the "identity" of a set as owned by the user.
 *
 * The Master Set Frame is determined by the dominant ownership composition
 * (language x edition) and defines:
 * - How the set is labeled in the UI
 * - Which cards are considered missing for FULL set completion
 *
 * Selection Rule: Choose the (language x edition) pair with the highest
 * percentage of owned cards. Dominant composition ALWAYS wins over priority.
 */
data class MasterSetFrame(
    val language: Language,
    val edition: Edition,
    val ownedCount: Int,
    val percentage: Float
) {
    /**
     * Display badge for the master frame (e.g., "ENG 1ED", "ITA").
     * UNL is implicit and never shown - only language code displayed for Unlimited.
     */
    val badge: String
        get() = if (edition == Edition.FIRST_EDITION) "${language.code} 1ED" else language.code

    /**
     * Full display name (e.g., "English 1st Edition", "Italian").
     * UNL is implicit and never shown.
     */
    val displayName: String
        get() = if (edition == Edition.FIRST_EDITION) "${language.displayName} 1st Edition" else language.displayName

    /**
     * Short name for compact display (e.g., "ENG 1ED", "ITA").
     * UNL is implicit and never shown - only language code displayed for Unlimited.
     */
    val shortName: String
        get() = if (edition == Edition.FIRST_EDITION) "${language.code} 1ED" else language.code

    /**
     * Returns the corresponding CollectionBucket for this frame.
     */
    fun toBucket(): CollectionRules.CollectionBucket {
        return CollectionRules.CollectionBucket(edition, language)
    }

    /**
     * Whether this frame is 1st Edition.
     */
    val isFirstEdition: Boolean
        get() = edition == Edition.FIRST_EDITION

    /**
     * Whether this frame is Unlimited.
     */
    val isUnlimited: Boolean
        get() = edition == Edition.UNLIMITED

    companion object {
        /**
         * Compute the Master Set Frame from ownership counts by language/edition.
         *
         * @param ownershipByBucket Map of (language, edition) to owned distinct card count
         * @param totalCards Total cards in the set
         * @return MasterSetFrame representing the dominant ownership, or null if no cards owned
         */
        fun compute(
            ownershipByBucket: Map<Pair<Language, Edition>, Int>,
            totalCards: Int
        ): MasterSetFrame? {
            if (ownershipByBucket.isEmpty() || totalCards == 0) {
                return null
            }

            // Find the bucket with the highest owned count (dominant composition)
            val dominant = ownershipByBucket.maxByOrNull { it.value } ?: return null

            if (dominant.value == 0) {
                return null
            }

            val (langEdition, count) = dominant
            val (language, edition) = langEdition
            val percentage = minOf((count.toFloat() / totalCards) * 100f, 100f)

            return MasterSetFrame(
                language = language,
                edition = edition,
                ownedCount = count,
                percentage = percentage
            )
        }

        /**
         * Compute the Master Set Frame from bucket key string map.
         * Bucket keys are in format "LANGUAGE_EDITION" (e.g., "ITALIAN_FIRST_EDITION").
         */
        fun computeFromBucketKeys(
            ownershipByBucketKey: Map<String, Int>,
            totalCards: Int
        ): MasterSetFrame? {
            val converted = mutableMapOf<Pair<Language, Edition>, Int>()

            for ((key, count) in ownershipByBucketKey) {
                val parts = key.split("_", limit = 2)
                if (parts.size == 2) {
                    val language = try {
                        Language.valueOf(parts[0])
                    } catch (e: Exception) {
                        continue
                    }
                    val edition = try {
                        Edition.valueOf(parts[1])
                    } catch (e: Exception) {
                        continue
                    }
                    converted[Pair(language, edition)] = count
                }
            }

            return compute(converted, totalCards)
        }
    }
}
