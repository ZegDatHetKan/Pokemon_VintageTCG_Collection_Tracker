package com.pokemonvintage.tracker.data.repository

import android.content.Context
import android.util.Log
import com.pokemonvintage.tracker.data.local.dao.CardDao
import com.pokemonvintage.tracker.data.local.dao.SetDao
import com.pokemonvintage.tracker.data.local.entity.CardEntity
import com.pokemonvintage.tracker.data.local.entity.SetEntity
import com.pokemonvintage.tracker.domain.model.Region
import com.pokemonvintage.tracker.domain.rules.BlackStarExistenceSource
import com.pokemonvintage.tracker.domain.rules.ExistenceRulesEngine
import com.pokemonvintage.tracker.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SeedingRepository"

@JsonClass(generateAdapter = true)
data class SeedSet(
    @Json(name = "setId") val setId: String,
    @Json(name = "name") val name: String,
    @Json(name = "logoUrl") val logoUrl: String?,
    @Json(name = "symbolUrl") val symbolUrl: String?,
    @Json(name = "totalCards") val totalCards: Int,
    @Json(name = "sortOrder") val sortOrder: Int,
    @Json(name = "cardsFile") val cardsFile: String?
)

@JsonClass(generateAdapter = true)
data class SeedCard(
    @Json(name = "cardId") val cardId: String,
    @Json(name = "number") val number: String,
    @Json(name = "name") val name: String,
    @Json(name = "imageUrl") val imageUrl: String?,
    @Json(name = "imageUrlHiRes") val imageUrlHiRes: String? = null,
    @Json(name = "rarity") val rarity: String? = null,
    @Json(name = "sortKey") val sortKey: Int? = null
)

// Promo subset JSON structure
@JsonClass(generateAdapter = true)
data class PromoSubsetJson(
    @Json(name = "setId") val setId: String,
    @Json(name = "setName") val setName: String,
    @Json(name = "setCode") val setCode: String? = null,
    @Json(name = "setType") val setType: String? = null,
    @Json(name = "cards") val cards: List<PromoCardJson>
)

@JsonClass(generateAdapter = true)
data class PromoCardJson(
    @Json(name = "cardId") val cardId: String,
    @Json(name = "number") val number: String? = null,
    @Json(name = "promoNo") val promoNo: Int? = null,
    @Json(name = "name") val name: String,
    @Json(name = "type") val type: String? = null,
    @Json(name = "promotion") val promotion: String? = null,
    @Json(name = "year") val year: Int? = null,
    @Json(name = "description") val description: String? = null
)

// JP Southern Islands JSON structure (different field names from standard sets)
@JsonClass(generateAdapter = true)
data class JpSpecialSetJson(
    @Json(name = "set_id") val setId: String,
    @Json(name = "set_name") val setName: String,
    @Json(name = "region") val region: String? = null,
    @Json(name = "year") val year: Int? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "cards") val cards: List<JpSpecialCardJson>
)

@JsonClass(generateAdapter = true)
data class JpSpecialCardJson(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "pokemon_id") val pokemonId: Int? = null,
    @Json(name = "type") val type: List<String>? = null,
    @Json(name = "rarity") val rarity: String? = null,
    @Json(name = "image") val image: String? = null,
    @Json(name = "lore") val lore: String? = null
)

@Singleton
class SeedingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val setDao: SetDao,
    private val cardDao: CardDao,
    private val moshi: Moshi,
    private val blackStarExistenceSource: BlackStarExistenceSource
) {
    companion object {
        /** Sort order offset for Western promo subsets (base + index) */
        private const val WESTERN_PROMOS_SORT_START = 12
        /** Sort order for the consolidated JP Unnumbered Promos set */
        private const val JP_PROMOS_SORT_ORDER = 200
        /** Sort order for JP Southern Islands */
        private const val JP_SOUTHERN_ISLANDS_SORT_ORDER = 201
    }

    suspend fun needsSeeding(): Boolean {
        val setCount = setDao.getSetCount()
        if (setCount == 0) return true

        // If seeding was interrupted, some sets may exist but
        // have no cards. Check for incomplete seeding.
        val cardCount = cardDao.getTotalCardCount()
        if (cardCount == 0 && setCount > 0) return true

        return false
    }

    suspend fun seedDatabase() {
        // Clean slate if re-seeding (partial state from previous failure)
        cardDao.deleteAllCards()
        setDao.deleteAllSets()

        // Seed Western sets from local JSON
        seedWesternSets()

        // Seed Japanese sets from local JSON
        seedJapaneseSets()

        // Seed Promo subsets from assets/promos
        seedPromoSubsets()

        // Seed Japanese Promo subsets
        seedJapanesePromos()

        // Seed JP Southern Islands (special set with unique JSON schema)
        seedJpSouthernIslands()

        // Register existence rule overrides
        registerExistenceOverrides()
    }

    /**
     * Checks if JP unnumbered promos need to be seeded as a single set.
     * After migration 22→23, per-year sets are deleted and must be re-seeded as one set.
     */
    suspend fun needsJpPromoReseed(): Boolean {
        val jpPromoCount = setDao.getSetCountByRegion(Region.JP_PROMOS.name)
        return jpPromoCount == 0
    }

    /**
     * Re-seeds only the Japanese promo set (single set structure).
     * Called after migration deletes old per-year sets.
     */
    suspend fun reseedJapanesePromos() {
        seedJapanesePromos()
        if (BuildConfig.DEBUG) Log.d(TAG, "JP promo reseed complete")
    }

    /**
     * Checks if JP Southern Islands needs to be seeded.
     * Returns true if the set doesn't exist in the database yet.
     */
    suspend fun needsJpSouthernIslandsReseed(): Boolean {
        return setDao.getSetById("jp_southern_islands") == null
    }

    /**
     * Seeds only the JP Southern Islands set.
     * Called for existing databases that were created before this set was added.
     */
    suspend fun reseedJpSouthernIslands() {
        seedJpSouthernIslands()
        if (BuildConfig.DEBUG) Log.d(TAG, "JP Southern Islands reseed complete")
    }

    /**
     * Registers per-card existence override sources with the rules engine.
     * Must be called on every app launch (not just first seed), since the
     * engine is a singleton that resets between process starts.
     */
    fun registerExistenceOverrides() {
        ExistenceRulesEngine.registerOverrideSource(blackStarExistenceSource)
    }

    private suspend fun seedWesternSets() {
        try {
            val setsJson = context.assets.open("seed/western_sets.json")
                .bufferedReader().use { it.readText() }

            val listType = Types.newParameterizedType(List::class.java, SeedSet::class.java)
            val adapter = moshi.adapter<List<SeedSet>>(listType)
            val sets = adapter.fromJson(setsJson)
                ?: throw IllegalStateException("Failed to parse western_sets.json: result was null")

            // Insert Western sets
            val setEntities = sets.map { seedSet ->
                SetEntity(
                    setId = seedSet.setId,
                    region = Region.WESTERN.name,
                    name = seedSet.name,
                    logoUrl = seedSet.logoUrl,
                    symbolUrl = seedSet.symbolUrl,
                    totalCards = seedSet.totalCards,
                    sortOrder = seedSet.sortOrder
                )
            }
            setDao.insertSets(setEntities)

            // Insert cards for each Western set
            val cardListType = Types.newParameterizedType(List::class.java, SeedCard::class.java)
            val cardAdapter = moshi.adapter<List<SeedCard>>(cardListType)

            sets.forEach { seedSet ->
                seedSet.cardsFile?.let { cardsFileName ->
                    try {
                        val cardsJson = context.assets.open("seed/western_cards/$cardsFileName")
                            .bufferedReader().use { it.readText() }
                        val cards = cardAdapter.fromJson(cardsJson)
                            ?: throw IllegalStateException("Failed to parse cards for set ${seedSet.setId} from $cardsFileName: result was null")

                        val cardEntities = cards.mapIndexed { index, seedCard ->
                            // Validate that sortKey matches number
                            val expectedSortKey = seedCard.number.filter { it.isDigit() }.toIntOrNull() ?: (index + 1)
                            val actualSortKey = seedCard.sortKey ?: (index + 1)
                            if (BuildConfig.DEBUG && expectedSortKey != actualSortKey) {
                                Log.w(TAG, "VALIDATION: ${seedSet.setId} card ${seedCard.cardId} has sortKey mismatch: expected=$expectedSortKey, actual=$actualSortKey")
                            }

                            // Validate that imageUrl matches expected pattern
                            val expectedImageUrl = "https://images.pokemontcg.io/${seedSet.setId}/${seedCard.number}.png"
                            if (BuildConfig.DEBUG && seedCard.imageUrl != null && seedCard.imageUrl != expectedImageUrl) {
                                Log.w(TAG, "VALIDATION: ${seedCard.cardId} imageUrl mismatch: expected=$expectedImageUrl, actual=${seedCard.imageUrl}")
                            }

                            CardEntity(
                                cardId = seedCard.cardId,
                                setId = seedSet.setId,
                                number = seedCard.number,
                                name = seedCard.name,
                                imageUrl = seedCard.imageUrl,
                                imageUrlHiRes = seedCard.imageUrlHiRes,
                                rarity = seedCard.rarity,
                                sortKey = seedCard.sortKey ?: (index + 1)
                            )
                        }
                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Seeding ${cardEntities.size} cards for set ${seedSet.setId}")
                        }
                        cardDao.insertCards(cardEntities)
                    } catch (e: Exception) {
                        if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed cards for ${seedSet.setId}: ${e.message}")
                    }
                }
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed Western sets", e)
            throw e
        }
    }

    private suspend fun seedJapaneseSets() {
        try {
            val setsJson = context.assets.open("seed/japanese_sets.json")
                .bufferedReader().use { it.readText() }

            val listType = Types.newParameterizedType(List::class.java, SeedSet::class.java)
            val adapter = moshi.adapter<List<SeedSet>>(listType)
            val sets = adapter.fromJson(setsJson)
                ?: throw IllegalStateException("Failed to parse japanese_sets.json: result was null")

            // Vending sets belong in JP Vending, not main Japanese expansions
            val jpVendingSetIds = setOf("jp-vending1", "jp-vending2", "jp-vending3")

            // Insert Japanese sets
            val setEntities = sets.map { seedSet ->
                SetEntity(
                    setId = seedSet.setId,
                    region = if (seedSet.setId in jpVendingSetIds) Region.JP_VENDING.name else Region.JAPANESE.name,
                    name = seedSet.name,
                    logoUrl = seedSet.logoUrl,
                    symbolUrl = seedSet.symbolUrl,
                    totalCards = seedSet.totalCards,
                    sortOrder = seedSet.sortOrder
                )
            }
            setDao.insertSets(setEntities)

            // Insert cards for each Japanese set
            val cardListType = Types.newParameterizedType(List::class.java, SeedCard::class.java)
            val cardAdapter = moshi.adapter<List<SeedCard>>(cardListType)

            sets.forEach { seedSet ->
                seedSet.cardsFile?.let { cardsFileName ->
                    try {
                        val cardsJson = context.assets.open("seed/japanese_cards/$cardsFileName")
                            .bufferedReader().use { it.readText() }
                        val cards = cardAdapter.fromJson(cardsJson)
                            ?: throw IllegalStateException("Failed to parse JP cards for set ${seedSet.setId} from $cardsFileName: result was null")

                        val cardEntities = cards.mapIndexed { index, seedCard ->
                            // Validate that sortKey matches number for Japanese cards
                            val expectedSortKey = seedCard.number.filter { it.isDigit() }.toIntOrNull() ?: (index + 1)
                            val actualSortKey = seedCard.sortKey ?: (index + 1)
                            if (BuildConfig.DEBUG && expectedSortKey != actualSortKey) {
                                Log.w(TAG, "VALIDATION: ${seedSet.setId} card ${seedCard.cardId} has sortKey mismatch: expected=$expectedSortKey, actual=$actualSortKey")
                            }

                            // Japanese cards should have null imageUrl (no Western fallback)
                            if (BuildConfig.DEBUG && seedCard.imageUrl != null && seedCard.imageUrl.contains("pokemontcg.io")) {
                                Log.w(TAG, "VALIDATION: JP card ${seedCard.cardId} has Western imageUrl: ${seedCard.imageUrl}")
                            }

                            CardEntity(
                                cardId = seedCard.cardId,
                                setId = seedSet.setId,
                                number = seedCard.number,
                                name = seedCard.name,
                                imageUrl = seedCard.imageUrl,
                                imageUrlHiRes = seedCard.imageUrlHiRes,
                                rarity = seedCard.rarity,
                                sortKey = seedCard.sortKey ?: (index + 1)
                            )
                        }
                        if (BuildConfig.DEBUG) Log.d(TAG, "Seeded ${cardEntities.size} JP cards for set ${seedSet.setId}")
                        cardDao.insertCards(cardEntities)
                    } catch (e: Exception) {
                        if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed JP cards for ${seedSet.setId}: ${e.message}")
                    }
                }
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed Japanese sets", e)
            throw e
        }
    }

    suspend fun ensureCardsLoadedForSet(setId: String) {
        // Cards are now pre-seeded from local JSON files,
        // so this method is kept for compatibility but doesn't need to fetch from API
    }

    private suspend fun seedPromoSubsets() {
        try {
            // Auto-discover JSON files in the promos folder
            val promoFiles = context.assets.list("seed/western_cards/Promos & Specials") ?: emptyArray()
            val jsonFiles = promoFiles.filter { it.endsWith(".json") }

            if (BuildConfig.DEBUG) Log.d(TAG, "Found ${jsonFiles.size} promo subset files: $jsonFiles")

            val promoAdapter = moshi.adapter(PromoSubsetJson::class.java)

            // Set IDs that belong to EXTRAS section (not PROMOS)
            val extrasSetIds = setOf(
                "southern_islands",
                "pikachu_world_collection"
            )

            jsonFiles.forEachIndexed { index, fileName ->
                try {
                    val jsonContent = context.assets.open("seed/western_cards/Promos & Specials/$fileName")
                        .bufferedReader().use { it.readText() }
                    val promoSubset = promoAdapter.fromJson(jsonContent)
                        ?: throw IllegalStateException("Failed to parse promo subset $fileName: result was null")

                    // Determine region: EXTRAS for special sets, PROMOS for promo sets
                    val region = if (promoSubset.setId in extrasSetIds) {
                        Region.EXTRAS.name
                    } else {
                        Region.PROMOS.name
                    }

                    // Insert set entity
                    val setEntity = SetEntity(
                        setId = promoSubset.setId,
                        region = region,
                        name = promoSubset.setName,
                        logoUrl = null, // Promos don't have logos
                        symbolUrl = null,
                        totalCards = promoSubset.cards.size,
                        sortOrder = WESTERN_PROMOS_SORT_START + index
                    )
                    setDao.insertSets(listOf(setEntity))

                    // Insert cards
                    val cardEntities = promoSubset.cards.mapIndexed { cardIndex, promoCard ->
                        val cardNumber = promoCard.number ?: promoCard.promoNo?.toString() ?: (cardIndex + 1).toString()
                        CardEntity(
                            cardId = promoCard.cardId,
                            setId = promoSubset.setId,
                            number = cardNumber,
                            name = promoCard.name,
                            imageUrl = null, // Offline-only, images are in assets
                            imageUrlHiRes = null,
                            rarity = null,
                            sortKey = promoCard.promoNo ?: (cardIndex + 1),
                            promotion = promoCard.promotion // Distribution context
                        )
                    }
                    cardDao.insertCards(cardEntities)

                    if (BuildConfig.DEBUG) Log.d(TAG, "Seeded promo subset: ${promoSubset.setName} (region=$region) with ${cardEntities.size} cards")
                } catch (e: Exception) {
                    if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed promo subset $fileName: ${e.message}")
                }
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed promo subsets", e)
            throw e
        }
    }

    private suspend fun seedJapanesePromos() {
        try {
            val promoAdapter = moshi.adapter(PromoSubsetJson::class.java)

            val jsonContent = context.assets.open("seed/japanese_cards/jp_unnumbered_promos_converted.json")
                .bufferedReader().use { it.readText() }
            val promoSubset = promoAdapter.fromJson(jsonContent)
                ?: throw IllegalStateException("Failed to parse jp_unnumbered_promos_converted.json: result was null")

            // Single set for all unnumbered JP promos
            val setId = "jp_unnumbered_promos"
            val setEntity = SetEntity(
                setId = setId,
                region = Region.JP_PROMOS.name,
                name = "Unnumbered Promos",
                logoUrl = null,
                symbolUrl = null,
                totalCards = promoSubset.cards.size,
                sortOrder = JP_PROMOS_SORT_ORDER
            )
            setDao.insertSets(listOf(setEntity))

            // Sort cards by year then by original order within each year
            val sortedCards = promoSubset.cards.sortedWith(
                compareBy<PromoCardJson> { it.year ?: 0 }
                    .thenBy { promoSubset.cards.indexOf(it) }
            )

            val cardEntities = sortedCards.mapIndexed { index, promoCard ->
                val cardNumber = promoCard.number ?: (index + 1).toString()
                CardEntity(
                    cardId = promoCard.cardId,
                    setId = setId,
                    number = cardNumber,
                    name = promoCard.name,
                    imageUrl = null,
                    imageUrlHiRes = null,
                    rarity = null,
                    sortKey = index + 1,
                    promotion = promoCard.promotion,
                    year = promoCard.year,
                    description = promoCard.description
                )
            }
            cardDao.insertCards(cardEntities)

            if (BuildConfig.DEBUG) Log.d(TAG, "Seeded JP Unnumbered Promos: ${cardEntities.size} cards as single set")
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed Japanese promo set", e)
            throw e
        }
    }

    private suspend fun seedJpSouthernIslands() {
        try {
            val adapter = moshi.adapter(JpSpecialSetJson::class.java)
            val jsonContent = context.assets.open("seed/japanese_cards/jp_southern_island.json")
                .bufferedReader().use { it.readText() }
            val specialSet = adapter.fromJson(jsonContent)
                ?: throw IllegalStateException("Failed to parse jp_southern_island.json: result was null")

            val setEntity = SetEntity(
                setId = specialSet.setId,
                region = Region.JP_EXTRAS.name,
                name = "[JP] ${specialSet.setName}",
                logoUrl = null,
                symbolUrl = null,
                totalCards = specialSet.cards.size,
                sortOrder = JP_SOUTHERN_ISLANDS_SORT_ORDER
            )
            setDao.insertSets(listOf(setEntity))

            val cardEntities = specialSet.cards.mapIndexed { index, card ->
                CardEntity(
                    cardId = card.id,
                    setId = specialSet.setId,
                    number = (index + 1).toString(),
                    name = card.name,
                    imageUrl = null,
                    imageUrlHiRes = null,
                    rarity = card.rarity,
                    sortKey = index + 1
                )
            }
            cardDao.insertCards(cardEntities)

            if (BuildConfig.DEBUG) Log.d(TAG, "Seeded JP Southern Islands: ${cardEntities.size} cards")
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to seed JP Southern Islands", e)
            throw e
        }
    }
}
