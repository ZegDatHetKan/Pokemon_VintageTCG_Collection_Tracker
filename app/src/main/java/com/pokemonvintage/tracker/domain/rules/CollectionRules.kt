package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language

/**
 * Global collection rules engine used by all dashboard pages.
 * Provides single shared logic for card prioritization, language buckets, and set goals.
 *
 * This object defines CONSTANTS and UTILITIES only.
 * Actual completion state computation is performed in SetCompletionSummary,
 * which is the single source of truth for:
 * - Master Completion (ANY language, ANY edition)
 * - 1ED Completion (ALL cards in 1st Edition, language-agnostic)
 * - Minor Sets (computed from surplus copies)
 *
 * @see com.pokemonvintage.tracker.domain.model.SetCompletionSummary
 */
object CollectionRules {

    // ==================== R1: Edition Priority ====================
    // 1st Ed > Unlimited as primary kept copy

    /**
     * Edition priority order (higher = better).
     * FIRST_EDITION > UNLIMITED
     * Note: Shadowless is tracked via the isShadowless boolean flag, not as an edition.
     */
    val editionPriority: Map<Edition, Int> = mapOf(
        Edition.FIRST_EDITION to 2,
        Edition.UNLIMITED to 1
    )

    /**
     * Compare two editions, returning positive if first is better.
     */
    fun compareEditions(a: Edition, b: Edition): Int {
        return (editionPriority[a] ?: 0) - (editionPriority[b] ?: 0)
    }

    /**
     * Returns true if edition A is better than edition B.
     */
    fun isBetterEdition(a: Edition, b: Edition): Boolean = compareEditions(a, b) > 0

    // ==================== R2: Language Buckets ====================
    // Languages: ITA, ENG; JP separate bucket

    /**
     * Language bucket types for collection organization.
     */
    enum class LanguageBucket {
        WESTERN,  // ITA, ENG, and other Western languages
        JAPANESE  // JP only
    }

    /**
     * Primary Western languages for collection targets.
     */
    val primaryWesternLanguages: Set<Language> = setOf(
        Language.ITALIAN,
        Language.ENGLISH
    )

    /**
     * Get the language bucket for a given language.
     */
    fun getLanguageBucket(language: Language): LanguageBucket {
        return when (language) {
            Language.JAPANESE -> LanguageBucket.JAPANESE
            else -> LanguageBucket.WESTERN
        }
    }

    /**
     * Check if a language is a primary Western language (ITA or ENG).
     */
    fun isPrimaryWesternLanguage(language: Language): Boolean {
        return language in primaryWesternLanguages
    }

    // ==================== R3: Set Types ====================
    // Computed set types: Full set, Commons+Uncommons (CU), Extra sets

    /**
     * Set completion types.
     */
    enum class SetType {
        FULL_SET,           // All cards in the set
        COMMONS_UNCOMMONS,  // Only Common and Uncommon rarity cards (CU)
        EXTRA_SET           // Additional duplicate sets beyond the primary
    }

    /**
     * Rarities that count as Common/Uncommon for CU sets.
     */
    val cuRarities: Set<String> = setOf(
        "Common",
        "Uncommon",
        "C",      // Alternative notation
        "U"       // Alternative notation
    )

    /**
     * Check if a rarity qualifies for CU (Commons+Uncommons) sets.
     */
    fun isCURarity(rarity: String?): Boolean {
        if (rarity == null) return false
        return cuRarities.any { it.equals(rarity, ignoreCase = true) }
    }

    // ==================== R4: Set Goal Thresholds ====================
    // "1st Ed set" target only if missing <= 10; else label "Mixed/Not close"

    /**
     * Maximum missing cards to qualify for "1st Edition set" goal.
     */
    const val FIRST_ED_GOAL_THRESHOLD = 10

    /**
     * Goal status for a set based on missing card count.
     */
    enum class SetGoalStatus {
        COMPLETE,       // 0 missing
        CLOSE,          // 1-10 missing (qualifies for 1st Ed goal)
        NOT_CLOSE,      // > 10 missing (Mixed/Not close)
        NOT_STARTED     // No cards owned
    }

    /**
     * Determine the goal status for a set based on missing card count.
     */
    fun getSetGoalStatus(missingCount: Int, totalCards: Int, ownedCount: Int): SetGoalStatus {
        return when {
            missingCount == 0 -> SetGoalStatus.COMPLETE
            ownedCount == 0 -> SetGoalStatus.NOT_STARTED
            missingCount <= FIRST_ED_GOAL_THRESHOLD -> SetGoalStatus.CLOSE
            else -> SetGoalStatus.NOT_CLOSE
        }
    }

    /**
     * Get display label for goal status.
     */
    fun getGoalStatusLabel(status: SetGoalStatus): String {
        return when (status) {
            SetGoalStatus.COMPLETE -> "Complete"
            SetGoalStatus.CLOSE -> "Close to 1st Ed"
            SetGoalStatus.NOT_CLOSE -> "Mixed/Not close"
            SetGoalStatus.NOT_STARTED -> "Not started"
        }
    }

    /**
     * Check if a set qualifies for 1st Edition goal targeting.
     */
    fun qualifiesForFirstEdGoal(missingCount: Int): Boolean {
        return missingCount in 1..FIRST_ED_GOAL_THRESHOLD
    }

    // ==================== Condition Priority ====================
    // For determining best copy to keep

    /**
     * Condition priority order (higher = better).
     */
    val conditionPriority: Map<Condition, Int> = mapOf(
        Condition.MINT to 6,
        Condition.NEAR_MINT to 5,
        Condition.LIGHT_PLAYED to 4,
        Condition.MODERATE_PLAYED to 3,
        Condition.HEAVY_PLAYED to 2,
        Condition.DAMAGED to 1
    )

    /**
     * Compare two conditions, returning positive if first is better.
     */
    fun compareConditions(a: Condition, b: Condition): Int {
        return (conditionPriority[a] ?: 0) - (conditionPriority[b] ?: 0)
    }

    /**
     * Returns true if condition A is better than condition B.
     */
    fun isBetterCondition(a: Condition, b: Condition): Boolean = compareConditions(a, b) > 0

    /**
     * Check if a condition needs replacement (below Near Mint).
     */
    fun needsReplacement(condition: Condition): Boolean {
        return (conditionPriority[condition] ?: 0) < (conditionPriority[Condition.NEAR_MINT] ?: 0)
    }

    // ==================== Collection Bucket ====================
    // For organizing cards by edition + language

    /**
     * A bucket representing a specific edition + language combination.
     */
    data class CollectionBucket(
        val edition: Edition,
        val language: Language
    ) {
        val displayName: String
            get() = if (edition == Edition.FIRST_EDITION) "${language.code} 1st Edition" else language.code

        /**
         * Short name for compact display. UNL is implicit and never shown.
         * Format: "ENG 1ED", "ITA 1ED", "ENG", "ITA"
         */
        val shortName: String
            get() = if (edition == Edition.FIRST_EDITION) "${language.code} 1ED" else language.code
    }

    /**
     * Standard Western buckets for tracking.
     */
    val westernBuckets: List<CollectionBucket> = listOf(
        CollectionBucket(Edition.FIRST_EDITION, Language.ITALIAN),
        CollectionBucket(Edition.UNLIMITED, Language.ITALIAN),
        CollectionBucket(Edition.FIRST_EDITION, Language.ENGLISH),
        CollectionBucket(Edition.UNLIMITED, Language.ENGLISH)
    )

    /**
     * Japanese bucket (edition not typically tracked separately).
     */
    val japaneseBucket = CollectionBucket(Edition.UNLIMITED, Language.JAPANESE)

    // ==================== Bucket Key Utilities ====================

    /**
     * Parse a bucket key string (e.g., "ITALIAN_FIRST_EDITION") into a CollectionBucket.
     * Returns null if the key cannot be parsed.
     */
    fun parseBucketKey(bucketKey: String): CollectionBucket? {
        val parts = bucketKey.split("_", limit = 2)
        if (parts.size != 2) return null
        val language = try { Language.valueOf(parts[0]) } catch (e: Exception) { return null }
        val edition = try { Edition.valueOf(parts[1]) } catch (e: Exception) { return null }
        return CollectionBucket(edition, language)
    }

    /**
     * Convert a map of bucket key strings to CollectionBucket keys.
     * Invalid bucket keys are silently skipped.
     */
    fun convertBucketKeysToCollectionBuckets(
        bucketKeyMap: Map<String, Int>
    ): Map<CollectionBucket, Int> {
        return bucketKeyMap.mapNotNull { (key, count) ->
            parseBucketKey(key)?.let { it to count }
        }.toMap()
    }
}
