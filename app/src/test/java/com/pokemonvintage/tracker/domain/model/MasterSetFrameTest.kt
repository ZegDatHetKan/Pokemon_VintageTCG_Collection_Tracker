package com.pokemonvintage.tracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterSetFrameTest {

    // ─── compute() ───

    @Test
    fun `compute returns null for empty ownership map`() {
        assertNull(MasterSetFrame.compute(emptyMap(), totalCards = 102))
    }

    @Test
    fun `compute returns null for zero totalCards`() {
        val ownership = mapOf(Pair(Language.ENGLISH, Edition.UNLIMITED) to 10)
        assertNull(MasterSetFrame.compute(ownership, totalCards = 0))
    }

    @Test
    fun `compute returns null when all counts are zero`() {
        val ownership = mapOf(
            Pair(Language.ENGLISH, Edition.UNLIMITED) to 0,
            Pair(Language.ITALIAN, Edition.FIRST_EDITION) to 0
        )
        assertNull(MasterSetFrame.compute(ownership, totalCards = 102))
    }

    @Test
    fun `compute selects dominant bucket by highest count`() {
        val ownership = mapOf(
            Pair(Language.ENGLISH, Edition.UNLIMITED) to 50,
            Pair(Language.ITALIAN, Edition.FIRST_EDITION) to 80,
            Pair(Language.GERMAN, Edition.UNLIMITED) to 30
        )
        val frame = MasterSetFrame.compute(ownership, totalCards = 102)!!
        assertEquals(Language.ITALIAN, frame.language)
        assertEquals(Edition.FIRST_EDITION, frame.edition)
        assertEquals(80, frame.ownedCount)
    }

    @Test
    fun `compute calculates percentage correctly`() {
        val ownership = mapOf(Pair(Language.ENGLISH, Edition.UNLIMITED) to 51)
        val frame = MasterSetFrame.compute(ownership, totalCards = 102)!!
        assertEquals(50f, frame.percentage, 0.01f)
    }

    @Test
    fun `compute caps percentage at 100`() {
        val ownership = mapOf(Pair(Language.ENGLISH, Edition.UNLIMITED) to 150)
        val frame = MasterSetFrame.compute(ownership, totalCards = 102)!!
        assertEquals(100f, frame.percentage, 0.01f)
    }

    // ─── computeFromBucketKeys() ───

    @Test
    fun `computeFromBucketKeys parses valid bucket key`() {
        val ownership = mapOf("ITALIAN_FIRST_EDITION" to 40)
        val frame = MasterSetFrame.computeFromBucketKeys(ownership, totalCards = 102)!!
        assertEquals(Language.ITALIAN, frame.language)
        assertEquals(Edition.FIRST_EDITION, frame.edition)
    }

    @Test
    fun `computeFromBucketKeys skips invalid language`() {
        val ownership = mapOf("INVALID_FIRST_EDITION" to 40)
        assertNull(MasterSetFrame.computeFromBucketKeys(ownership, totalCards = 102))
    }

    @Test
    fun `computeFromBucketKeys skips invalid edition`() {
        val ownership = mapOf("ENGLISH_INVALID" to 40)
        assertNull(MasterSetFrame.computeFromBucketKeys(ownership, totalCards = 102))
    }

    @Test
    fun `computeFromBucketKeys skips malformed key`() {
        val ownership = mapOf("NOUNDERSCOREKEY" to 40)
        assertNull(MasterSetFrame.computeFromBucketKeys(ownership, totalCards = 102))
    }

    // ─── Display properties ───

    @Test
    fun `badge shows language code for unlimited`() {
        val frame = MasterSetFrame(Language.ENGLISH, Edition.UNLIMITED, 50, 50f)
        assertEquals("EN", frame.badge)
    }

    @Test
    fun `badge shows language code plus 1ED for first edition`() {
        val frame = MasterSetFrame(Language.ITALIAN, Edition.FIRST_EDITION, 50, 50f)
        assertEquals("IT 1ED", frame.badge)
    }

    @Test
    fun `displayName shows displayName for unlimited`() {
        val frame = MasterSetFrame(Language.GERMAN, Edition.UNLIMITED, 50, 50f)
        assertEquals(Language.GERMAN.displayName, frame.displayName)
    }

    @Test
    fun `displayName shows displayName plus 1st Edition for first edition`() {
        val frame = MasterSetFrame(Language.ENGLISH, Edition.FIRST_EDITION, 50, 50f)
        assertEquals("${Language.ENGLISH.displayName} 1st Edition", frame.displayName)
    }

    @Test
    fun `isFirstEdition true for FIRST_EDITION`() {
        val frame = MasterSetFrame(Language.ENGLISH, Edition.FIRST_EDITION, 50, 50f)
        assertTrue(frame.isFirstEdition)
        assertFalse(frame.isUnlimited)
    }

    @Test
    fun `isUnlimited true for UNLIMITED`() {
        val frame = MasterSetFrame(Language.ENGLISH, Edition.UNLIMITED, 50, 50f)
        assertTrue(frame.isUnlimited)
        assertFalse(frame.isFirstEdition)
    }
}
