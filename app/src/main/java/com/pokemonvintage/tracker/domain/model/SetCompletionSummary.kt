package com.pokemonvintage.tracker.domain.model

import com.pokemonvintage.tracker.domain.rules.CollectionRules

/**
 * Summary of set completion including full set and CU (Commons+Uncommons) breakdowns.
 *
 * CANONICAL COMPLETION RULES (Single Source of Truth):
 *
 * 1. MASTER COMPLETION (isFullSetComplete):
 *    - User owns >=1 copy of every card in the set
 *    - ANY language and ANY edition counts
 *    - Displayed as ✓ checkmark when complete
 *
 * 2. 1ST EDITION COMPLETION (isFirstEditionComplete):
 *    - User owns every card in the set in 1st Edition
 *    - ANY language counts (language-agnostic)
 *    - Displayed as "1ED ✓" badge (superset of Master, not a replacement)
 *    - Only applicable to Western sets (not Japanese)
 *
 * 3. MINOR SETS (extraCUSets, totalExtraCUSets):
 *    - Computed from SURPLUS copies beyond Master Set
 *    - Types: Extra CU (Commons+Uncommons), Extra Full Set, Extra C, Extra U
 *    - Never shown on Dashboard; only in Set Detail
 *    - Never affect Master completion state
 *
 * These rules are enforced via computed properties and must not be duplicated
 * in ViewModel or UI layers.
 */
data class SetCompletionSummary(
    val setId: String,
    val setName: String,
    // Region (WESTERN, JAPANESE, etc.) for (JP) prefix
    val region: Region = Region.WESTERN,
    // Full set completion
    val totalCards: Int,
    val ownedCards: Int,
    // 1st Edition completion (distinct cards owned in 1ED, any language)
    val owned1EDCards: Int = 0,
    // CU (Commons + Uncommons) completion
    val totalCUCards: Int,
    val ownedCUCards: Int,
    // Extra CU sets possible per bucket
    val extraCUSets: Map<CollectionRules.CollectionBucket, Int> = emptyMap(),
    // CU completion per bucket (language x edition) - count of distinct CU cards owned
    val cuCompletionByBucket: Map<CollectionRules.CollectionBucket, CUBucketInfo> = emptyMap(),
    // Number of cards missing for the next extra CU set (across all buckets)
    val missingForNextExtraCUSet: Int = 0,
    // Master Set Frame - the dominant (language x edition) composition
    val masterFrame: MasterSetFrame? = null,
    // Owned mix distribution per bucket (language x edition) - count of distinct cards
    val ownedMixDistribution: Map<CollectionRules.CollectionBucket, Int> = emptyMap(),
    // Whether any owned card in this set is damaged
    val hasDamagedCards: Boolean = false,
    // Whether any owned card in this set is below the minimum condition threshold
    val hasBelowConditionCards: Boolean = false,
    // Filtered owned count based on per-set override or global settings (null = use default ownedCards)
    val filteredOwnedCards: Int? = null,
    // Whether this summary uses a per-set override
    val hasOverride: Boolean = false,
    // Aggregated progress across all user-defined collections for this set
    val aggregatedTotalCards: Int = 0,
    val aggregatedOwnedCards: Int = 0,
    val collectionCount: Int = 0
) {
    /**
     * Whether this set has user-defined collections for aggregated progress.
     */
    val hasCollections: Boolean
        get() = collectionCount > 0

    /**
     * Get the effective owned count — uses aggregated if collections exist, else filtered/raw.
     */
    val effectiveOwnedCards: Int
        get() = if (hasCollections) aggregatedOwnedCards else (filteredOwnedCards ?: ownedCards)

    /**
     * Get the effective total cards — uses aggregated if collections exist, else raw totalCards.
     */
    val effectiveTotalCards: Int
        get() = if (hasCollections) aggregatedTotalCards else totalCards

    /**
     * Get the effective missing count based on effective owned count.
     */
    val effectiveMissing: Int
        get() = effectiveTotalCards - effectiveOwnedCards

    /**
     * Get the effective completion percentage (capped at 100%).
     */
    val effectivePercentage: Float
        get() = if (effectiveTotalCards > 0) minOf((effectiveOwnedCards.toFloat() / effectiveTotalCards) * 100f, 100f) else 0f

    /**
     * Whether the set is complete based on effective owned count.
     */
    val isEffectivelyComplete: Boolean
        get() = effectiveOwnedCards >= effectiveTotalCards
    /**
     * Whether this is a Japanese set.
     */
    val isJapanese: Boolean
        get() = region.isJapanese
    val fullSetPercentage: Float
        get() = if (totalCards > 0) minOf((ownedCards.toFloat() / totalCards) * 100f, 100f) else 0f

    val fullSetMissing: Int
        get() = totalCards - ownedCards

    val cuPercentage: Float
        get() = if (totalCUCards > 0) minOf((ownedCUCards.toFloat() / totalCUCards) * 100f, 100f) else 0f

    val cuMissing: Int
        get() = totalCUCards - ownedCUCards

    val isFullSetComplete: Boolean
        get() = ownedCards >= totalCards

    /**
     * Whether the user owns every card in the set in 1st Edition (any language).
     * This is the 1ED completion badge - a superset of Master completion.
     */
    val isFirstEditionComplete: Boolean
        get() = owned1EDCards >= totalCards

    /**
     * 1st Edition completion percentage (capped at 100%).
     */
    val firstEditionPercentage: Float
        get() = if (totalCards > 0) minOf((owned1EDCards.toFloat() / totalCards) * 100f, 100f) else 0f

    val isCommonsUncommonsComplete: Boolean
        get() = ownedCUCards >= totalCUCards

    /**
     * Whether the master frame variant is 100% complete.
     * This is the "atomic" completion - once a single variant reaches 100%,
     * the set is considered complete for that variant.
     */
    val isMasterFrameComplete: Boolean
        get() = masterFrame != null && masterFrame.ownedCount >= totalCards

    /**
     * Display percentage for the set - locked to 100% if master frame is complete,
     * otherwise shows actual master frame percentage.
     * This prevents extra cards from inflating the displayed completion.
     */
    val displayPercentage: Float
        get() = if (isMasterFrameComplete) 100f else masterFrameCompletionPercentage

    /**
     * Get the completion label for display.
     * Shows just the percentage without any language metadata.
     */
    fun getCompletionLabel(): String {
        return "${masterFrameCompletionPercentage.toInt()}%"
    }

    val goalStatus: CollectionRules.SetGoalStatus
        get() = CollectionRules.getSetGoalStatus(fullSetMissing, totalCards, ownedCards)

    /**
     * Total extra CU sets across all buckets.
     */
    val totalExtraCUSets: Int
        get() = extraCUSets.values.sum()

    /**
     * Display string for extra CU sets.
     */
    fun getExtraCUSetsDisplay(): String {
        if (totalExtraCUSets == 0) return ""
        val bucketStrings = extraCUSets
            .filter { it.value > 0 }
            .map { "${it.key.shortName}: ${it.value}" }
        return if (bucketStrings.isNotEmpty()) {
            "Extra CU: ${bucketStrings.joinToString(", ")}"
        } else ""
    }

    /**
     * Display string for missing cards needed for next extra CU set.
     */
    fun getMissingForNextExtraCUDisplay(): String {
        return if (missingForNextExtraCUSet > 0) {
            "Missing for next extra CU: $missingForNextExtraCUSet cards"
        } else ""
    }

    /**
     * Display label for the set with [JP] prefix for Japanese sets.
     */
    fun getDisplayLabel(): String {
        return if (isJapanese) "[JP] $setName" else setName
    }

    /**
     * Get the owned mix distribution as a compact display string.
     * Example: "ENG 1ED: 45%, ITA: 55%" (UNL is implicit, never shown)
     * For JP sets, returns empty string (no variant distribution shown).
     */
    fun getOwnedMixDisplay(): String {
        // JP sets never show variant distribution
        if (isJapanese) return ""
        if (ownedMixDistribution.isEmpty() || ownedCards == 0) return ""
        val mixStrings = ownedMixDistribution
            .filter { it.value > 0 }
            .map { (bucket, count) ->
                val percent = (count.toFloat() / ownedCards * 100).toInt()
                "${bucket.shortName}: $percent%"
            }
        return mixStrings.joinToString(", ")
    }

    /**
     * Get completion percentage relative to Master Frame.
     * When Master Frame is UNL, we don't show UNL gaps as missing.
     */
    val masterFrameCompletionPercentage: Float
        get() = masterFrame?.percentage ?: fullSetPercentage

    /**
     * Get missing count relative to Master Frame.
     * When Master Frame is UNL, missing = totalCards - ownedCards in that bucket.
     * When Master Frame is 1ED, missing = cards needed to reach full 1ED.
     */
    val masterFrameMissing: Int
        get() = if (masterFrame != null) {
            totalCards - masterFrame.ownedCount
        } else {
            fullSetMissing
        }

    /**
     * Whether this set has an upgrade opportunity.
     * True if Master Frame is UNL but some 1ED cards exist.
     */
    val hasUpgradeOpportunity: Boolean
        get() {
            if (masterFrame == null || masterFrame.isFirstEdition) return false
            // Check if any 1ED cards exist in extraCUSets
            return extraCUSets.any { it.key.edition == Edition.FIRST_EDITION && it.value > 0 }
        }

    /**
     * Get upgrade hint text if applicable.
     */
    fun getUpgradeHint(): String? {
        if (!hasUpgradeOpportunity) return null
        val firstEdCount = extraCUSets
            .filter { it.key.edition == Edition.FIRST_EDITION }
            .values.sum()
        return if (firstEdCount > 0) {
            "Has $firstEdCount 1st Edition cards"
        } else null
    }

    /**
     * Get CU completion per bucket as a display string.
     * Example: "ENG 1ED: 90%, ITA: 100%" (UNL is implicit, never shown)
     */
    fun getCUCompletionByBucketDisplay(): String {
        if (cuCompletionByBucket.isEmpty()) return ""
        val bucketStrings = cuCompletionByBucket
            .filter { it.value.ownedCount > 0 }
            .map { (bucket, info) ->
                val suffix = if (info.isComplete) " ✓" else ""
                "${bucket.shortName}: ${info.percentage.toInt()}%$suffix"
            }
        return bucketStrings.joinToString(", ")
    }

    /**
     * Get buckets with complete CU sets.
     */
    val completeCUBuckets: List<CollectionRules.CollectionBucket>
        get() = cuCompletionByBucket.filter { it.value.isComplete }.keys.toList()
}

/**
 * CU completion info for a specific bucket.
 */
data class CUBucketInfo(
    val ownedCount: Int,
    val percentage: Float,
    val isComplete: Boolean
)
