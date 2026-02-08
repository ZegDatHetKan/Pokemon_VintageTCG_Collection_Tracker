package com.pokemonvintage.tracker.domain.rules

import android.content.Context
import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import com.pokemonvintage.tracker.domain.model.Language
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "BlackStarExistenceSource"
private const val ASSET_PATH = "seed/western_cards/Promos & Specials/WOTC_Blackstar_BS_with_languages_and_variants.json"

/**
 * JSON model for a single row in the Black Star languages/variants JSON.
 */
@JsonClass(generateAdapter = true)
data class BlackStarEntryJson(
    @Json(name = "number") val number: Int,
    @Json(name = "pokemon") val pokemon: String,
    @Json(name = "type") val type: String,
    @Json(name = "variant_description") val variantDescription: String?,
    @Json(name = "languages") val languages: List<String>
)

/**
 * CardExistenceOverrideSource that loads per-card language and variant rules
 * from the Black Star seed JSON.
 *
 * Each card gets:
 *   - allowedLanguages: union of all languages across standard + variant rows
 *   - variantsByLanguage: for each language, the list of variant CardVariants
 *     (only populated from rows with type="variant")
 */
@Singleton
class BlackStarExistenceSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val moshi: Moshi
) : CardExistenceOverrideSource {

    // cardId -> CardExistenceOverride
    private val overrides: Map<String, CardExistenceOverride> by lazy { loadOverrides() }

    override fun getOverride(cardId: String): CardExistenceOverride? {
        return overrides[cardId]
    }

    private fun loadOverrides(): Map<String, CardExistenceOverride> {
        return try {
            val json = context.assets.open(ASSET_PATH)
                .bufferedReader().use { it.readText() }

            val listType = Types.newParameterizedType(List::class.java, BlackStarEntryJson::class.java)
            val adapter = moshi.adapter<List<BlackStarEntryJson>>(listType)
            val entries = adapter.fromJson(json) ?: emptyList()

            buildOverrides(entries)
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to load Black Star existence rules: ${e.message}")
            emptyMap()
        }
    }

    private fun buildOverrides(entries: List<BlackStarEntryJson>): Map<String, CardExistenceOverride> {
        // Group entries by promo number
        val byNumber = entries.groupBy { it.number }
        val result = mutableMapOf<String, CardExistenceOverride>()

        for ((number, rows) in byNumber) {
            val cardId = "wotc_promo_%03d".format(number)

            // Collect all languages across all rows (standard + variant) for this card
            val allLanguages = mutableSetOf<Language>()
            rows.forEach { row ->
                row.languages.forEach { code ->
                    mapLanguageCode(code)?.let { allLanguages.add(it) }
                }
            }

            // Build variant data: for each variant row, create a CardVariant
            // and track which languages it's available in
            val variantRows = rows.filter { it.type == "variant" }
            val variantsByLanguage = mutableMapOf<Language, MutableList<CardVariant>>()

            variantRows.forEach { row ->
                val variantId = buildVariantId(number, row.variantDescription ?: "unknown")
                val displayName = row.variantDescription ?: "Variant"
                val variantLanguages = row.languages.mapNotNull { mapLanguageCode(it) }.toSet()

                val variant = CardVariant(
                    id = variantId,
                    displayName = displayName,
                    allowedLanguages = variantLanguages
                )

                // Add this variant to each language it supports
                for (lang in variantLanguages) {
                    variantsByLanguage.getOrPut(lang) { mutableListOf() }.add(variant)
                }
            }

            result[cardId] = CardExistenceOverride(
                cardId = cardId,
                allowedLanguages = allLanguages,
                variantsByLanguage = variantsByLanguage
            )
        }

        if (BuildConfig.DEBUG) Log.d(TAG, "Loaded ${result.size} Black Star card overrides")
        return result
    }

    private fun buildVariantId(number: Int, description: String): String {
        // Create a stable ID from number + description
        val sanitized = description.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return "bs_${number}_$sanitized"
    }

    companion object {
        /** Maps JSON country codes to Language enum values. */
        fun mapLanguageCode(code: String): Language? {
            return when (code) {
                "US" -> Language.ENGLISH
                "DE" -> Language.GERMAN
                "FR" -> Language.FRENCH
                "IT" -> Language.ITALIAN
                "ES" -> Language.SPANISH
                "PT" -> Language.PORTUGUESE
                "NL" -> Language.DUTCH
                else -> {
                    if (BuildConfig.DEBUG) Log.w(TAG, "Unknown language code: $code")
                    null
                }
            }
        }
    }
}
