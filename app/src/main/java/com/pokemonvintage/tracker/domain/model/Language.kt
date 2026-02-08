package com.pokemonvintage.tracker.domain.model

enum class Language(val displayName: String, val code: String) {
    ENGLISH("English", "EN"),
    JAPANESE("Japanese", "JP"),
    GERMAN("German", "DE"),
    FRENCH("French", "FR"),
    ITALIAN("Italian", "IT"),
    SPANISH("Spanish", "ES"),
    PORTUGUESE("Portuguese", "PT"),
    DUTCH("Dutch", "NL"),
    KOREAN("Korean", "KO"),
    CHINESE("Chinese", "ZH"),
    RUSSIAN("Russian", "RU");

    companion object {
        /**
         * Single source of truth: Western languages available in user-facing selectors.
         * Japanese is handled via region visibility, not language selectors.
         * Korean is not used in any vintage Western set and is excluded.
         * Every language here is backed by real card data in at least one set.
         */
        val westernEntries: List<Language> = entries.filter { it != JAPANESE && it != KOREAN }
    }
}
