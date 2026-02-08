package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.data.local.dao.CardRarityInfo
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDetail
import com.pokemonvintage.tracker.domain.model.CardRarityCategory
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCollection
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CollectionProgressCalculator @Inject constructor() {

    /**
     * Compute aggregated progress across all user-defined collections for a set.
     * For each collection, computes:
     *   - target cards: number of cards in the set matching the collection's rarity subset
     *   - owned matching cards: distinct owned cards matching ALL collection constraints
     * Returns (totalTargetCards, totalOwnedMatchingCards) as a Pair summed across all collections.
     */
    fun computeAggregatedProgress(
        cardRarities: List<CardRarityInfo>,
        ownedDetails: List<OwnedCardDetail>,
        collections: List<SetCollection>
    ): Pair<Int, Int> {
        var totalTargetCards = 0
        var totalOwnedMatchingCards = 0

        for (collection in collections) {
            // Target cards: those matching the collection's rarity subset filter
            val matchingCardIds = if (collection.isSubsetAll) {
                cardRarities.map { it.cardId }.toSet()
            } else {
                cardRarities.filter { matchesRaritySubset(it.rarity, collection.cardSubset) }
                    .map { it.cardId }.toSet()
            }
            totalTargetCards += matchingCardIds.size

            // Owned matching: distinct owned cards matching ALL constraints (language, edition, condition)
            val ownedMatchingCards = ownedDetails
                .filter { detail ->
                    // Card must be in the rarity-matching set
                    detail.cardId in matchingCardIds &&
                    // Language constraint
                    (collection.isLanguageAny || try {
                        Language.valueOf(detail.language) in collection.languages
                    } catch (_: Exception) { false }) &&
                    // Edition constraint
                    matchesEditionFilter(detail.edition, collection.edition) &&
                    // Condition constraint
                    matchesConditionFilter(detail.condition, collection.minCondition)
                }
                .map { it.cardId }
                .distinct()
            totalOwnedMatchingCards += ownedMatchingCards.size
        }

        return totalTargetCards to totalOwnedMatchingCards
    }

    /**
     * Check if a card's rarity string matches any of the selected CardRarityCategory values.
     */
    private fun matchesRaritySubset(rarity: String?, subset: Set<CardRarityCategory>): Boolean {
        if (rarity == null) return false
        val lowerRarity = rarity.lowercase()
        return subset.any { category ->
            when (category) {
                CardRarityCategory.COMMON -> lowerRarity.contains("common") && !lowerRarity.contains("uncommon") || lowerRarity == "c"
                CardRarityCategory.UNCOMMON -> lowerRarity.contains("uncommon") || lowerRarity == "u"
                CardRarityCategory.HOLO -> lowerRarity.contains("holo")
                CardRarityCategory.RARE -> (lowerRarity.contains("rare") && !lowerRarity.contains("holo")) ||
                    (!lowerRarity.contains("common") && !lowerRarity.contains("uncommon") && !lowerRarity.contains("holo") && lowerRarity != "c" && lowerRarity != "u")
            }
        }
    }

    /**
     * Check if an owned card's edition matches the collection's edition filter.
     */
    private fun matchesEditionFilter(cardEdition: String, filter: ProgressEditionFilter): Boolean {
        return when (filter) {
            ProgressEditionFilter.ANY -> true
            ProgressEditionFilter.FIRST_EDITION -> cardEdition == Edition.FIRST_EDITION.name
            ProgressEditionFilter.UNLIMITED -> cardEdition == Edition.UNLIMITED.name || cardEdition == "SHADOWLESS"
        }
    }

    /**
     * Check if an owned card's condition meets the minimum condition threshold.
     */
    private fun matchesConditionFilter(cardCondition: String, minCondition: Condition?): Boolean {
        if (minCondition == null) return true
        val acceptable = minCondition.acceptableConditionNames()
        return cardCondition in acceptable
    }
}
