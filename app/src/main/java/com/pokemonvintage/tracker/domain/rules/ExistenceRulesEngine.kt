package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.Region

/**
 * Represents a printable variant of a card (e.g., "1st Edition", "Unlimited", "Shadowless").
 * This replaces the scattered Edition enum + boolean flags approach.
 */
data class CardVariant(
    val id: String,
    val displayName: String,
    val allowedLanguages: Set<Language>? = null
) {
    companion object {
        // Standard variants (all sets)
        val FIRST_EDITION = CardVariant("first_edition", "1st Edition")
        val UNLIMITED = CardVariant("unlimited", "Unlimited")

        // Base Set English-only variants
        val FIRST_EDITION_SHADOWLESS = CardVariant(
            "first_edition_shadowless",
            "1st Edition Shadowless",
            allowedLanguages = setOf(Language.ENGLISH)
        )
        val UNLIMITED_1999 = CardVariant(
            "unlimited_1999",
            "Unlimited (1999)",
            allowedLanguages = setOf(Language.ENGLISH)
        )
        val UNLIMITED_1999_2000 = CardVariant(
            "unlimited_1999_2000",
            "Unlimited (1999-2000)",
            allowedLanguages = setOf(Language.ENGLISH)
        )

        // Japanese Base Set variant
        val NO_RARITY = CardVariant(
            "no_rarity",
            "No Rarity Symbol",
            allowedLanguages = setOf(Language.JAPANESE)
        )

        // Jungle variant
        val NO_SYMBOL = CardVariant(
            "no_symbol",
            "No Symbol",
            allowedLanguages = setOf(Language.ENGLISH)
        )
    }
}

/**
 * Captures the user's collection mode settings that gate variant visibility.
 */
data class CollectionMode(
    val nerdModeEnabled: Boolean = false
)

/**
 * Per-card existence rules override (e.g., loaded from a seed JSON).
 * When present, these take priority over set-level fallback rules.
 */
data class CardExistenceOverride(
    val cardId: String,
    val allowedLanguages: Set<Language>,
    val variantsByLanguage: Map<Language, List<CardVariant>> = emptyMap()
)

/**
 * Source interface for per-card existence overrides.
 * Implementations can load from JSON seed files, database, or other sources.
 */
interface CardExistenceOverrideSource {
    /**
     * Returns per-card override rules for the given card, or null if no override exists.
     */
    fun getOverride(cardId: String): CardExistenceOverride?
}

/**
 * Centralized existence rules engine — single source of truth for:
 *   - Which languages are valid for a given card
 *   - Which variants are valid for a given card + language
 *   - Whether a specific selection is valid
 *
 * Supports:
 *   - Set-level fallback rules (when no per-card JSON override exists)
 *   - Per-card overrides (e.g., from Black Star seed JSON)
 *   - Per-variant language whitelists
 *   - Nerd mode gating
 */
object ExistenceRulesEngine {

    // All Western languages — delegates to the single source of truth
    private val allWesternLanguages: Set<Language> = Language.westernEntries.toSet()

    /**
     * CANONICAL language map for Western sets — SINGLE SOURCE OF TRUTH.
     * Each entry lists the languages that set was historically printed in.
     * All UI and logic MUST reference this map. No duplicated language lists elsewhere.
     * Sets not listed here fall back to [allWesternLanguages].
     *
     * INVARIANT: Every Western set MUST include English. The [ensureEnglish] helper
     * enforces this at query time so that even if a map entry omits English by mistake,
     * the public API always returns English for Western sets.
     */
    val westernSetLanguages: Map<String, Set<Language>> = mapOf(
        // Base Set: EN, FR, DE, IT, ES, NL, PT, RU, ZH
        "base1" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN, Language.SPANISH, Language.DUTCH,
            Language.PORTUGUESE, Language.RUSSIAN, Language.CHINESE
        ),
        // Jungle: EN, FR, DE, IT, ES, PT, RU
        "jungle" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN, Language.SPANISH, Language.PORTUGUESE,
            Language.RUSSIAN
        ),
        // Fossil: EN, FR, DE, IT, ES, NL, PT, RU
        "fossil" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN, Language.SPANISH, Language.DUTCH,
            Language.PORTUGUESE, Language.RUSSIAN
        ),
        // Base Set 2: EN only
        "base2" to setOf(Language.ENGLISH),
        // Team Rocket: EN, FR, DE, IT
        "base5" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN
        ),
        // Gym Heroes: EN only
        "gym1" to setOf(Language.ENGLISH),
        // Gym Challenge: EN only
        "gym2" to setOf(Language.ENGLISH),
        // Southern Islands: EN only
        "southern_islands" to setOf(Language.ENGLISH),
        // JP Southern Islands: JP only
        "jp_southern_islands" to setOf(Language.JAPANESE),
        // Neo Genesis: EN, FR, DE, IT, ES
        "neo1" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN, Language.SPANISH
        ),
        // Neo Discovery: EN, FR, DE, IT
        "neo2" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN
        ),
        // Neo Revelation: EN, FR, DE, IT
        "neo3" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN
        ),
        // Neo Destiny: EN, FR, DE, IT
        "neo4" to setOf(
            Language.ENGLISH, Language.FRENCH, Language.GERMAN,
            Language.ITALIAN
        )
    )

    /**
     * Ensures English is always present in a Western set's language set.
     * Every Western set was printed in English; this guard prevents
     * accidental removal from the canonical map.
     */
    private fun ensureEnglish(languages: Set<Language>): Set<Language> {
        return if (Language.ENGLISH in languages) languages else languages + Language.ENGLISH
    }

    // Registered per-card override sources (e.g., Black Star JSON)
    private val overrideSources = mutableListOf<CardExistenceOverrideSource>()

    /**
     * Register a [CardExistenceOverrideSource] that provides per-card rules.
     * Sources are queried in registration order; the first match wins.
     */
    fun registerOverrideSource(source: CardExistenceOverrideSource) {
        if (source !in overrideSources) {
            overrideSources.add(source)
        }
    }

    /**
     * Clear all registered override sources (useful for testing).
     */
    fun clearOverrideSources() {
        overrideSources.clear()
    }

    // ==================== Public API ====================

    /**
     * Returns the set of languages that are valid for the given card.
     *
     * @param cardId Card identifier
     * @param setId Set identifier (e.g., "base1", "jungle")
     * @param region Category of the set (WESTERN, JAPANESE, PROMOS, EXTRAS)
     * @param mode Current collection mode settings
     * @return Set of valid languages for this card
     */
    fun allowedLanguages(
        cardId: String,
        setId: String,
        region: Region,
        mode: CollectionMode = CollectionMode()
    ): Set<Language> {
        // Check per-card override first
        val override = findOverride(cardId)
        if (override != null) {
            return override.allowedLanguages
        }

        // Set-level fallback: use region + setId to determine allowed languages
        return when {
            region.isJapanese -> setOf(Language.JAPANESE)
            region == Region.WESTERN -> ensureEnglish(westernSetLanguages[setId] ?: allWesternLanguages)
            else -> {
                // PROMOS / EXTRAS: Check canonical map first (e.g., Southern Islands is EN-only)
                // then fall back to all languages for unconstrained promo/extras sets
                westernSetLanguages[setId] ?: Language.entries.toSet()
            }
        }
    }

    /**
     * Returns the list of variants that are valid for the given card + language.
     *
     * @param cardId Card identifier
     * @param setId Set identifier
     * @param region Category of the set
     * @param language Selected language
     * @param mode Current collection mode settings
     * @return List of valid variants for this card + language
     */
    fun allowedVariants(
        cardId: String,
        setId: String,
        region: Region,
        language: Language,
        mode: CollectionMode = CollectionMode()
    ): List<CardVariant> {
        // Check per-card override first
        val override = findOverride(cardId)
        if (override != null) {
            return overrideVariants(override, language, mode)
        }

        // Set-level fallback
        return setLevelVariants(setId, region, language, mode)
    }

    /**
     * Validates whether a specific card + language + variant combination is valid.
     *
     * @param cardId Card identifier
     * @param setId Set identifier
     * @param region Category of the set
     * @param language Selected language
     * @param variant Selected variant
     * @param mode Current collection mode settings
     * @return true if the combination is valid
     */
    fun isValidSelection(
        cardId: String,
        setId: String,
        region: Region,
        language: Language,
        variant: CardVariant,
        mode: CollectionMode = CollectionMode()
    ): Boolean {
        // Language must be allowed for this card
        if (language !in allowedLanguages(cardId, setId, region, mode)) {
            return false
        }

        // Variant must be in the allowed variants for this card + language
        val variants = allowedVariants(cardId, setId, region, language, mode)
        return variants.any { it.id == variant.id }
    }

    // ==================== Shadowless Rules ====================

    /** Machamp is always 1st Edition in Base Set (only print run). */
    private const val MACHAMP_BASE_SET_CARD_ID = "base1-8"

    /**
     * Returns true if the Shadowless toggle should be shown for the given set + language.
     * Shadowless is available ONLY for Base Set (base1) English cards.
     */
    fun isShadowlessAvailable(setId: String, language: Language): Boolean {
        return setId == "base1" && language == Language.ENGLISH
    }

    /**
     * Overload for backward compatibility when language is not yet known.
     * Returns true if Shadowless could be available for any language in this set.
     */
    fun isShadowlessAvailable(setId: String, region: Region, mode: CollectionMode): Boolean {
        return setId == "base1" && region == Region.WESTERN
    }

    /**
     * Returns true if Shadowless must be forced ON (user cannot toggle it off).
     * Rules:
     * - Base Set + English + 1st Edition → always Shadowless (forced ON)
     * - Machamp + English → always Shadowless (forced ON, since Machamp is always 1st Ed)
     */
    fun isShadowlessForced(cardId: String, setId: String, language: Language, edition: Edition): Boolean {
        if (setId != "base1" || language != Language.ENGLISH) return false
        // English Base Set 1st Edition is always Shadowless
        return edition == Edition.FIRST_EDITION
    }

    /**
     * Returns true if the edition must be forced to 1st Edition for this card.
     * Currently only Machamp in Base Set is always 1st Edition.
     */
    fun isEditionForced(cardId: String, setId: String): Edition? {
        if (cardId == MACHAMP_BASE_SET_CARD_ID && setId == "base1") {
            return Edition.FIRST_EDITION
        }
        return null
    }

    /**
     * Normalizes the isShadowless flag based on rules, ensuring no invalid states.
     * Call this before persisting.
     *
     * @return the corrected isShadowless value
     */
    fun normalizeShadowless(
        cardId: String,
        setId: String,
        language: Language,
        edition: Edition,
        isShadowless: Boolean
    ): Boolean {
        // Shadowless only exists for Base Set English
        if (setId != "base1" || language != Language.ENGLISH) return false
        // English Base Set 1st Edition is always Shadowless
        if (edition == Edition.FIRST_EDITION) return true
        // Unlimited English Base Set: user's choice
        return isShadowless
    }

    /**
     * Normalizes the edition based on rules, ensuring no invalid states.
     * Call this before persisting.
     *
     * @return the corrected edition value
     */
    fun normalizeEdition(cardId: String, setId: String, edition: Edition): Edition {
        val forced = isEditionForced(cardId, setId)
        return forced ?: edition
    }

    /**
     * Returns true if the No Rarity variant is available for the given set + mode.
     * Replaces the hardcoded `nerdModeEnabled && setId == "jp-base"` pattern.
     */
    fun isNoRarityAvailable(setId: String, region: Region, mode: CollectionMode): Boolean {
        val variants = allowedVariants(
            cardId = "", setId = setId, region = region,
            language = Language.JAPANESE, mode = mode
        )
        return variants.any { it.id == CardVariant.NO_RARITY.id }
    }

    /**
     * Returns the set of languages that a given set was printed in.
     * This is a set-level query (no card ID needed) suitable for collection filter UIs.
     */
    fun allowedLanguagesForSet(setId: String, region: Region): Set<Language> {
        return when {
            region.isJapanese -> setOf(Language.JAPANESE)
            region == Region.WESTERN -> ensureEnglish(westernSetLanguages[setId] ?: allWesternLanguages)
            else -> westernSetLanguages[setId] ?: Language.entries.toSet() // PROMOS / EXTRAS
        }
    }

    // ==================== Internal: Per-card Override Logic ====================

    private fun findOverride(cardId: String): CardExistenceOverride? {
        return overrideSources.firstNotNullOfOrNull { it.getOverride(cardId) }
    }

    private fun overrideVariants(
        override: CardExistenceOverride,
        language: Language,
        mode: CollectionMode
    ): List<CardVariant> {
        // If the override has per-language variant data and nerd mode is enabled
        val languageVariants = override.variantsByLanguage[language]
        if (languageVariants != null && mode.nerdModeEnabled) {
            return languageVariants.filter { variant ->
                isVariantAllowedForLanguage(variant, language)
            }
        }

        // If nerd mode is off, promos/extras only get the standard "unlimited" variant
        return listOf(CardVariant.UNLIMITED)
    }

    // ==================== Internal: Set-Level Fallback Rules ====================

    private fun setLevelVariants(
        setId: String,
        region: Region,
        language: Language,
        mode: CollectionMode
    ): List<CardVariant> {
        return when {
            // Japanese language always gets "unlimited" only
            language == Language.JAPANESE -> japaneseVariants(setId, mode)

            // Western sets
            region == Region.WESTERN -> westernSetVariants(setId, language, mode)

            // Promos & Extras: western languages get "unlimited" only (no 1ED for promos)
            region == Region.PROMOS || region == Region.EXTRAS || region == Region.JP_PROMOS -> {
                listOf(CardVariant.UNLIMITED)
            }

            else -> listOf(CardVariant.UNLIMITED)
        }
    }

    private fun japaneseVariants(setId: String, mode: CollectionMode): List<CardVariant> {
        val variants = mutableListOf(CardVariant.UNLIMITED)

        // Base Set (jp-base) has "no rarity" variant, gated by nerd mode
        if (setId == "jp-base" && mode.nerdModeEnabled) {
            variants.add(CardVariant.NO_RARITY)
        }

        return variants
    }

    private fun westernSetVariants(
        setId: String,
        language: Language,
        mode: CollectionMode
    ): List<CardVariant> {
        return when (setId) {
            "base1" -> baseSetEnglishVariants(language, mode)
            "jungle" -> jungleVariants(language, mode)
            else -> defaultWesternVariants()
        }
    }

    private fun baseSetEnglishVariants(language: Language, mode: CollectionMode): List<CardVariant> {
        val variants = mutableListOf<CardVariant>()

        if (language == Language.ENGLISH) {
            // English Base Set variant rules:
            // - 1st Edition: always available (implicitly Shadowless)
            // - Unlimited (1999): always available (can optionally be Shadowless)
            // - Unlimited (1999-2000): only if nerd_mode=true
            // Note: Shadowless is tracked via the isShadowless boolean, not as a separate variant
            variants.add(CardVariant.FIRST_EDITION)
            variants.add(CardVariant.UNLIMITED_1999)
            if (mode.nerdModeEnabled) {
                variants.add(CardVariant.UNLIMITED_1999_2000)
            }
        } else {
            // Non-English Western Base Set: standard 1ED + UNL
            variants.add(CardVariant.FIRST_EDITION)
            variants.add(CardVariant.UNLIMITED)
        }

        return variants
    }

    private fun jungleVariants(language: Language, mode: CollectionMode): List<CardVariant> {
        val variants = mutableListOf(
            CardVariant.FIRST_EDITION,
            CardVariant.UNLIMITED
        )

        // "No Symbol" error variant, only English, available at base nerd level
        if (language == Language.ENGLISH) {
            variants.add(CardVariant.NO_SYMBOL)
        }

        return variants
    }

    private fun defaultWesternVariants(): List<CardVariant> {
        return listOf(
            CardVariant.FIRST_EDITION,
            CardVariant.UNLIMITED
        )
    }

    // ==================== Internal: Language Filtering ====================

    /**
     * Check if a variant is allowed for a specific language,
     * respecting per-variant language whitelists.
     */
    private fun isVariantAllowedForLanguage(variant: CardVariant, language: Language): Boolean {
        // If variant has no language restriction, it's allowed for all languages
        val allowed = variant.allowedLanguages ?: return true
        return language in allowed
    }
}
