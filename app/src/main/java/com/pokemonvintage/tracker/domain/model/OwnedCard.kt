package com.pokemonvintage.tracker.domain.model

import java.time.Instant

data class OwnedCard(
    val id: Long = 0,
    val cardId: String,
    val language: Language,
    val edition: Edition,
    val condition: Condition,
    val count: Int,
    val isShadowless: Boolean = false,
    val isNoRarity: Boolean = false,
    val isGraded: Boolean = false,
    val gradingCompany: GradingCompany? = null,
    val grade: Float? = null,
    val updatedAt: Instant = Instant.now(),
    val isLegacyInvalid: Boolean = false
) {
    val needsReplacement: Boolean
        get() = condition == Condition.HEAVY_PLAYED || condition == Condition.DAMAGED
}
