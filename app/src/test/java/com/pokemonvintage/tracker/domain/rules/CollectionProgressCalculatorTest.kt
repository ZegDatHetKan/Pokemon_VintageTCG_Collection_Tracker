package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.data.local.dao.CardRarityInfo
import com.pokemonvintage.tracker.data.local.dao.OwnedCardDetail
import com.pokemonvintage.tracker.domain.model.CardRarityCategory
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCollection
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CollectionProgressCalculatorTest {

    private lateinit var calculator: CollectionProgressCalculator

    @Before
    fun setUp() {
        calculator = CollectionProgressCalculator()
    }

    // ─── Test 1: empty collections list returns (0, 0) ───

    @Test
    fun `empty collections list returns zero`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(CardRarityInfo("card1", "Common")),
            ownedDetails = listOf(ownedDetail("card1")),
            collections = emptyList()
        )
        assertEquals(0 to 0, result)
    }

    // ─── Test 2: empty owned details with collections returns (targetCount, 0) ───

    @Test
    fun `empty owned details returns target count with zero owned`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Rare"),
                CardRarityInfo("card3", "Holo")
            ),
            ownedDetails = emptyList(),
            collections = listOf(allCardsCollection("set1"))
        )
        assertEquals(3 to 0, result)
    }

    // ─── Test 3: single collection 'All' with 2 of 3 cards owned returns (3, 2) ───

    @Test
    fun `single all collection with 2 of 3 cards owned`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Rare"),
                CardRarityInfo("card3", "Holo")
            ),
            ownedDetails = listOf(
                ownedDetail("card1"),
                ownedDetail("card3")
            ),
            collections = listOf(allCardsCollection("set1"))
        )
        assertEquals(3 to 2, result)
    }

    // ─── Test 4: duplicate owned cards for same cardId count as one ───

    @Test
    fun `duplicate owned cards for same cardId count as one`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Rare")
            ),
            ownedDetails = listOf(
                ownedDetail("card1", language = "ENGLISH"),
                ownedDetail("card1", language = "JAPANESE"),
                ownedDetail("card1", language = "ITALIAN")
            ),
            collections = listOf(allCardsCollection("set1"))
        )
        assertEquals(2 to 1, result)
    }

    // ─── Test 5: language filter restricts which owned cards count ───

    @Test
    fun `language filter restricts which owned cards count`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Common")
            ),
            ownedDetails = listOf(
                ownedDetail("card1", language = "JAPANESE"),
                ownedDetail("card2", language = "ENGLISH")
            ),
            collections = listOf(
                SetCollection(
                    setId = "set1",
                    name = "Japanese Only",
                    languages = setOf(Language.JAPANESE)
                )
            )
        )
        // Both cards in denominator (subset is ALL), but only card1 matches language
        assertEquals(2 to 1, result)
    }

    // ─── Test 6: edition filter FIRST_EDITION only counts 1st edition cards ───

    @Test
    fun `edition filter FIRST_EDITION only counts first edition cards`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Common")
            ),
            ownedDetails = listOf(
                ownedDetail("card1", edition = "FIRST_EDITION"),
                ownedDetail("card2", edition = "UNLIMITED")
            ),
            collections = listOf(
                SetCollection(
                    setId = "set1",
                    name = "1ED Collection",
                    edition = ProgressEditionFilter.FIRST_EDITION
                )
            )
        )
        assertEquals(2 to 1, result)
    }

    // ─── Test 7: condition filter excludes cards below minimum ───

    @Test
    fun `condition filter excludes cards below minimum`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Common"),
                CardRarityInfo("card3", "Common")
            ),
            ownedDetails = listOf(
                ownedDetail("card1", condition = "NEAR_MINT"),
                ownedDetail("card2", condition = "DAMAGED"),
                ownedDetail("card3", condition = "LIGHT_PLAYED")
            ),
            collections = listOf(
                SetCollection(
                    setId = "set1",
                    name = "NM+ Only",
                    minCondition = Condition.NEAR_MINT
                )
            )
        )
        // NEAR_MINT threshold: acceptable = [MINT, NEAR_MINT]
        // card1 (NEAR_MINT) matches, card2 (DAMAGED) doesn't, card3 (LIGHT_PLAYED) doesn't
        assertEquals(3 to 1, result)
    }

    // ─── Test 8: rarity subset filters denominator (HOLO only) ───

    @Test
    fun `rarity subset filters denominator to HOLO only`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Holo Rare"),
                CardRarityInfo("card3", "Uncommon"),
                CardRarityInfo("card4", "Holo")
            ),
            ownedDetails = listOf(
                ownedDetail("card1"),
                ownedDetail("card2"),
                ownedDetail("card4")
            ),
            collections = listOf(
                SetCollection(
                    setId = "set1",
                    name = "Holos Only",
                    cardSubset = setOf(CardRarityCategory.HOLO)
                )
            )
        )
        // Only card2 ("Holo Rare") and card4 ("Holo") match HOLO rarity
        // Denominator = 2, owned matching = card2 + card4 = 2
        assertEquals(2 to 2, result)
    }

    // ─── Test 9: multiple collections sum target and owned counts independently ───

    @Test
    fun `multiple collections sum target and owned counts independently`() {
        val rarities = listOf(
            CardRarityInfo("card1", "Common"),
            CardRarityInfo("card2", "Holo")
        )
        val owned = listOf(
            ownedDetail("card1"),
            ownedDetail("card2")
        )
        val result = calculator.computeAggregatedProgress(
            cardRarities = rarities,
            ownedDetails = owned,
            collections = listOf(
                SetCollection(
                    setId = "set1",
                    name = "Commons",
                    cardSubset = setOf(CardRarityCategory.COMMON)
                ),
                SetCollection(
                    setId = "set1",
                    name = "Holos",
                    cardSubset = setOf(CardRarityCategory.HOLO)
                )
            )
        )
        // Collection 1 (Commons): denom=1 (card1), num=1 (card1 owned)
        // Collection 2 (Holos): denom=1 (card2), num=1 (card2 owned)
        // Total: 2, 2
        assertEquals(2 to 2, result)
    }

    // ─── Test 10: overlapping collections count same card in each independently ───

    @Test
    fun `overlapping collections count same card in each independently`() {
        val rarities = listOf(
            CardRarityInfo("card1", "Common"),
            CardRarityInfo("card2", "Common")
        )
        val owned = listOf(
            ownedDetail("card1"),
            ownedDetail("card2")
        )
        val result = calculator.computeAggregatedProgress(
            cardRarities = rarities,
            ownedDetails = owned,
            collections = listOf(
                allCardsCollection("set1", name = "Collection A"),
                allCardsCollection("set1", name = "Collection B")
            )
        )
        // Each collection sees all 2 cards, both owned
        // Total: 4 denominator (2+2), 4 numerator (2+2)
        assertEquals(4 to 4, result)
    }

    // ─── Test 11: multiple collections with different language filters ───

    @Test
    fun `multiple collections with different language filters`() {
        val rarities = listOf(
            CardRarityInfo("card1", "Common"),
            CardRarityInfo("card2", "Common")
        )
        val owned = listOf(
            ownedDetail("card1", language = "JAPANESE"),
            ownedDetail("card2", language = "ENGLISH")
        )
        val result = calculator.computeAggregatedProgress(
            cardRarities = rarities,
            ownedDetails = owned,
            collections = listOf(
                SetCollection(
                    setId = "set1",
                    name = "Japanese",
                    languages = setOf(Language.JAPANESE)
                ),
                SetCollection(
                    setId = "set1",
                    name = "English",
                    languages = setOf(Language.ENGLISH)
                )
            )
        )
        // Japanese collection: denom=2, num=1 (card1 only)
        // English collection: denom=2, num=1 (card2 only)
        // Total: 4, 2
        assertEquals(4 to 2, result)
    }

    // ─── Test 12: isLanguageAny=true ignores language filter ───

    @Test
    fun `isLanguageAny true ignores language filter`() {
        val result = calculator.computeAggregatedProgress(
            cardRarities = listOf(
                CardRarityInfo("card1", "Common"),
                CardRarityInfo("card2", "Common")
            ),
            ownedDetails = listOf(
                ownedDetail("card1", language = "JAPANESE"),
                ownedDetail("card2", language = "KOREAN")
            ),
            collections = listOf(
                // languages = emptySet() means isLanguageAny = true
                SetCollection(
                    setId = "set1",
                    name = "Any Language",
                    languages = emptySet()
                )
            )
        )
        // Both cards should count regardless of language
        assertEquals(2 to 2, result)
    }

    // ─── Helpers ───

    private fun ownedDetail(
        cardId: String,
        language: String = "ENGLISH",
        edition: String = "UNLIMITED",
        condition: String = "NEAR_MINT",
        rarity: String? = "Common"
    ) = OwnedCardDetail(
        cardId = cardId,
        rarity = rarity,
        language = language,
        edition = edition,
        condition = condition
    )

    private fun allCardsCollection(
        setId: String,
        name: String = "Full Set"
    ) = SetCollection(
        setId = setId,
        name = name
        // defaults: languages=emptySet (ANY), edition=ANY, minCondition=null (ANY), cardSubset=emptySet (ALL)
    )
}
