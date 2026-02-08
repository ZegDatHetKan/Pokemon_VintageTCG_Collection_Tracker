package com.pokemonvintage.tracker.util

/**
 * Resolves card IDs to local asset paths.
 * Images are stored in: assets/seed/cards_picture/{western_cards|japanese_cards}/{folder}/{file}.webp
 */
object CardImageResolver {

    private const val ASSET_BASE = "file:///android_asset/seed/cards_picture"
    private const val PROMOS_BASE = "$ASSET_BASE/western_cards/Promos"

    // Promo set IDs
    private const val WOTC_BLACK_STAR = "wotc_black_star_promos"
    private const val WOTC_PRERELEASE = "wotc_prerelease_promos"
    private const val WOTC_W_STAMP = "wotc_w_stamp_promos"
    private const val WOTC_MISC = "wotc_misc_unnumbered_promos"
    private const val SOUTHERN_ISLANDS = "southern_islands"
    private const val JP_SOUTHERN_ISLANDS = "jp_southern_islands"
    private const val PIKACHU_WORLD = "pikachu_world_collection"
    private const val JP_UNNUMBERED_PROMOS = "jp_unnumbered_promos"

    // JP Unnumbered Promo image filenames (cardId -> subfolder/filename)
    private val jpUnnumberedPromoImages = mapOf(
        "jp-unp-001" to "1996/pika1.jpeg",
        "jp-unp-002" to "1996/jiglypuff_1.jpg",
        "jp-unp-003" to "1996/pika2.jpeg",
        "jp-unp-004" to "1996/jgilypuff_2.webp"
    )

    // Mapping from Japanese cardId prefix to folder name
    private val japaneseCardPrefixToFolder = mapOf(
        "jp-exp" to "jp_exp",
        "jp-b02" to "jp_jungle",
        "jp-b03" to "jp_fossil",
        "jp-b04" to "jp_rocketgang",
        "jp-b05" to "jp_gym1",
        "jp-b06" to "jp_gym2",
        "jp-neo1" to "jp_neo1",
        "jp-neo2" to "jp_neo2",
        "jp-neo3" to "jp_neo3",
        "jp-neo4" to "jp_neo4",
        "jp-ven1" to "jp_ven1",
        "jp-ven2" to "jp_ven2",
        "jp-ven3" to "jp_ven3"
    )

    // Southern Islands card names for image mapping (indexed by sortKey - 1)
    private val southernIslandsNames = listOf(
        "Mew", "Pidgeot", "Onix", "Togepi", "Ivysaur", "Raticate",
        "Ledyba", "Jigglypuff", "Butterfree", "Tentacruel", "Marill",
        "Lapras", "Exeggutor", "Slowking", "Wartortle", "Lickitung",
        "Vileplume", "Primeape"
    )

    // Prerelease card image names (indexed by sortKey - 1)
    private val prereleaseImageNames = listOf(
        "base_set",     // prer-001 Raichu
        "jungle",       // prer-002 Clefable
        "fossil",       // prer-003 Aerodactyl
        "rocket",       // prer-004 Dark Gyarados
        "gym_heroes"    // prer-005 Misty's Seadra
    )

    // Miscellaneous Western promo image filenames (indexed by sortKey - 1)
    private val miscPromoImageNames = listOf(
        "pikachu_red_cheeks_e3_variant__059b7f550a",   // misc-001
        "pikachu_poketour__c7a94bbf66",                // misc-002
        "pikachu_e3_yellow_cheeks__a27a7b8f7d",        // misc-003
        "meowth_golden_border__44a64223ca",             // misc-004
        "pikachu_jumbo__60a6e72e7b",                   // misc-005
        "ancient_mew__52438c8830",                     // misc-006
        "legendary_birds_jumbo_moltres_articuno_zapdos__efdf7c4f23", // misc-007
        "rainbow_energy__98bd2e6fd0",                  // misc-008
        "fighting_energy__c068a05605",                 // misc-009
        "fire_energy",                                   // misc-010 Fire Energy
        "grass_energy__d1aba81119",                    // misc-011
        "hoppip_japanese_back__7f617707aa",            // misc-012
        "pichu_japanese_back__0885b4b48f",             // misc-013
        "lightning_energy__dea0b76f25",                // misc-014
        "psychic_energy__187a06dc31",                  // misc-015
        "water_energy__4ce79fabce",                    // misc-016
        "recycle_energy__869f74d698",                  // misc-017
        "rapidash_pokemon_center_ny__7662fe0c9e",     // misc-018
        "ho_oh_pokemon_center_ny__822879b493"          // misc-019
    )

    /**
     * Returns the local asset path for a card image.
     *
     * @param cardId The unique card identifier (e.g., "base1-1", "jp-exp-1")
     * @param setId The set identifier (e.g., "base1", "jp-base")
     * @param sortKey The card's sort key/number within the set
     * @return The asset URI path for loading with Coil
     */
    fun getAssetPath(cardId: String, setId: String, sortKey: Int): String {
        return when (setId) {
            WOTC_BLACK_STAR -> getBlackStarAssetPath(sortKey)
            WOTC_PRERELEASE -> getPrereleaseAssetPath(sortKey)
            WOTC_W_STAMP -> getWStampAssetPath(sortKey)
            WOTC_MISC -> getMiscPromoAssetPath(sortKey)
            SOUTHERN_ISLANDS -> getSouthernIslandsAssetPath(sortKey)
            JP_SOUTHERN_ISLANDS -> getJpSouthernIslandsAssetPath(cardId)
            PIKACHU_WORLD -> getPikachuWorldAssetPath(sortKey)
            JP_UNNUMBERED_PROMOS -> getJpUnnumberedPromoAssetPath(cardId)
            else -> if (setId.startsWith("jp-")) {
                getJapaneseAssetPath(cardId)
            } else {
                getWesternAssetPath(setId, sortKey)
            }
        }
    }

    /**
     * Western cards: western_cards/{setId}/{setId}-{sortKey}.webp
     */
    private fun getWesternAssetPath(setId: String, sortKey: Int): String {
        return "$ASSET_BASE/western_cards/$setId/$setId-$sortKey.webp"
    }

    /**
     * Japanese cards: japanese_cards/{folder}/{cardId}.webp
     * The folder is derived from the cardId prefix.
     */
    private fun getJapaneseAssetPath(cardId: String): String {
        // Extract prefix (everything before the last dash and number)
        // e.g., "jp-b02-1" -> "jp-b02", "jp-exp-10" -> "jp-exp"
        val prefix = extractJapanesePrefix(cardId)
        val folder = japaneseCardPrefixToFolder[prefix] ?: prefix.replace("-", "_")
        return "$ASSET_BASE/japanese_cards/$folder/$cardId.webp"
    }

    /**
     * Extracts the prefix from a Japanese cardId.
     * "jp-b02-1" -> "jp-b02"
     * "jp-exp-10" -> "jp-exp"
     * "jp-neo1-5" -> "jp-neo1"
     */
    private fun extractJapanesePrefix(cardId: String): String {
        val lastDashIndex = cardId.lastIndexOf('-')
        return if (lastDashIndex > 0) {
            cardId.substring(0, lastDashIndex)
        } else {
            cardId
        }
    }

    /**
     * WotC Black Star Promos: wotcpromo_webp/{sortKey padded to 2 digits}.webp
     * e.g., sortKey=1 -> "01.webp", sortKey=10 -> "10.webp"
     */
    private fun getBlackStarAssetPath(sortKey: Int): String {
        val paddedNumber = sortKey.toString().padStart(2, '0')
        return "$PROMOS_BASE/wotcpromo_webp/$paddedNumber.webp"
    }

    /**
     * Prerelease Promos: prerelease_webp/{name}.webp
     * Uses prereleaseImageNames list for mapping.
     */
    private fun getPrereleaseAssetPath(sortKey: Int): String {
        val index = sortKey - 1
        val imageName = prereleaseImageNames.getOrElse(index) { "unknown" }
        return "$PROMOS_BASE/prerelease_webp/$imageName.webp"
    }

    /**
     * W-Stamp Promos: w_stamped_webp/{sortKey padded to 4 digits}.webp
     * e.g., sortKey=1 -> "0001.webp"
     */
    private fun getWStampAssetPath(sortKey: Int): String {
        val paddedNumber = sortKey.toString().padStart(4, '0')
        return "$PROMOS_BASE/w_stamped_webp/$paddedNumber.webp"
    }

    /**
     * Southern Islands: southern_islands_webp/SI_{sortKey padded to 2}_{name}.webp
     * e.g., sortKey=1 -> "SI_01_Mew.webp"
     */
    private fun getSouthernIslandsAssetPath(sortKey: Int): String {
        val index = sortKey - 1
        val paddedNumber = sortKey.toString().padStart(2, '0')
        val name = southernIslandsNames.getOrElse(index) { "Unknown" }
        return "$PROMOS_BASE/southern_islands_webp/SI_${paddedNumber}_$name.webp"
    }

    /**
     * JP Southern Islands: japanese_cards/JP_southern_island/{name}.jpg
     * Card ID format: jp_si_{name} (e.g., jp_si_vileplume -> vileplume.jpg)
     */
    private fun getJpSouthernIslandsAssetPath(cardId: String): String {
        val name = cardId.removePrefix("jp_si_")
        return "$ASSET_BASE/japanese_cards/JP_southern_island/$name.jpg"
    }

    /**
     * Pikachu World Collection: pikachu_world_collection_2000/{sortKey padded to 3}.webp
     * e.g., sortKey=1 -> "001.webp"
     */
    private fun getPikachuWorldAssetPath(sortKey: Int): String {
        val paddedNumber = sortKey.toString().padStart(3, '0')
        return "$PROMOS_BASE/pikachu_world_collection_2000/$paddedNumber.webp"
    }

    /**
     * JP Unnumbered Promos: japanese_cards/unnumbered promos/{year}/{filename}
     * Uses jpUnnumberedPromoImages map for cardId -> path mapping.
     */
    private fun getJpUnnumberedPromoAssetPath(cardId: String): String {
        val relativePath = jpUnnumberedPromoImages[cardId] ?: return ""
        return "$ASSET_BASE/japanese_cards/unnumbered promos/$relativePath"
    }

    /**
     * Miscellaneous Western Promos: Miscellaneous_wester_promos/{name}.jpg
     * Uses miscPromoImageNames list for mapping.
     */
    private fun getMiscPromoAssetPath(sortKey: Int): String {
        val index = sortKey - 1
        val imageName = miscPromoImageNames.getOrElse(index) { "" }
        if (imageName.isEmpty()) return ""
        val extension = if (imageName == "fire_energy") "png" else "jpg"
        return "$PROMOS_BASE/Miscellaneous_wester_promos/$imageName.$extension"
    }
}
