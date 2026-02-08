package com.pokemonvintage.tracker.domain.model

enum class Condition(val displayName: String, val abbreviation: String) {
    MINT("Mint", "M"),
    NEAR_MINT("Near Mint", "NM"),
    LIGHT_PLAYED("Light Played", "LP"),
    MODERATE_PLAYED("Moderate Played", "MP"),
    HEAVY_PLAYED("Heavy Played", "HP"),
    DAMAGED("Damaged", "DMG");

    /**
     * Returns the list of condition names that meet or exceed this minimum threshold.
     * Conditions are ordered best-to-worst: MINT(0) > NEAR_MINT(1) > ... > DAMAGED(5).
     * A condition "meets" the threshold if its ordinal <= this threshold's ordinal.
     */
    fun acceptableConditionNames(): List<String> {
        return entries.filter { it.ordinal <= this.ordinal }.map { it.name }
    }
}
