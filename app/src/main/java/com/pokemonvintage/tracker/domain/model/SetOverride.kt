package com.pokemonvintage.tracker.domain.model

/**
 * Per-set override for language and edition constraints.
 * When enabled, this overrides global constraints for a specific set.
 */
data class SetOverride(
    val setId: String,
    // Language override: ANY or a specific language
    val languageOverride: ProgressLanguageFilter = ProgressLanguageFilter.ANY,
    val editionOverride: ProgressEditionFilter = ProgressEditionFilter.ANY,
    val isEnabled: Boolean = true,
    // Keep for backwards compatibility with existing multi-language selection
    val selectedLanguages: LanguageSelection = emptySet(),
    // Per-set minimum condition override (null = use global setting)
    val conditionOverride: Condition? = null
) {
    /**
     * Whether this override has any constraint active (not ANY).
     */
    val hasConstraints: Boolean
        get() = languageOverride !is ProgressLanguageFilter.ANY ||
                editionOverride != ProgressEditionFilter.ANY ||
                conditionOverride != null
}
