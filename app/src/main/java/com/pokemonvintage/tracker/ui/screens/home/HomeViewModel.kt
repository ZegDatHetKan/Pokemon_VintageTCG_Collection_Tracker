package com.pokemonvintage.tracker.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.repository.CollectionProgressSettingsRepository
import com.pokemonvintage.tracker.data.repository.SeedingRepository
import com.pokemonvintage.tracker.data.repository.SetRepository
import com.pokemonvintage.tracker.domain.model.CollectionProgressSettings
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.Region
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val westernSets: ImmutableList<PokemonSet> = persistentListOf(),
    val japaneseSets: ImmutableList<PokemonSet> = persistentListOf(),
    val promosSets: ImmutableList<PokemonSet> = persistentListOf(),
    val jpPromosSets: ImmutableList<PokemonSet> = persistentListOf(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val selectedPage: Int = 0, // 0 = Western, 1 = Japanese
    val showWesternSets: Boolean = true,
    val showJapaneseSets: Boolean = true
) {
    // Western promos completion
    val promosCompletionPercentage: Float
        get() {
            val totalCards = promosSets.sumOf { it.totalCards }
            val ownedCards = promosSets.sumOf { it.ownedCards }
            return if (totalCards > 0) (ownedCards.toFloat() / totalCards) * 100f else 0f
        }

    val promosTotalCards: Int
        get() = promosSets.sumOf { it.totalCards }

    val promosOwnedCards: Int
        get() = promosSets.sumOf { it.ownedCards }

    // Japanese promos completion
    val jpPromosCompletionPercentage: Float
        get() {
            val totalCards = jpPromosSets.sumOf { it.totalCards }
            val ownedCards = jpPromosSets.sumOf { it.ownedCards }
            return if (totalCards > 0) (ownedCards.toFloat() / totalCards) * 100f else 0f
        }

    val jpPromosTotalCards: Int
        get() = jpPromosSets.sumOf { it.totalCards }

    val jpPromosOwnedCards: Int
        get() = jpPromosSets.sumOf { it.ownedCards }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val setRepository: SetRepository,
    private val settingsRepository: CollectionProgressSettingsRepository,
    private val seedingRepository: SeedingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        initializeAndLoadSets()
    }

    fun onPageChanged(page: Int) {
        _uiState.value = _uiState.value.copy(selectedPage = page)
    }

    private fun initializeAndLoadSets() {
        viewModelScope.launch {
            try {
                if (seedingRepository.needsSeeding()) {
                    seedingRepository.seedDatabase()
                } else {
                    // Engine is process-scoped; re-register override sources on every launch
                    seedingRepository.registerExistenceOverrides()

                    // After migration 20→21, JP promo year sets need to be re-seeded
                    if (seedingRepository.needsJpPromoReseed()) {
                        seedingRepository.reseedJapanesePromos()
                    }

                    // Seed JP Southern Islands if not yet present (added after initial seeding)
                    if (seedingRepository.needsJpSouthernIslandsReseed()) {
                        seedingRepository.reseedJpSouthernIslands()
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to initialize database: ${e.message}"
                )
                return@launch
            }

            // Western-only promo regions
            val westernPromosFlow = combine(
                setRepository.getSetsByRegion(Region.PROMOS),
                setRepository.getSetsByRegion(Region.EXTRAS),
            ) { promos, extras ->
                promos + extras
            }

            // Japanese-only promo regions
            val jpPromosFlow = combine(
                setRepository.getSetsByRegion(Region.JP_PROMOS),
                setRepository.getSetsByRegion(Region.JP_EXTRAS),
                setRepository.getSetsByRegion(Region.JP_VENDING),
            ) { jpPromos, jpExtras, jpVending ->
                jpPromos + jpExtras + jpVending
            }

            combine(
                setRepository.getSetsByRegion(Region.WESTERN),
                setRepository.getSetsByRegion(Region.JAPANESE),
                westernPromosFlow,
                jpPromosFlow,
                settingsRepository.getSettings()
            ) { western, japanese, westernPromos, jpPromos, settings ->
                HomeCombinedData(western, japanese, westernPromos, jpPromos, settings)
            }
                .catch { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
                .collect { (westernSets, japaneseSets, promosSets, jpPromosSets, settings) ->
                    _uiState.value = _uiState.value.copy(
                        westernSets = if (settings.showWesternSets) westernSets.toImmutableList() else persistentListOf(),
                        japaneseSets = if (settings.showJapaneseSets) japaneseSets.toImmutableList() else persistentListOf(),
                        promosSets = promosSets.toImmutableList(),
                        jpPromosSets = jpPromosSets.toImmutableList(),
                        isLoading = false,
                        showWesternSets = settings.showWesternSets,
                        showJapaneseSets = settings.showJapaneseSets
                    )
                }
        }
    }
}

/** Container for the five combined flows in [HomeViewModel.initializeAndLoadSets]. */
private data class HomeCombinedData(
    val westernSets: List<PokemonSet>,
    val japaneseSets: List<PokemonSet>,
    val promosSets: List<PokemonSet>,
    val jpPromosSets: List<PokemonSet>,
    val settings: CollectionProgressSettings
)
