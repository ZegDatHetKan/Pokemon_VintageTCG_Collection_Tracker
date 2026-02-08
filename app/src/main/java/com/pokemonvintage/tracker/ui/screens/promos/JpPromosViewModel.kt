package com.pokemonvintage.tracker.ui.screens.promos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.repository.SetRepository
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

data class JpPromosUiState(
    val promoSubsets: ImmutableList<PokemonSet> = persistentListOf(),
    val extraSubsets: ImmutableList<PokemonSet> = persistentListOf(),
    val vendingSubsets: ImmutableList<PokemonSet> = persistentListOf(),
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val subsets: List<PokemonSet>
        get() = promoSubsets + extraSubsets + vendingSubsets
}

@HiltViewModel
class JpPromosViewModel @Inject constructor(
    private val setRepository: SetRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(JpPromosUiState())
    val uiState: StateFlow<JpPromosUiState> = _uiState.asStateFlow()

    init {
        loadJpPromoSubsets()
    }

    private fun loadJpPromoSubsets() {
        viewModelScope.launch {
            combine(
                setRepository.getSetsByRegion(Region.JP_PROMOS),
                setRepository.getSetsByRegion(Region.JP_EXTRAS),
                setRepository.getSetsByRegion(Region.JP_VENDING),
            ) { jpPromos, jpExtras, jpVending ->
                Triple(jpPromos, jpExtras, jpVending)
            }
                .catch { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
                .collect { (promos, extras, vending) ->
                    _uiState.value = _uiState.value.copy(
                        promoSubsets = promos.toImmutableList(),
                        extraSubsets = extras.toImmutableList(),
                        vendingSubsets = vending.toImmutableList(),
                        isLoading = false
                    )
                }
        }
    }
}
