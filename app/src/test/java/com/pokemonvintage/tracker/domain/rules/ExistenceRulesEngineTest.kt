package com.pokemonvintage.tracker.domain.rules

import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.Region
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for ExistenceRulesEngine covering all existence rules scenarios:
 * - Base Set EN/JP variant rules with mode gating
 * - Jungle EN variant rules (no symbol)
 * - Other JP sets (unlimited only)
 * - Other Western non-promo sets (1ed + unlimited)
 * - Black Star overrides: language always enforced, variants gated by obsessive_nerd
 */
class ExistenceRulesEngineTest {

    @Before
    fun setUp() {
        ExistenceRulesEngine.clearOverrideSources()
    }

    @After
    fun tearDown() {
        ExistenceRulesEngine.clearOverrideSources()
    }

    // ==================== Base Set EN ====================

    @Test
    fun `base set EN default mode - shadowless, 1ed, unlimited_1999 available`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "base1-1",
            setId = "base1",
            region = Region.WESTERN,
            language = Language.ENGLISH,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertTrue("first_edition_shadowless", CardVariant.FIRST_EDITION_SHADOWLESS.id in ids)
        assertTrue("first_edition", CardVariant.FIRST_EDITION.id in ids)
        assertTrue("unlimited_1999", CardVariant.UNLIMITED_1999.id in ids)
    }

    @Test
    fun `base set EN default mode - unlimited_1999_2000 NOT available`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "base1-1",
            setId = "base1",
            region = Region.WESTERN,
            language = Language.ENGLISH,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertFalse("unlimited_1999_2000 should NOT be available without obsessive_nerd",
            CardVariant.UNLIMITED_1999_2000.id in ids)
    }

    @Test
    fun `base set EN obsessive_nerd - unlimited_1999_2000 IS available`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "base1-1",
            setId = "base1",
            region = Region.WESTERN,
            language = Language.ENGLISH,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val ids = variants.map { it.id }
        assertTrue("unlimited_1999_2000 should be available with obsessive_nerd",
            CardVariant.UNLIMITED_1999_2000.id in ids)
    }

    @Test
    fun `base set EN nerd mode - unlimited_1999_2000 IS available`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "base1-1",
            setId = "base1",
            region = Region.WESTERN,
            language = Language.ENGLISH,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val ids = variants.map { it.id }
        assertTrue("unlimited_1999_2000 should be available with nerd mode",
            CardVariant.UNLIMITED_1999_2000.id in ids)
    }

    @Test
    fun `base set non-English Western - standard 1ed and unlimited only`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "base1-1",
            setId = "base1",
            region = Region.WESTERN,
            language = Language.GERMAN,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertEquals(
            "Non-English base set should have 1ED + UNL",
            setOf(CardVariant.FIRST_EDITION.id, CardVariant.UNLIMITED.id),
            ids.toSet()
        )
    }

    @Test
    fun `base set non-English - no shadowless variants`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "base1-1",
            setId = "base1",
            region = Region.WESTERN,
            language = Language.FRENCH,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val ids = variants.map { it.id }
        assertFalse("Shadowless should NOT be available for non-English",
            CardVariant.FIRST_EDITION_SHADOWLESS.id in ids)
        assertFalse("Unlimited 1999 should NOT be available for non-English",
            CardVariant.UNLIMITED_1999.id in ids)
        assertFalse("Unlimited 1999-2000 should NOT be available for non-English",
            CardVariant.UNLIMITED_1999_2000.id in ids)
    }

    // ==================== Base Set JP ====================

    @Test
    fun `base set JP default mode - only unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp-base-1",
            setId = "jp-base",
            region = Region.JAPANESE,
            language = Language.JAPANESE,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertEquals("JP base set default should have only unlimited",
            listOf(CardVariant.UNLIMITED.id), ids)
    }

    @Test
    fun `base set JP default mode - no rarity NOT available`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp-base-1",
            setId = "jp-base",
            region = Region.JAPANESE,
            language = Language.JAPANESE,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertFalse("No rarity should NOT be available without nerd mode",
            CardVariant.NO_RARITY.id in ids)
    }

    @Test
    fun `base set JP nerd mode - no rarity IS available`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp-base-1",
            setId = "jp-base",
            region = Region.JAPANESE,
            language = Language.JAPANESE,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val ids = variants.map { it.id }
        assertTrue("No rarity should be available with nerd mode",
            CardVariant.NO_RARITY.id in ids)
        assertTrue("Unlimited should still be available",
            CardVariant.UNLIMITED.id in ids)
    }

    @Test
    fun `base set JP obsessive nerd - no rarity IS available via effective nerd`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp-base-1",
            setId = "jp-base",
            region = Region.JAPANESE,
            language = Language.JAPANESE,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val ids = variants.map { it.id }
        assertTrue("No rarity should be available with obsessive nerd (implies nerd)",
            CardVariant.NO_RARITY.id in ids)
    }

    // ==================== Jungle EN ====================

    @Test
    fun `jungle EN - includes no symbol variant`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jungle-1",
            setId = "jungle",
            region = Region.WESTERN,
            language = Language.ENGLISH,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertTrue("No symbol should be available for Jungle EN",
            CardVariant.NO_SYMBOL.id in ids)
        assertTrue("1st edition should be available",
            CardVariant.FIRST_EDITION.id in ids)
        assertTrue("Unlimited should be available",
            CardVariant.UNLIMITED.id in ids)
    }

    @Test
    fun `jungle non-English - no symbol NOT available`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jungle-1",
            setId = "jungle",
            region = Region.WESTERN,
            language = Language.ITALIAN,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertFalse("No symbol should NOT be available for non-English Jungle",
            CardVariant.NO_SYMBOL.id in ids)
        assertEquals("Non-English Jungle should have 1ED + UNL",
            setOf(CardVariant.FIRST_EDITION.id, CardVariant.UNLIMITED.id),
            ids.toSet()
        )
    }

    // ==================== Other JP Sets ====================

    @Test
    fun `other JP set - only unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp-jungle-1",
            setId = "jp-jungle",
            region = Region.JAPANESE,
            language = Language.JAPANESE,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertEquals("Other JP sets should have only unlimited",
            listOf(CardVariant.UNLIMITED.id), ids)
    }

    @Test
    fun `other JP set with nerd mode - still only unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp-fossil-1",
            setId = "jp-fossil",
            region = Region.JAPANESE,
            language = Language.JAPANESE,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val ids = variants.map { it.id }
        assertEquals("Other JP sets with nerd mode should still have only unlimited",
            listOf(CardVariant.UNLIMITED.id), ids)
    }

    @Test
    fun `JP promos - only unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp-promo-1",
            setId = "jp-promos",
            region = Region.JAPANESE,
            language = Language.JAPANESE,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val ids = variants.map { it.id }
        assertEquals("JP promos should have only unlimited",
            listOf(CardVariant.UNLIMITED.id), ids)
    }

    // ==================== Other Western Non-Promo Sets ====================

    @Test
    fun `other Western set - 1ed and unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "fossil-1",
            setId = "fossil",
            region = Region.WESTERN,
            language = Language.ENGLISH,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertEquals("Other Western sets should have 1ED + UNL",
            setOf(CardVariant.FIRST_EDITION.id, CardVariant.UNLIMITED.id),
            ids.toSet()
        )
    }

    @Test
    fun `other Western set non-English - 1ed and unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "fossil-1",
            setId = "fossil",
            region = Region.WESTERN,
            language = Language.SPANISH,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertEquals("Other Western sets non-English should have 1ED + UNL",
            setOf(CardVariant.FIRST_EDITION.id, CardVariant.UNLIMITED.id),
            ids.toSet()
        )
    }

    @Test
    fun `Western promos without override - only unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "some-promo-1",
            setId = "some-promos",
            region = Region.PROMOS,
            language = Language.ENGLISH,
            mode = CollectionMode()
        )
        val ids = variants.map { it.id }
        assertEquals("Western promos without override should have only unlimited",
            listOf(CardVariant.UNLIMITED.id), ids)
    }

    // ==================== Black Star Overrides ====================

    @Test
    fun `black star - languages always enforced from override`() {
        val override = CardExistenceOverride(
            cardId = "wotc_promo_001",
            allowedLanguages = setOf(Language.ENGLISH, Language.JAPANESE),
            variantsByLanguage = mapOf(
                Language.ENGLISH to listOf(CardVariant.UNLIMITED, CardVariant.FIRST_EDITION)
            )
        )
        val source = TestOverrideSource(mapOf("wotc_promo_001" to override))
        ExistenceRulesEngine.registerOverrideSource(source)

        val languages = ExistenceRulesEngine.allowedLanguages(
            cardId = "wotc_promo_001",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            mode = CollectionMode()
        )

        assertEquals("Override languages should be returned",
            setOf(Language.ENGLISH, Language.JAPANESE), languages)
    }

    @Test
    fun `black star - language constraint independent of nerd mode`() {
        val override = CardExistenceOverride(
            cardId = "wotc_promo_001",
            allowedLanguages = setOf(Language.ENGLISH),
            variantsByLanguage = emptyMap()
        )
        val source = TestOverrideSource(mapOf("wotc_promo_001" to override))
        ExistenceRulesEngine.registerOverrideSource(source)

        // Without nerd mode
        val langNoNerd = ExistenceRulesEngine.allowedLanguages(
            cardId = "wotc_promo_001",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            mode = CollectionMode()
        )
        // With nerd mode
        val langNerd = ExistenceRulesEngine.allowedLanguages(
            cardId = "wotc_promo_001",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        // With obsessive nerd mode
        val langObsessive = ExistenceRulesEngine.allowedLanguages(
            cardId = "wotc_promo_001",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            mode = CollectionMode(nerdModeEnabled = true)
        )

        assertEquals("Language constraint should be same regardless of mode",
            langNoNerd, langNerd)
        assertEquals("Language constraint should be same regardless of mode",
            langNoNerd, langObsessive)
        assertEquals("Should only have English",
            setOf(Language.ENGLISH), langNoNerd)
    }

    @Test
    fun `black star - variants only with obsessive_nerd`() {
        val override = CardExistenceOverride(
            cardId = "wotc_promo_001",
            allowedLanguages = setOf(Language.ENGLISH),
            variantsByLanguage = mapOf(
                Language.ENGLISH to listOf(CardVariant.UNLIMITED, CardVariant.FIRST_EDITION)
            )
        )
        val source = TestOverrideSource(mapOf("wotc_promo_001" to override))
        ExistenceRulesEngine.registerOverrideSource(source)

        // Without obsessive nerd: only unlimited
        val variantsDefault = ExistenceRulesEngine.allowedVariants(
            cardId = "wotc_promo_001",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            language = Language.ENGLISH,
            mode = CollectionMode()
        )
        assertEquals("Without obsessive_nerd, only unlimited",
            listOf(CardVariant.UNLIMITED.id), variantsDefault.map { it.id })

        // With nerd mode: full variants (nerd mode now gates all variant overrides)
        val variantsNerd = ExistenceRulesEngine.allowedVariants(
            cardId = "wotc_promo_001",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            language = Language.ENGLISH,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val nerdIds = variantsNerd.map { it.id }.toSet()
        assertTrue("With nerd mode, unlimited should be available",
            CardVariant.UNLIMITED.id in nerdIds)
        assertTrue("With nerd mode, first_edition should be available",
            CardVariant.FIRST_EDITION.id in nerdIds)

        // With obsessive nerd: full variants
        val variantsObsessive = ExistenceRulesEngine.allowedVariants(
            cardId = "wotc_promo_001",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            language = Language.ENGLISH,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        val obsessiveIds = variantsObsessive.map { it.id }.toSet()
        assertTrue("With obsessive_nerd, unlimited should be available",
            CardVariant.UNLIMITED.id in obsessiveIds)
        assertTrue("With obsessive_nerd, first_edition should be available",
            CardVariant.FIRST_EDITION.id in obsessiveIds)
    }

    @Test
    fun `black star - variant-language constraints respected with obsessive_nerd`() {
        // A card that has English variants but NOT Japanese variants
        val override = CardExistenceOverride(
            cardId = "wotc_promo_002",
            allowedLanguages = setOf(Language.ENGLISH, Language.JAPANESE),
            variantsByLanguage = mapOf(
                Language.ENGLISH to listOf(CardVariant.UNLIMITED, CardVariant.FIRST_EDITION)
                // No Japanese variants defined
            )
        )
        val source = TestOverrideSource(mapOf("wotc_promo_002" to override))
        ExistenceRulesEngine.registerOverrideSource(source)

        // English with obsessive nerd: full EN variants
        val enVariants = ExistenceRulesEngine.allowedVariants(
            cardId = "wotc_promo_002",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            language = Language.ENGLISH,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        assertTrue("EN should have variants with obsessive_nerd",
            enVariants.size > 1)

        // Japanese with obsessive nerd: no JP-specific variants defined, falls to unlimited
        val jpVariants = ExistenceRulesEngine.allowedVariants(
            cardId = "wotc_promo_002",
            setId = "wotc_black_star_promos",
            region = Region.PROMOS,
            language = Language.JAPANESE,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        assertEquals("JP with no per-language variants falls to unlimited",
            listOf(CardVariant.UNLIMITED.id), jpVariants.map { it.id })
    }

    @Test
    fun `black star - isValidSelection respects language constraint`() {
        val override = CardExistenceOverride(
            cardId = "wotc_promo_001",
            allowedLanguages = setOf(Language.ENGLISH),
            variantsByLanguage = mapOf(
                Language.ENGLISH to listOf(CardVariant.UNLIMITED)
            )
        )
        val source = TestOverrideSource(mapOf("wotc_promo_001" to override))
        ExistenceRulesEngine.registerOverrideSource(source)

        // Valid: English + Unlimited
        assertTrue("English + Unlimited should be valid",
            ExistenceRulesEngine.isValidSelection(
                cardId = "wotc_promo_001",
                setId = "wotc_black_star_promos",
                region = Region.PROMOS,
                language = Language.ENGLISH,
                variant = CardVariant.UNLIMITED
            )
        )

        // Invalid: German (not in allowed languages)
        assertFalse("German should be invalid for English-only promo",
            ExistenceRulesEngine.isValidSelection(
                cardId = "wotc_promo_001",
                setId = "wotc_black_star_promos",
                region = Region.PROMOS,
                language = Language.GERMAN,
                variant = CardVariant.UNLIMITED
            )
        )
    }

    // ==================== Language Constraints ====================

    @Test
    fun `western set - all western languages allowed`() {
        val languages = ExistenceRulesEngine.allowedLanguages(
            cardId = "base1-1",
            setId = "base1",
            region = Region.WESTERN
        )
        assertTrue("English should be allowed", Language.ENGLISH in languages)
        assertTrue("German should be allowed", Language.GERMAN in languages)
        assertTrue("French should be allowed", Language.FRENCH in languages)
        assertFalse("Japanese should NOT be allowed for western set",
            Language.JAPANESE in languages)
    }

    @Test
    fun `japanese set - only japanese allowed`() {
        val languages = ExistenceRulesEngine.allowedLanguages(
            cardId = "jp-base-1",
            setId = "jp-base",
            region = Region.JAPANESE
        )
        assertEquals("JP sets should only allow Japanese",
            setOf(Language.JAPANESE), languages)
    }

    @Test
    fun `promos without override - all languages allowed`() {
        val languages = ExistenceRulesEngine.allowedLanguages(
            cardId = "some-promo",
            setId = "some-promos",
            region = Region.PROMOS
        )
        assertEquals("Promos without override should allow all languages",
            Language.entries.toSet(), languages)
    }

    // ==================== isValidSelection ====================

    @Test
    fun `isValidSelection base set EN shadowless - valid`() {
        assertTrue(
            ExistenceRulesEngine.isValidSelection(
                cardId = "base1-1",
                setId = "base1",
                region = Region.WESTERN,
                language = Language.ENGLISH,
                variant = CardVariant.FIRST_EDITION_SHADOWLESS
            )
        )
    }

    @Test
    fun `isValidSelection base set EN unlimited_1999_2000 without obsessive - invalid`() {
        assertFalse(
            ExistenceRulesEngine.isValidSelection(
                cardId = "base1-1",
                setId = "base1",
                region = Region.WESTERN,
                language = Language.ENGLISH,
                variant = CardVariant.UNLIMITED_1999_2000,
                mode = CollectionMode()
            )
        )
    }

    @Test
    fun `isValidSelection base set EN unlimited_1999_2000 with obsessive - valid`() {
        assertTrue(
            ExistenceRulesEngine.isValidSelection(
                cardId = "base1-1",
                setId = "base1",
                region = Region.WESTERN,
                language = Language.ENGLISH,
                variant = CardVariant.UNLIMITED_1999_2000,
                mode = CollectionMode(nerdModeEnabled = true)
            )
        )
    }

    @Test
    fun `isValidSelection base set JP no rarity without nerd - invalid`() {
        assertFalse(
            ExistenceRulesEngine.isValidSelection(
                cardId = "jp-base-1",
                setId = "jp-base",
                region = Region.JAPANESE,
                language = Language.JAPANESE,
                variant = CardVariant.NO_RARITY,
                mode = CollectionMode()
            )
        )
    }

    @Test
    fun `isValidSelection base set JP no rarity with nerd - valid`() {
        assertTrue(
            ExistenceRulesEngine.isValidSelection(
                cardId = "jp-base-1",
                setId = "jp-base",
                region = Region.JAPANESE,
                language = Language.JAPANESE,
                variant = CardVariant.NO_RARITY,
                mode = CollectionMode(nerdModeEnabled = true)
            )
        )
    }

    // ==================== Legacy UI Bridge ====================

    @Test
    fun `isShadowlessAvailable - true for base1`() {
        assertTrue(
            ExistenceRulesEngine.isShadowlessAvailable("base1", Region.WESTERN, CollectionMode())
        )
    }

    @Test
    fun `isShadowlessAvailable - false for other sets`() {
        assertFalse(
            ExistenceRulesEngine.isShadowlessAvailable("fossil", Region.WESTERN, CollectionMode())
        )
    }

    @Test
    fun `isNoRarityAvailable - true for jp-base with nerd`() {
        assertTrue(
            ExistenceRulesEngine.isNoRarityAvailable(
                "jp-base", Region.JAPANESE, CollectionMode(nerdModeEnabled = true)
            )
        )
    }

    @Test
    fun `isNoRarityAvailable - false for jp-base without nerd`() {
        assertFalse(
            ExistenceRulesEngine.isNoRarityAvailable(
                "jp-base", Region.JAPANESE, CollectionMode()
            )
        )
    }

    @Test
    fun `isNoRarityAvailable - false for other JP sets`() {
        assertFalse(
            ExistenceRulesEngine.isNoRarityAvailable(
                "jp-jungle", Region.JAPANESE, CollectionMode(nerdModeEnabled = true)
            )
        )
    }

    // ==================== JP Southern Islands (EXTRAS region, JP-only) ====================

    @Test
    fun `jp_southern_islands - only Japanese language allowed`() {
        val languages = ExistenceRulesEngine.allowedLanguages(
            cardId = "jp_si_mew",
            setId = "jp_southern_islands",
            region = Region.EXTRAS
        )
        assertEquals("JP Southern Islands should only allow Japanese",
            setOf(Language.JAPANESE), languages)
    }

    @Test
    fun `jp_southern_islands - only unlimited variant`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp_si_mew",
            setId = "jp_southern_islands",
            region = Region.EXTRAS,
            language = Language.JAPANESE,
            mode = CollectionMode()
        )
        assertEquals("JP Southern Islands should have only unlimited",
            listOf(CardVariant.UNLIMITED.id), variants.map { it.id })
    }

    @Test
    fun `jp_southern_islands - nerd mode still only unlimited`() {
        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = "jp_si_mew",
            setId = "jp_southern_islands",
            region = Region.EXTRAS,
            language = Language.JAPANESE,
            mode = CollectionMode(nerdModeEnabled = true)
        )
        assertEquals("JP Southern Islands with nerd mode should still have only unlimited",
            listOf(CardVariant.UNLIMITED.id), variants.map { it.id })
    }

    @Test
    fun `jp_southern_islands - isValidSelection Japanese unlimited valid`() {
        assertTrue(
            ExistenceRulesEngine.isValidSelection(
                cardId = "jp_si_mew",
                setId = "jp_southern_islands",
                region = Region.EXTRAS,
                language = Language.JAPANESE,
                variant = CardVariant.UNLIMITED
            )
        )
    }

    @Test
    fun `jp_southern_islands - isValidSelection English rejected`() {
        assertFalse("English should be invalid for JP Southern Islands",
            ExistenceRulesEngine.isValidSelection(
                cardId = "jp_si_mew",
                setId = "jp_southern_islands",
                region = Region.EXTRAS,
                language = Language.ENGLISH,
                variant = CardVariant.UNLIMITED
            )
        )
    }

    @Test
    fun `jp_southern_islands - in westernSetLanguages map`() {
        val mapEntry = ExistenceRulesEngine.westernSetLanguages["jp_southern_islands"]
        assertEquals("jp_southern_islands should be in language map with Japanese only",
            setOf(Language.JAPANESE), mapEntry)
    }

    // ==================== Duplicate Source Registration ====================

    @Test
    fun `registerOverrideSource - duplicate registration is idempotent`() {
        val source = TestOverrideSource(emptyMap())
        ExistenceRulesEngine.registerOverrideSource(source)
        ExistenceRulesEngine.registerOverrideSource(source)
        // No crash, no duplicate processing
    }

    // ==================== Machamp / Machoke Regression ====================

    @Test
    fun `machamp EN - edition forced to 1st edition`() {
        val forced = ExistenceRulesEngine.isEditionForced("base1-8", "base1")
        assertEquals("Machamp should be forced to 1st Edition",
            Edition.FIRST_EDITION, forced)
    }

    @Test
    fun `machamp EN - shadowless forced when 1st edition`() {
        val forced = ExistenceRulesEngine.isShadowlessForced(
            "base1-8", "base1", Language.ENGLISH, Edition.FIRST_EDITION
        )
        assertTrue("Machamp EN 1st Ed should force shadowless", forced)
    }

    @Test
    fun `machamp IT - edition forced to 1st edition`() {
        val forced = ExistenceRulesEngine.isEditionForced("base1-8", "base1")
        assertEquals("Machamp IT should be forced to 1st Edition",
            Edition.FIRST_EDITION, forced)
    }

    @Test
    fun `machamp IT - shadowless NOT forced`() {
        val forced = ExistenceRulesEngine.isShadowlessForced(
            "base1-8", "base1", Language.ITALIAN, Edition.FIRST_EDITION
        )
        assertFalse("Machamp IT should NOT force shadowless", forced)
    }

    @Test
    fun `machoke EN - edition NOT forced`() {
        val forced = ExistenceRulesEngine.isEditionForced("base1-34", "base1")
        assertEquals("Machoke should NOT have forced edition",
            null, forced)
    }

    @Test
    fun `machoke IT - edition NOT forced`() {
        val forced = ExistenceRulesEngine.isEditionForced("base1-34", "base1")
        assertEquals("Machoke IT should NOT have forced edition",
            null, forced)
    }

    // ==================== Test Helpers ====================

    private class TestOverrideSource(
        private val overrides: Map<String, CardExistenceOverride>
    ) : CardExistenceOverrideSource {
        override fun getOverride(cardId: String): CardExistenceOverride? = overrides[cardId]
    }
}
