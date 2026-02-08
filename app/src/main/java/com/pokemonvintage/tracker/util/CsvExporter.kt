package com.pokemonvintage.tracker.util

import android.content.Context
import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import com.pokemonvintage.tracker.data.local.dao.CardDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "CsvExporter"

@Singleton
class CsvExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cardDao: CardDao
) {
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
        .withZone(ZoneId.systemDefault())

    suspend fun exportAllToCsv(): List<File> = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            throw IOException("Failed to create export directory: ${exportDir.absolutePath}")
        }
        val timestamp = dateFormatter.format(Instant.now())

        listOf(exportCollection(exportDir, timestamp))
    }

    private suspend fun exportCollection(exportDir: File, timestamp: String): File {
        val file = File(exportDir, "collection_$timestamp.csv")
        val rows = cardDao.getAllCardsForCsvExport()
        if (BuildConfig.DEBUG) Log.d(TAG, "Exporting ${rows.size} rows to CSV")

        try {
            FileWriter(file).use { writer ->
                writer.append("card_name,set,set_number,variant,language,condition,qty\n")

                rows.forEach { row ->
                    val isOwned = row.count != null

                    val variant = if (isOwned) mapVariant(row.edition, row.isShadowless ?: false) else ""
                    val language = if (isOwned) mapLanguage(row.language) else ""
                    val condition = if (isOwned) mapCondition(row.condition) else ""
                    val qty = row.count ?: 1

                    writer.append("${escapeCsv(row.cardName)},")
                    writer.append("${escapeCsv(row.setName)},")
                    writer.append("${escapeCsv(row.cardNumber)},")
                    writer.append("${escapeCsv(variant)},")
                    writer.append("${escapeCsv(language)},")
                    writer.append("${escapeCsv(condition)},")
                    writer.append("$qty\n")
                }
            }
        } catch (e: IOException) {
            throw IOException("Failed to write CSV file: ${e.message}", e)
        }

        if (BuildConfig.DEBUG) Log.d(TAG, "Successfully exported collection to ${file.absolutePath}")
        return file
    }

    private fun mapVariant(edition: String?, isShadowless: Boolean): String = when {
        edition == "FIRST_EDITION" -> "1ed"
        isShadowless -> "shadowless"
        edition == "UNLIMITED" -> "unlimited"
        else -> "unlimited"
    }

    private fun mapLanguage(language: String?): String = when (language) {
        "ENGLISH" -> "EN"
        "JAPANESE" -> "JP"
        "GERMAN" -> "DE"
        "FRENCH" -> "FR"
        "ITALIAN" -> "IT"
        "SPANISH" -> "ES"
        "PORTUGUESE" -> "PT"
        "DUTCH" -> "NL"
        "KOREAN" -> "KO"
        "CHINESE" -> "ZH"
        "RUSSIAN" -> "RU"
        else -> language ?: ""
    }

    private fun mapCondition(condition: String?): String = when (condition) {
        "MINT" -> "M"
        "NEAR_MINT" -> "NM"
        "LIGHT_PLAYED" -> "LP"
        "MODERATE_PLAYED" -> "MP"
        "HEAVY_PLAYED" -> "HP"
        "DAMAGED" -> "DMG"
        else -> condition ?: ""
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
