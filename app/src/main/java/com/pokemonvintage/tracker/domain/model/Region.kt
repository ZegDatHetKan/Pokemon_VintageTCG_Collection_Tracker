package com.pokemonvintage.tracker.domain.model

enum class Region(val displayName: String) {
    WESTERN("Western"),
    JAPANESE("Japanese"),
    PROMOS("Promos"),
    EXTRAS("Extras"),
    JP_PROMOS("Japanese Promos"),
    JP_EXTRAS("Japanese Extras"),
    JP_VENDING("Vending Machine Promos");

    val isWestern: Boolean
        get() = this == WESTERN || this == PROMOS || this == EXTRAS

    val isJapanese: Boolean
        get() = this == JAPANESE || this == JP_PROMOS || this == JP_EXTRAS || this == JP_VENDING
}
