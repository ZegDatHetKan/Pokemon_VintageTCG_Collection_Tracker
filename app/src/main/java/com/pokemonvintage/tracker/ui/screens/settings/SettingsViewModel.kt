package com.pokemonvintage.tracker.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.repository.CollectionProgressSettingsRepository
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.util.CsvExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class SettingsUiState(
    val isExporting: Boolean = false,
    val exportSuccess: Boolean? = null,
    val exportError: String? = null,
    val showWesternSets: Boolean = true,
    val showJapaneseSets: Boolean = true,
    val regionToggleError: String? = null,
    val preferredLanguages: ImmutableList<Language> = persistentListOf(Language.ENGLISH),
    val disabledLanguages: ImmutableSet<Language> = persistentSetOf(),
    val languageSettingsError: String? = null,
    val nerdModeEnabled: Boolean = false
) {
    val enabledLanguages: List<Language>
        get() = Language.westernEntries.filter { it !in disabledLanguages }

    val otherEnabledLanguages: List<Language>
        get() = enabledLanguages.filter { it !in preferredLanguages }
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val csvExporter: CsvExporter,
    private val settingsRepository: CollectionProgressSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var exportedFiles: List<File>? = null

    init {
        loadRegionSettings()
    }

    private fun loadRegionSettings() {
        viewModelScope.launch {
            settingsRepository.getSettings().collect { settings ->
                _uiState.value = _uiState.value.copy(
                    showWesternSets = settings.showWesternSets,
                    showJapaneseSets = settings.showJapaneseSets,
                    preferredLanguages = settings.preferredLanguages.toImmutableList(),
                    disabledLanguages = settings.disabledLanguages.toImmutableSet(),
                    nerdModeEnabled = settings.nerdModeEnabled
                )
            }
        }
    }

    fun setShowWesternSets(show: Boolean) {
        val currentState = _uiState.value
        // Prevent disabling both regions
        if (!show && !currentState.showJapaneseSets) {
            _uiState.value = _uiState.value.copy(
                regionToggleError = "At least one region must be enabled"
            )
            return
        }
        viewModelScope.launch {
            settingsRepository.setShowWesternSets(show)
            _uiState.value = _uiState.value.copy(regionToggleError = null)
        }
    }

    fun setShowJapaneseSets(show: Boolean) {
        val currentState = _uiState.value
        // Prevent disabling both regions
        if (!show && !currentState.showWesternSets) {
            _uiState.value = _uiState.value.copy(
                regionToggleError = "At least one region must be enabled"
            )
            return
        }
        viewModelScope.launch {
            settingsRepository.setShowJapaneseSets(show)
            _uiState.value = _uiState.value.copy(regionToggleError = null)
        }
    }

    fun clearRegionToggleError() {
        _uiState.value = _uiState.value.copy(regionToggleError = null)
    }

    fun addToPreferredLanguages(language: Language) {
        val currentState = _uiState.value
        if (language in currentState.preferredLanguages) return
        if (language in currentState.disabledLanguages) return

        val newPreferred = currentState.preferredLanguages + language
        viewModelScope.launch {
            settingsRepository.setPreferredLanguages(newPreferred)
            _uiState.value = _uiState.value.copy(languageSettingsError = null)
        }
    }

    fun removeFromPreferredLanguages(language: Language) {
        val currentState = _uiState.value
        // Must keep at least one preferred language
        if (currentState.preferredLanguages.size <= 1) {
            _uiState.value = _uiState.value.copy(
                languageSettingsError = "At least one language must be preferred"
            )
            return
        }

        val newPreferred = currentState.preferredLanguages - language
        viewModelScope.launch {
            settingsRepository.setPreferredLanguages(newPreferred)
            _uiState.value = _uiState.value.copy(languageSettingsError = null)
        }
    }

    fun reorderPreferredLanguages(languages: List<Language>) {
        if (languages.isEmpty()) return
        viewModelScope.launch {
            settingsRepository.setPreferredLanguages(languages)
        }
    }

    fun movePreferredLanguageUp(language: Language) {
        val currentState = _uiState.value
        val currentIndex = currentState.preferredLanguages.indexOf(language)
        if (currentIndex <= 0) return // Already at top or not found

        val mutableList = currentState.preferredLanguages.toMutableList()
        mutableList.removeAt(currentIndex)
        mutableList.add(currentIndex - 1, language)
        viewModelScope.launch {
            settingsRepository.setPreferredLanguages(mutableList)
        }
    }

    fun movePreferredLanguageDown(language: Language) {
        val currentState = _uiState.value
        val currentIndex = currentState.preferredLanguages.indexOf(language)
        if (currentIndex < 0 || currentIndex >= currentState.preferredLanguages.size - 1) return // Already at bottom or not found

        val mutableList = currentState.preferredLanguages.toMutableList()
        mutableList.removeAt(currentIndex)
        mutableList.add(currentIndex + 1, language)
        viewModelScope.launch {
            settingsRepository.setPreferredLanguages(mutableList)
        }
    }

    fun toggleLanguageDisabled(language: Language) {
        val currentState = _uiState.value
        val isCurrentlyDisabled = language in currentState.disabledLanguages

        if (isCurrentlyDisabled) {
            // Enable the language
            val newDisabled = currentState.disabledLanguages - language
            viewModelScope.launch {
                settingsRepository.setDisabledLanguages(newDisabled)
                _uiState.value = _uiState.value.copy(languageSettingsError = null)
            }
        } else {
            // Disable the language - but not if it's the only preferred language
            if (language in currentState.preferredLanguages && currentState.preferredLanguages.size <= 1) {
                _uiState.value = _uiState.value.copy(
                    languageSettingsError = "Cannot disable the only preferred language"
                )
                return
            }

            // Remove from preferred if present, then disable
            val newPreferred = currentState.preferredLanguages - language
            val newDisabled = currentState.disabledLanguages + language
            viewModelScope.launch {
                if (language in currentState.preferredLanguages) {
                    settingsRepository.setPreferredLanguages(newPreferred.ifEmpty { listOf(Language.ENGLISH) })
                }
                settingsRepository.setDisabledLanguages(newDisabled)
                _uiState.value = _uiState.value.copy(languageSettingsError = null)
            }
        }
    }

    fun clearLanguageSettingsError() {
        _uiState.value = _uiState.value.copy(languageSettingsError = null)
    }

    fun setNerdModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNerdModeEnabled(enabled)
        }
    }

    fun exportToCsv() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isExporting = true,
                exportSuccess = null,
                exportError = null
            )

            try {
                exportedFiles = csvExporter.exportAllToCsv()
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportSuccess = true
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportError = e.message ?: "Export failed"
                )
            }
        }
    }

    fun shareExportedFiles(): Intent? {
        val files = exportedFiles ?: return null

        val uris = files.mapNotNull { file ->
            try {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            } catch (e: Exception) {
                null
            }
        }

        if (uris.isEmpty()) return null

        return Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "text/csv"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun clearExportState() {
        _uiState.value = _uiState.value.copy(
            exportSuccess = null,
            exportError = null
        )
    }
}
