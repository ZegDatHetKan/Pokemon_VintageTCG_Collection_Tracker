package com.pokemonvintage.tracker.domain.model

/**
 * Edition constraint for Collection Progress.
 */
enum class ProgressEditionFilter {
    ANY,
    FIRST_EDITION,
    UNLIMITED
}

/**
 * Language filter for Collection Progress per-set overrides.
 * Allows selecting ANY (all languages) or a specific language.
 */
sealed class ProgressLanguageFilter {
    object ANY : ProgressLanguageFilter() {
        override val displayName: String = "Any Language"
        override fun toString(): String = "ANY"
    }

    data class Specific(val language: Language) : ProgressLanguageFilter() {
        override val displayName: String = language.displayName
        override fun toString(): String = language.name
    }

    abstract val displayName: String

    companion object {
        /**
         * Get all possible filter values: ANY + western languages.
         * Japanese is excluded because it is handled via region visibility.
         */
        fun allValues(): List<ProgressLanguageFilter> = listOf(ANY) + Language.westernEntries.map { Specific(it) }

        /**
         * Parse from string representation (e.g., from stored preference).
         */
        fun fromString(value: String): ProgressLanguageFilter {
            if (value == "ANY") return ANY
            return try {
                Specific(Language.valueOf(value))
            } catch (e: Exception) {
                ANY
            }
        }
    }
}

/**
 * Language selection for Collection Progress.
 *
 * - Empty set means ANY language (ignore language completely)
 * - Single language means filter to that language only
 * - Multiple languages means show separate progress bars per language
 */
typealias LanguageSelection = Set<Language>

/**
 * Settings for Collection Progress section on Dashboard.
 */
data class CollectionProgressSettings(
    // Empty set = ANY (ignore language). Non-empty = filter to those languages.
    val selectedLanguages: LanguageSelection = emptySet(),
    val globalEdition: ProgressEditionFilter = ProgressEditionFilter.ANY,
    val hiddenSetIds: Set<String> = emptySet(),
    val showWesternSets: Boolean = true,
    val showJapaneseSets: Boolean = true,
    val preferredLanguages: List<Language> = listOf(Language.ENGLISH),
    val disabledLanguages: Set<Language> = emptySet(),
    val nerdModeEnabled: Boolean = false,
    val minimumCondition: Condition = Condition.LIGHT_PLAYED,
    val showTotalProgressBar: Boolean = true,
    val tradeGridViewEnabled: Boolean = false
) {
    /**
     * Whether language filter is set to ANY (no language constraint).
     */
    val isLanguageAny: Boolean
        get() = selectedLanguages.isEmpty()

    /**
     * Whether any global constraint is active (not ANY for both language and edition).
     */
    val hasGlobalConstraints: Boolean
        get() = selectedLanguages.isNotEmpty() || globalEdition != ProgressEditionFilter.ANY

    /**
     * Get languages available for language pickers (not disabled).
     * Uses westernEntries to exclude Japanese (handled via region visibility).
     */
    val enabledLanguages: List<Language>
        get() = Language.westernEntries.filter { it !in disabledLanguages }

    /**
     * Get non-preferred enabled languages (shown under "+").
     */
    val otherEnabledLanguages: List<Language>
        get() = enabledLanguages.filter { it !in preferredLanguages }
}
