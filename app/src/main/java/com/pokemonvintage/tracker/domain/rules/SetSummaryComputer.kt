package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.SetCollectionRepository
import com.pokemonvintage.tracker.domain.model.CUBucketInfo
import com.pokemonvintage.tracker.domain.model.CollectionProgressSettings
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.LanguageSelection
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCompletionSummary
import com.pokemonvintage.tracker.domain.model.SetOverride
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SetSummaryComputer @Inject constructor(
    private val cardRepository: CardRepository,
    private val setCollectionRepository: SetCollectionRepository,
    private val collectionProgressCalculator: CollectionProgressCalculator
) {

    /**
     * Compute a single set's completion summary.
     * Uses condition-filtered queries when a minimum condition threshold is active.
     */
    suspend fun computeSetSummary(
        set: PokemonSet,
        minimumCondition: Condition,
        overrides: Map<String, SetOverride>,
        progressSettings: CollectionProgressSettings
    ): SetCompletionSummary {
        // Determine effective minimum condition: per-set override supersedes global
        val override = overrides[set.setId]
        val effectiveMinimumCondition = if (override != null && override.isEnabled && override.conditionOverride != null) {
            override.conditionOverride
        } else {
            minimumCondition
        }
        val hasConditionFilter = effectiveMinimumCondition != Condition.DAMAGED
        val acceptableConditions = if (hasConditionFilter) {
            effectiveMinimumCondition.acceptableConditionNames()
        } else {
            emptyList() // Not used when no filter
        }

        // Pass null when no condition filter, so repository chooses the right DAO method
        val conditionFilter = if (hasConditionFilter) acceptableConditions else null

        val totalCU = cardRepository.getCUCardCountBySet(set.setId)
        val ownedCU = cardRepository.getExtraCUCardCountBySet(set.setId, conditionFilter)
        val extraCUResult = cardRepository.computeExtraCUSets(set.setId, conditionFilter)
        val extraCUSetsMap = CollectionRules.convertBucketKeysToCollectionBuckets(extraCUResult.extraCUSetsByBucket)

        val missingForNextExtra = cardRepository.getMissingForNextExtraCUSet(set.setId)
        val masterFrame = cardRepository.computeMasterSetFrame(set.setId, set.totalCards, conditionFilter)
        val ownedMixDistribution = cardRepository.getOwnedMixDistribution(set.setId, conditionFilter)
        val hasDamagedCards = cardRepository.hasDamagedCardsInSet(set.setId)

        val hasBelowConditionCards = if (hasConditionFilter) {
            cardRepository.hasBelowConditionCardsInSet(set.setId, acceptableConditions)
        } else {
            false
        }

        val owned1EDCards = cardRepository.getOwned1EDCardCountBySet(set.setId, conditionFilter)
        val cuCompletionResult = cardRepository.getCUCompletionByBucket(set.setId, conditionFilter)
        val cuCompletionByBucket = cuCompletionResult.bucketCompletion.mapValues { (_, completion) ->
            CUBucketInfo(
                ownedCount = completion.ownedCount,
                percentage = completion.percentage,
                isComplete = completion.isComplete
            )
        }

        // Compute filtered owned count based on per-set override or global settings
        // Note: ownedMixDistribution is already condition-filtered, so language/edition filtering
        // is applied on top of the condition filter
        val (filteredOwnedCards, hasOverride) = computeFilteredOwnedCount(
            setId = set.setId,
            ownedMixDistribution = ownedMixDistribution,
            overrides = overrides,
            progressSettings = progressSettings
        )

        // The ownedCards for the summary should reflect condition filtering
        // Sum of all buckets in the (already condition-filtered) mix distribution
        val conditionFilteredOwnedCards = if (hasConditionFilter) {
            ownedMixDistribution.values.sum()
        } else {
            set.ownedCards
        }

        // Compute aggregated progress across user-defined collections
        val collections = setCollectionRepository.getCollectionsForSetOnce(set.setId)
        val (aggTotal, aggOwned) = if (collections.isNotEmpty()) {
            val cardRarities = cardRepository.getCardRaritiesBySet(set.setId)
            val ownedDetails = cardRepository.getOwnedCardDetailsForSet(set.setId)
            collectionProgressCalculator.computeAggregatedProgress(cardRarities, ownedDetails, collections)
        } else {
            0 to 0
        }

        return SetCompletionSummary(
            setId = set.setId,
            setName = set.name,
            region = set.region,
            totalCards = set.totalCards,
            ownedCards = conditionFilteredOwnedCards,
            owned1EDCards = owned1EDCards,
            totalCUCards = totalCU,
            ownedCUCards = ownedCU,
            extraCUSets = extraCUSetsMap,
            cuCompletionByBucket = cuCompletionByBucket,
            missingForNextExtraCUSet = missingForNextExtra.size,
            masterFrame = masterFrame,
            ownedMixDistribution = ownedMixDistribution,
            hasDamagedCards = hasDamagedCards,
            hasBelowConditionCards = hasBelowConditionCards,
            filteredOwnedCards = filteredOwnedCards,
            hasOverride = hasOverride,
            aggregatedTotalCards = aggTotal,
            aggregatedOwnedCards = aggOwned,
            collectionCount = collections.size
        )
    }

    /**
     * Compute filtered owned count based on per-set override or global settings.
     * Returns pair of (filtered count or null if no filtering, whether override is used).
     */
    private fun computeFilteredOwnedCount(
        setId: String,
        ownedMixDistribution: Map<CollectionRules.CollectionBucket, Int>,
        overrides: Map<String, SetOverride>,
        progressSettings: CollectionProgressSettings
    ): Pair<Int?, Boolean> {
        // Check for per-set override first
        val override = overrides[setId]
        if (override != null && override.isEnabled) {
            val filteredCount = computeFilteredCountForOverride(
                ownedMixDistribution = ownedMixDistribution,
                override = override
            )
            return filteredCount to true
        }

        // Fall back to global settings
        if (progressSettings.hasGlobalConstraints) {
            val filteredCount = computeFilteredCountForSettings(
                ownedMixDistribution = ownedMixDistribution,
                selectedLanguages = progressSettings.selectedLanguages,
                editionFilter = progressSettings.globalEdition
            )
            return filteredCount to false
        }

        // No filtering - use default owned count
        return null to false
    }

    /**
     * Compute filtered owned count for a per-set override.
     */
    private fun computeFilteredCountForOverride(
        ownedMixDistribution: Map<CollectionRules.CollectionBucket, Int>,
        override: SetOverride
    ): Int? {
        // If override has no constraints, no filtering needed
        if (override.selectedLanguages.isEmpty() && override.editionOverride == ProgressEditionFilter.ANY) {
            return null
        }

        // Filter the distribution and sum matching buckets
        return ownedMixDistribution.entries
            .filter { (bucket, _) ->
                val languageMatches = override.selectedLanguages.isEmpty() || bucket.language in override.selectedLanguages
                val editionMatches = when (override.editionOverride) {
                    ProgressEditionFilter.ANY -> true
                    ProgressEditionFilter.FIRST_EDITION -> bucket.edition == Edition.FIRST_EDITION
                    ProgressEditionFilter.UNLIMITED -> bucket.edition == Edition.UNLIMITED
                }
                languageMatches && editionMatches
            }
            .sumOf { it.value }
    }

    /**
     * Compute filtered owned count for global language/edition filter settings.
     */
    private fun computeFilteredCountForSettings(
        ownedMixDistribution: Map<CollectionRules.CollectionBucket, Int>,
        selectedLanguages: LanguageSelection,
        editionFilter: ProgressEditionFilter
    ): Int? {
        // If both are ANY, no filtering needed
        if (selectedLanguages.isEmpty() && editionFilter == ProgressEditionFilter.ANY) {
            return null
        }

        // Filter the distribution and sum matching buckets
        return ownedMixDistribution.entries
            .filter { (bucket, _) ->
                // Empty selectedLanguages = ANY (all languages match)
                val languageMatches = selectedLanguages.isEmpty() || bucket.language in selectedLanguages
                val editionMatches = when (editionFilter) {
                    ProgressEditionFilter.ANY -> true
                    ProgressEditionFilter.FIRST_EDITION -> bucket.edition == Edition.FIRST_EDITION
                    ProgressEditionFilter.UNLIMITED -> bucket.edition == Edition.UNLIMITED
                }
                languageMatches && editionMatches
            }
            .sumOf { it.value }
    }
}
