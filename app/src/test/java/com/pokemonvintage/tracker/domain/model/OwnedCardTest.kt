package com.pokemonvintage.tracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnedCardTest {

    // ─── needsReplacement ───

    @Test
    fun `needsReplacement true for DAMAGED`() {
        assertTrue(makeCard(Condition.DAMAGED).needsReplacement)
    }

    @Test
    fun `needsReplacement true for HEAVY_PLAYED`() {
        assertTrue(makeCard(Condition.HEAVY_PLAYED).needsReplacement)
    }

    @Test
    fun `needsReplacement false for MODERATE_PLAYED`() {
        assertFalse(makeCard(Condition.MODERATE_PLAYED).needsReplacement)
    }

    @Test
    fun `needsReplacement false for LIGHT_PLAYED`() {
        assertFalse(makeCard(Condition.LIGHT_PLAYED).needsReplacement)
    }

    @Test
    fun `needsReplacement false for NEAR_MINT`() {
        assertFalse(makeCard(Condition.NEAR_MINT).needsReplacement)
    }

    @Test
    fun `needsReplacement false for MINT`() {
        assertFalse(makeCard(Condition.MINT).needsReplacement)
    }

    // ─── Condition.acceptableConditionNames ───

    @Test
    fun `MINT acceptableConditionNames includes only MINT`() {
        assertEquals(listOf("MINT"), Condition.MINT.acceptableConditionNames())
    }

    @Test
    fun `NEAR_MINT acceptableConditionNames includes MINT and NEAR_MINT`() {
        assertEquals(
            listOf("MINT", "NEAR_MINT"),
            Condition.NEAR_MINT.acceptableConditionNames()
        )
    }

    @Test
    fun `LIGHT_PLAYED acceptableConditionNames includes MINT through LIGHT_PLAYED`() {
        assertEquals(
            listOf("MINT", "NEAR_MINT", "LIGHT_PLAYED"),
            Condition.LIGHT_PLAYED.acceptableConditionNames()
        )
    }

    @Test
    fun `DAMAGED acceptableConditionNames includes all conditions`() {
        assertEquals(
            listOf("MINT", "NEAR_MINT", "LIGHT_PLAYED", "MODERATE_PLAYED", "HEAVY_PLAYED", "DAMAGED"),
            Condition.DAMAGED.acceptableConditionNames()
        )
    }

    // ─── Validation constraints (documenting invariants) ───

    @Test
    fun `graded card with company and grade is valid`() {
        val card = OwnedCard(
            cardId = "base1-4",
            language = Language.ENGLISH,
            edition = Edition.FIRST_EDITION,
            condition = Condition.MINT,
            count = 1,
            isGraded = true,
            gradingCompany = GradingCompany.PSA,
            grade = 10.0f
        )
        // Validation: graded card must have company and grade
        assertTrue(card.isGraded)
        assertEquals(GradingCompany.PSA, card.gradingCompany)
        assertEquals(10.0f, card.grade!!, 0.01f)
    }

    @Test
    fun `ungraded card has null company and grade`() {
        val card = makeCard(Condition.NEAR_MINT)
        assertFalse(card.isGraded)
        assertEquals(null, card.gradingCompany)
        assertEquals(null, card.grade)
    }

    @Test
    fun `default values are correct`() {
        val card = OwnedCard(
            cardId = "base1-1",
            language = Language.ENGLISH,
            edition = Edition.UNLIMITED,
            condition = Condition.LIGHT_PLAYED,
            count = 1
        )
        assertEquals(0L, card.id)
        assertFalse(card.isShadowless)
        assertFalse(card.isNoRarity)
        assertFalse(card.isGraded)
        assertFalse(card.isLegacyInvalid)
    }

    // ─── Helpers ───

    private fun makeCard(condition: Condition) = OwnedCard(
        cardId = "base1-4",
        language = Language.ENGLISH,
        edition = Edition.UNLIMITED,
        condition = condition,
        count = 1
    )
}
