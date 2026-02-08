package com.pokemonvintage.tracker.data.repository

import com.pokemonvintage.tracker.data.local.dao.SetOverrideDao
import com.pokemonvintage.tracker.data.local.entity.SetOverrideEntity
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.ProgressLanguageFilter
import com.pokemonvintage.tracker.domain.model.SetOverride
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SetOverrideRepository @Inject constructor(
    private val dao: SetOverrideDao
) {
    /**
     * Get override for a specific set as a Flow.
     */
    fun getOverrideForSet(setId: String): Flow<SetOverride?> {
        return dao.getOverrideForSet(setId).map { entity ->
            entity?.toDomain()
        }
    }

    /**
     * Get override for a specific set (one-shot).
     */
    suspend fun getOverrideForSetOnce(setId: String): SetOverride? {
        return dao.getOverrideForSetOnce(setId)?.toDomain()
    }

    /**
     * Get all enabled overrides as a Flow.
     */
    fun getAllEnabledOverrides(): Flow<List<SetOverride>> {
        return dao.getAllEnabledOverrides().map { entities ->
            entities.map { it.toDomain() }
        }.distinctUntilChanged()
    }

    /**
     * Get all enabled overrides (one-shot).
     */
    suspend fun getAllEnabledOverridesOnce(): List<SetOverride> {
        return dao.getAllEnabledOverridesOnce().map { it.toDomain() }
    }

    /**
     * Save or update an override for a set.
     */
    suspend fun saveOverride(override: SetOverride) {
        dao.saveOverride(override.toEntity())
    }

    /**
     * Delete override for a set.
     */
    suspend fun deleteOverride(setId: String) {
        dao.deleteOverride(setId)
    }

    /**
     * Enable or disable an override for a set.
     */
    suspend fun setOverrideEnabled(setId: String, enabled: Boolean) {
        dao.setOverrideEnabled(setId, enabled)
    }

    private fun SetOverrideEntity.toDomain(): SetOverride {
        // Parse selectedLanguages to determine languageOverride
        val parsedLanguages = if (selectedLanguages.isBlank()) {
            emptySet()
        } else {
            selectedLanguages.split(",").mapNotNull { name ->
                try { Language.valueOf(name) } catch (e: Exception) { null }
            }.toSet()
        }

        // Derive languageOverride from selectedLanguages
        val languageOverride: ProgressLanguageFilter = when {
            parsedLanguages.isEmpty() -> ProgressLanguageFilter.ANY
            parsedLanguages.size == 1 -> ProgressLanguageFilter.Specific(parsedLanguages.first())
            else -> ProgressLanguageFilter.ANY // Multiple languages defaults to ANY for single filter
        }

        // Parse conditionOverride: empty string = null (use global)
        val parsedCondition: Condition? = if (conditionOverride.isBlank()) {
            null
        } else {
            try { Condition.valueOf(conditionOverride) } catch (e: Exception) { null }
        }

        return SetOverride(
            setId = setId,
            languageOverride = languageOverride,
            editionOverride = try {
                ProgressEditionFilter.valueOf(editionOverride)
            } catch (e: Exception) {
                ProgressEditionFilter.ANY
            },
            isEnabled = isEnabled,
            selectedLanguages = parsedLanguages,
            conditionOverride = parsedCondition
        )
    }

    private fun SetOverride.toEntity(): SetOverrideEntity {
        // Serialize languageOverride to selectedLanguages string
        val languagesString = when (val filter = languageOverride) {
            is ProgressLanguageFilter.ANY -> ""
            is ProgressLanguageFilter.Specific -> filter.language.name
        }

        return SetOverrideEntity(
            setId = setId,
            selectedLanguages = languagesString,
            editionOverride = editionOverride.name,
            isEnabled = isEnabled,
            conditionOverride = conditionOverride?.name ?: ""
        )
    }
}
