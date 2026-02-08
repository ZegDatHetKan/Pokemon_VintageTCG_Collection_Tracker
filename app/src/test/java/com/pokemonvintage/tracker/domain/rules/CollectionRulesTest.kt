package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionRulesTest {

    // ─── Test 1: compareEditions(FIRST_EDITION, UNLIMITED) returns positive ───

    @Test
    fun `compareEditions FIRST_EDITION vs UNLIMITED returns positive`() {
        val result = CollectionRules.compareEditions(Edition.FIRST_EDITION, Edition.UNLIMITED)
        assertTrue("FIRST_EDITION should be better than UNLIMITED", result > 0)
    }

    // ─── Test 2: isBetterEdition(FIRST_EDITION, UNLIMITED) returns true ───

    @Test
    fun `isBetterEdition FIRST_EDITION vs UNLIMITED returns true`() {
        assertTrue(CollectionRules.isBetterEdition(Edition.FIRST_EDITION, Edition.UNLIMITED))
    }

    // ─── Test 3: isCURarity('Holo Rare') returns false ───

    @Test
    fun `isCURarity Holo Rare returns false`() {
        assertFalse(CollectionRules.isCURarity("Holo Rare"))
    }

    // ─── Test 4: isCURarity('Common') returns true ───

    @Test
    fun `isCURarity Common returns true`() {
        assertTrue(CollectionRules.isCURarity("Common"))
    }

    // ─── Test 5: getSetGoalStatus(0, 102, 102) returns COMPLETE ───

    @Test
    fun `getSetGoalStatus with zero missing returns COMPLETE`() {
        assertEquals(
            CollectionRules.SetGoalStatus.COMPLETE,
            CollectionRules.getSetGoalStatus(missingCount = 0, totalCards = 102, ownedCount = 102)
        )
    }

    // ─── Test 6: getSetGoalStatus(5, 102, 97) returns CLOSE ───

    @Test
    fun `getSetGoalStatus with 5 missing returns CLOSE`() {
        assertEquals(
            CollectionRules.SetGoalStatus.CLOSE,
            CollectionRules.getSetGoalStatus(missingCount = 5, totalCards = 102, ownedCount = 97)
        )
    }

    // ─── Test 7: needsReplacement(HEAVY_PLAYED) returns true ───

    @Test
    fun `needsReplacement HEAVY_PLAYED returns true`() {
        assertTrue(CollectionRules.needsReplacement(Condition.HEAVY_PLAYED))
    }

    // ─── Test 8: needsReplacement(NEAR_MINT) returns false ───

    @Test
    fun `needsReplacement NEAR_MINT returns false`() {
        assertFalse(CollectionRules.needsReplacement(Condition.NEAR_MINT))
    }

    // ─── Test 9: parseBucketKey('ITALIAN_FIRST_EDITION') returns correct CollectionBucket ───

    @Test
    fun `parseBucketKey ITALIAN_FIRST_EDITION returns correct CollectionBucket`() {
        val result = CollectionRules.parseBucketKey("ITALIAN_FIRST_EDITION")
        assertEquals(
            CollectionRules.CollectionBucket(Edition.FIRST_EDITION, Language.ITALIAN),
            result
        )
    }

    // ─── Test 10: parseBucketKey('INVALID_STRING') returns null ───

    @Test
    fun `parseBucketKey INVALID_STRING returns null`() {
        assertNull(CollectionRules.parseBucketKey("INVALID_STRING"))
    }
}
