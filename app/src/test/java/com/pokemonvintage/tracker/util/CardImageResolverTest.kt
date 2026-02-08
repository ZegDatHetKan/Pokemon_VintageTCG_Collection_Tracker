package com.pokemonvintage.tracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Validates CardImageResolver path resolution for jp_southern_islands
 * and ensures card ID → image path mapping is correct.
 */
class CardImageResolverTest {

    // All card IDs from jp_southern_island.json
    private val jpSouthernIslandsCardIds = listOf(
        "jp_si_vileplume", "jp_si_lickitung", "jp_si_primeape",
        "jp_si_exeggutor", "jp_si_slowking", "jp_si_wartortle",
        "jp_si_tentacruel", "jp_si_marill", "jp_si_lapras",
        "jp_si_mew", "jp_si_pidgeot", "jp_si_onix",
        "jp_si_togepi", "jp_si_ivysaur", "jp_si_raticate",
        "jp_si_ledyba", "jp_si_jigglypuff", "jp_si_butterfree"
    )

    @Test
    fun `jp_southern_islands - all card IDs are unique`() {
        assertEquals(
            "All jp_southern_islands card IDs should be unique",
            jpSouthernIslandsCardIds.size,
            jpSouthernIslandsCardIds.toSet().size
        )
    }

    @Test
    fun `jp_southern_islands - expected card count is 18`() {
        assertEquals("JP Southern Islands should have 18 cards",
            18, jpSouthernIslandsCardIds.size)
    }

    @Test
    fun `jp_southern_islands - image paths resolve correctly`() {
        val expectedBase = "file:///android_asset/seed/cards_picture/japanese_cards/JP_southern_island"

        jpSouthernIslandsCardIds.forEach { cardId ->
            val path = CardImageResolver.getAssetPath(
                cardId = cardId,
                setId = "jp_southern_islands",
                sortKey = 1 // sortKey not used for this set
            )
            val name = cardId.removePrefix("jp_si_")
            assertEquals(
                "Image path for $cardId should resolve correctly",
                "$expectedBase/$name.jpg",
                path
            )
        }
    }

    @Test
    fun `jp_southern_islands - all card IDs have jp_si_ prefix`() {
        jpSouthernIslandsCardIds.forEach { cardId ->
            assertTrue(
                "Card ID '$cardId' should start with 'jp_si_'",
                cardId.startsWith("jp_si_")
            )
        }
    }
}
