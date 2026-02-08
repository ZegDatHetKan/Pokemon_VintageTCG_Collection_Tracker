package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.domain.model.CardRarityCategory
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCollection

/**
 * Shared filter logic for matching owned cards against collection constraints.
 * Used by MissingCardsViewModel, MissingCardsForSetViewModel, TradablesViewModel,
 * and SetAnalyticsViewModel to determine if a card satisfies a collection's
 * language/edition/condition/rarity requirements.
 */
object CollectionFilterUtils {

    /**
     * Returns true if a card's rarity falls within the collection's subset filter.
     * If the collection accepts all rarities, always returns true.
     */
    fun cardMatchesSubset(rarity: String?, collection: SetCollection): Boolean {
        if (collection.isSubsetAll) return true
        return matchesRaritySubset(rarity, collection.cardSubset)
    }

    /**
     * Returns true if a card's rarity matches any of the given rarity categories.
     * Handles both full names ("Common", "Uncommon") and abbreviations ("C", "U").
     */
    fun matchesRaritySubset(rarity: String?, subset: Set<CardRarityCategory>): Boolean {
        if (rarity == null) return false
        val lowerRarity = rarity.lowercase()
        return subset.any { category ->
            when (category) {
                CardRarityCategory.COMMON -> (lowerRarity.contains("common") && !lowerRarity.contains("uncommon")) || lowerRarity == "c"
                CardRarityCategory.UNCOMMON -> lowerRarity.contains("uncommon") || lowerRarity == "u"
                CardRarityCategory.HOLO -> lowerRarity.contains("holo")
                CardRarityCategory.RARE -> (lowerRarity.contains("rare") && !lowerRarity.contains("holo")) ||
                    (!lowerRarity.contains("common") && !lowerRarity.contains("uncommon") && !lowerRarity.contains("holo") && lowerRarity != "c" && lowerRarity != "u")
            }
        }
    }

    /**
     * Returns true if a card's language matches the collection's language filter.
     * If the collection accepts any language, always returns true.
     */
    fun matchesLanguageFilter(cardLanguage: String, collection: SetCollection): Boolean {
        if (collection.isLanguageAny) return true
        return try {
            Language.valueOf(cardLanguage) in collection.languages
        } catch (_: Exception) { false }
    }

    /**
     * Returns true if a card's edition matches the given edition filter.
     * Shadowless is treated as Unlimited for filtering purposes.
     */
    fun matchesEditionFilter(cardEdition: String, filter: ProgressEditionFilter): Boolean {
        return when (filter) {
            ProgressEditionFilter.ANY -> true
            ProgressEditionFilter.FIRST_EDITION -> cardEdition == Edition.FIRST_EDITION.name
            ProgressEditionFilter.UNLIMITED -> cardEdition == Edition.UNLIMITED.name || cardEdition == "SHADOWLESS"
        }
    }

    /**
     * Returns true if a card's condition meets the minimum condition threshold.
     * If no minimum is set, always returns true.
     */
    fun matchesConditionFilter(cardCondition: String, minCondition: Condition?): Boolean {
        if (minCondition == null) return true
        val acceptable = minCondition.acceptableConditionNames()
        return cardCondition in acceptable
    }
}
