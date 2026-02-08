package com.pokemonvintage.tracker.data.repository

import com.pokemonvintage.tracker.data.local.dao.CollectionProgressSettingsDao
import com.pokemonvintage.tracker.data.local.entity.CollectionProgressSettingsEntity
import com.pokemonvintage.tracker.domain.model.CollectionProgressSettings
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CollectionProgressSettingsRepository @Inject constructor(
    private val dao: CollectionProgressSettingsDao
) {
    /**
     * Get settings as a Flow for reactive updates.
     */
    fun getSettings(): Flow<CollectionProgressSettings> {
        return dao.getSettings().map { entity ->
            entity?.toDomain() ?: CollectionProgressSettings()
        }.distinctUntilChanged()
    }

    /**
     * Get current settings (one-shot).
     */
    suspend fun getSettingsOnce(): CollectionProgressSettings {
        return dao.getSettingsOnce()?.toDomain() ?: CollectionProgressSettings()
    }

    /**
     * Save all settings.
     */
    suspend fun saveSettings(settings: CollectionProgressSettings) {
        dao.saveSettings(settings.toEntity())
    }

    /**
     * Update selected languages for progress tracking.
     * Empty set = ANY (ignore language), non-empty = filter to those languages.
     */
    suspend fun setSelectedLanguages(languages: Set<Language>) {
        ensureSettingsExist()
        dao.updateSelectedLanguages(languages.joinToString(",") { it.name })
    }

    /**
     * Toggle a single language in the selection.
     * If current selection is ANY (empty), selecting a language switches to that language only.
     * If current selection has languages, toggle the specific language.
     */
    suspend fun toggleLanguageSelection(language: Language) {
        val current = getSettingsOnce()
        val newSelection = if (current.selectedLanguages.isEmpty()) {
            // Currently ANY, switch to single language
            setOf(language)
        } else if (language in current.selectedLanguages) {
            // Remove language (if only one left, go back to ANY)
            val remaining = current.selectedLanguages - language
            remaining // Empty set = ANY
        } else {
            // Add language
            current.selectedLanguages + language
        }
        setSelectedLanguages(newSelection)
    }

    /**
     * Set language selection to ANY (empty set - ignore language).
     */
    suspend fun setLanguageAny() {
        ensureSettingsExist()
        dao.updateSelectedLanguages("")
    }

    /**
     * Update global edition constraint.
     */
    suspend fun setGlobalEdition(edition: ProgressEditionFilter) {
        ensureSettingsExist()
        dao.updateGlobalEdition(edition.name)
    }

    /**
     * Toggle visibility of a set.
     */
    suspend fun toggleSetVisibility(setId: String) {
        val current = getSettingsOnce()
        val newHiddenIds = if (setId in current.hiddenSetIds) {
            current.hiddenSetIds - setId
        } else {
            current.hiddenSetIds + setId
        }
        ensureSettingsExist()
        dao.updateHiddenSetIds(newHiddenIds.joinToString(","))
    }

    /**
     * Set visibility for a specific set.
     */
    suspend fun setSetVisibility(setId: String, visible: Boolean) {
        val current = getSettingsOnce()
        val newHiddenIds = if (visible) {
            current.hiddenSetIds - setId
        } else {
            current.hiddenSetIds + setId
        }
        ensureSettingsExist()
        dao.updateHiddenSetIds(newHiddenIds.joinToString(","))
    }

    /**
     * Update show Western sets toggle.
     */
    suspend fun setShowWesternSets(show: Boolean) {
        ensureSettingsExist()
        dao.updateShowWesternSets(show)
    }

    /**
     * Update show Japanese sets toggle.
     */
    suspend fun setShowJapaneseSets(show: Boolean) {
        ensureSettingsExist()
        dao.updateShowJapaneseSets(show)
    }

    /**
     * Update preferred languages list.
     */
    suspend fun setPreferredLanguages(languages: List<Language>) {
        if (languages.isEmpty()) return // Must have at least one preferred language
        ensureSettingsExist()
        dao.updatePreferredLanguages(languages.joinToString(",") { it.name })
    }

    /**
     * Update disabled languages set.
     */
    suspend fun setDisabledLanguages(languages: Set<Language>) {
        ensureSettingsExist()
        dao.updateDisabledLanguages(languages.joinToString(",") { it.name })
    }

    /**
     * Update nerd mode toggle.
     */
    suspend fun setNerdModeEnabled(enabled: Boolean) {
        ensureSettingsExist()
        dao.updateNerdModeEnabled(enabled)
    }

    /**
     * Update minimum accepted card condition for completion tracking.
     */
    suspend fun setMinimumCondition(condition: Condition) {
        ensureSettingsExist()
        dao.updateMinimumCondition(condition.name)
    }

    /**
     * Update show total progress bar toggle.
     */
    suspend fun setShowTotalProgressBar(show: Boolean) {
        ensureSettingsExist()
        dao.updateShowTotalProgressBar(show)
    }

    /**
     * Update trade grid view preference.
     */
    suspend fun setTradeGridViewEnabled(enabled: Boolean) {
        ensureSettingsExist()
        dao.updateTradeGridViewEnabled(enabled)
    }

    /**
     * Ensure a settings row exists in the database.
     */
    private suspend fun ensureSettingsExist() {
        if (dao.getSettingsOnce() == null) {
            dao.saveSettings(CollectionProgressSettingsEntity())
        }
    }

    private fun CollectionProgressSettingsEntity.toDomain(): CollectionProgressSettings {
        return CollectionProgressSettings(
            selectedLanguages = if (selectedLanguages.isBlank()) {
                emptySet() // ANY
            } else {
                selectedLanguages.split(",").mapNotNull { name ->
                    try { Language.valueOf(name) } catch (e: Exception) { null }
                }.toSet()
            },
            globalEdition = try {
                ProgressEditionFilter.valueOf(globalEdition)
            } catch (e: Exception) {
                ProgressEditionFilter.ANY
            },
            hiddenSetIds = if (hiddenSetIds.isBlank()) {
                emptySet()
            } else {
                hiddenSetIds.split(",").toSet()
            },
            showWesternSets = showWesternSets,
            showJapaneseSets = showJapaneseSets,
            preferredLanguages = if (preferredLanguages.isBlank()) {
                listOf(Language.ENGLISH)
            } else {
                preferredLanguages.split(",").mapNotNull { name ->
                    try { Language.valueOf(name) } catch (e: Exception) { null }
                }.ifEmpty { listOf(Language.ENGLISH) }
            },
            disabledLanguages = if (disabledLanguages.isBlank()) {
                emptySet()
            } else {
                disabledLanguages.split(",").mapNotNull { name ->
                    try { Language.valueOf(name) } catch (e: Exception) { null }
                }.toSet()
            },
            nerdModeEnabled = nerdModeEnabled,
            minimumCondition = try {
                Condition.valueOf(minimumCondition)
            } catch (e: Exception) {
                Condition.LIGHT_PLAYED
            },
            showTotalProgressBar = showTotalProgressBar,
            tradeGridViewEnabled = tradeGridViewEnabled
        )
    }

    private fun CollectionProgressSettings.toEntity(): CollectionProgressSettingsEntity {
        return CollectionProgressSettingsEntity(
            selectedLanguages = selectedLanguages.joinToString(",") { it.name },
            globalEdition = globalEdition.name,
            orderingMode = "CHRONOLOGICAL",
            hiddenSetIds = hiddenSetIds.joinToString(","),
            showWesternSets = showWesternSets,
            showJapaneseSets = showJapaneseSets,
            preferredLanguages = preferredLanguages.joinToString(",") { it.name },
            disabledLanguages = disabledLanguages.joinToString(",") { it.name },
            nerdModeEnabled = nerdModeEnabled,
            minimumCondition = minimumCondition.name,
            showTotalProgressBar = showTotalProgressBar,
            tradeGridViewEnabled = tradeGridViewEnabled
        )
    }
}
