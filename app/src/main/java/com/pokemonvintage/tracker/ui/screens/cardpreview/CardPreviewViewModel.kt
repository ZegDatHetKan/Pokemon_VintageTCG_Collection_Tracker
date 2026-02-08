package com.pokemonvintage.tracker.ui.screens.cardpreview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.CollectionProgressSettingsRepository
import com.pokemonvintage.tracker.data.repository.OwnedCardRepository
import com.pokemonvintage.tracker.data.repository.SetRepository
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.GradingCompany
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.OwnedCard
import com.pokemonvintage.tracker.domain.model.PokemonCard
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.Region
import com.pokemonvintage.tracker.domain.rules.CardVariant
import com.pokemonvintage.tracker.domain.rules.CollectionMode
import com.pokemonvintage.tracker.domain.rules.ExistenceRulesEngine
import com.pokemonvintage.tracker.ui.screens.carddetail.OwnershipFormState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CardPreviewUiState(
    val card: PokemonCard? = null,
    val set: PokemonSet? = null,
    val cardIds: ImmutableList<String> = persistentListOf(),
    val currentCardIndex: Int = 0,
    val isLoading: Boolean = true,
    val showAddCardModal: Boolean = false,
    val showEditCardModal: Boolean = false,
    val editingOwnedCard: OwnedCard? = null,
    val ownedCards: ImmutableList<OwnedCard> = persistentListOf(),
    val isJapanese: Boolean = false,
    val isShadowlessEnabled: Boolean = false,
    val isShadowlessForced: Boolean = false,
    val isEditionForced: Boolean = false,
    val isNoRarityEnabled: Boolean = false,
    val preferredLanguages: ImmutableList<Language> = persistentListOf(Language.ENGLISH),
    val otherEnabledLanguages: ImmutableList<Language> = persistentListOf(),
    val nerdModeEnabled: Boolean = false,
    val allowedLanguages: ImmutableSet<Language> = Language.entries.toImmutableSet(),
    val variantResetMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class CardPreviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cardRepository: CardRepository,
    private val setRepository: SetRepository,
    private val ownedCardRepository: OwnedCardRepository,
    private val settingsRepository: CollectionProgressSettingsRepository
) : ViewModel() {

    private val initialCardId: String = savedStateHandle.get<String>("cardId") ?: ""
    private val setId: String = savedStateHandle.get<String>("setId") ?: ""

    private val _uiState = MutableStateFlow(CardPreviewUiState())
    val uiState: StateFlow<CardPreviewUiState> = _uiState.asStateFlow()

    private val _formState = MutableStateFlow(OwnershipFormState())
    val formState: StateFlow<OwnershipFormState> = _formState.asStateFlow()

    init {
        if (initialCardId.isNotEmpty() && setId.isNotEmpty()) {
            loadSetCardsAndInitialCard()
            loadLanguageSettings()
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = "Invalid navigation: missing card or set ID"
            )
        }
    }

    private fun loadLanguageSettings() {
        viewModelScope.launch {
            settingsRepository.getSettings().collect { settings ->
                val currentCard = _uiState.value.card
                val mode = CollectionMode(
                    nerdModeEnabled = settings.nerdModeEnabled
                )
                val currentSetId = currentCard?.setId ?: setId
                val region = _uiState.value.set?.region ?: Region.WESTERN
                val cardId = currentCard?.cardId ?: ""
                _uiState.value = _uiState.value.copy(
                    preferredLanguages = settings.preferredLanguages.toImmutableList(),
                    otherEnabledLanguages = settings.otherEnabledLanguages.toImmutableList(),
                    nerdModeEnabled = settings.nerdModeEnabled,
                    isShadowlessEnabled = ExistenceRulesEngine.isShadowlessAvailable(currentSetId, region, mode),
                    isNoRarityEnabled = ExistenceRulesEngine.isNoRarityAvailable(currentSetId, region, mode),
                    allowedLanguages = ExistenceRulesEngine.allowedLanguages(cardId, currentSetId, region, mode).toImmutableSet()
                )
            }
        }
    }

    private fun loadSetCardsAndInitialCard() {
        viewModelScope.launch {
            // Load all card IDs in the set for swiping
            val cardIds = cardRepository.getCardIdsBySet(setId)
            val initialIndex = cardIds.indexOf(initialCardId).coerceAtLeast(0)

            _uiState.value = _uiState.value.copy(
                cardIds = cardIds.toImmutableList(),
                currentCardIndex = initialIndex
            )

            // Load the initial card details
            loadCardAtIndex(initialIndex)
        }
    }

    private fun loadCardAtIndex(index: Int) {
        val cardIds = _uiState.value.cardIds
        if (index !in cardIds.indices) return

        val cardId = cardIds[index]
        viewModelScope.launch {
            val card = cardRepository.getCardById(cardId).first()
            if (card != null) {
                val set = setRepository.getSetById(card.setId)
                val mode = CollectionMode(
                    nerdModeEnabled = _uiState.value.nerdModeEnabled
                )
                val region = set?.region ?: Region.WESTERN
                val isJapanese = region.isJapanese ||
                    ExistenceRulesEngine.allowedLanguagesForSet(card.setId, region) == setOf(Language.JAPANESE)

                // Load owned cards for this card
                val ownedCards = ownedCardRepository.getOwnedCardsByCardId(cardId).first()

                _uiState.value = _uiState.value.copy(
                    card = card,
                    set = set,
                    currentCardIndex = index,
                    isLoading = false,
                    isJapanese = isJapanese,
                    isShadowlessEnabled = ExistenceRulesEngine.isShadowlessAvailable(card.setId, region, mode),
                    isNoRarityEnabled = ExistenceRulesEngine.isNoRarityAvailable(card.setId, region, mode),
                    ownedCards = ownedCards.toImmutableList(),
                    allowedLanguages = ExistenceRulesEngine.allowedLanguages(card.cardId, card.setId, region, mode).toImmutableSet()
                )
            }
        }
    }

    private fun refreshOwnedCards() {
        val cardId = _uiState.value.card?.cardId ?: return
        viewModelScope.launch {
            val ownedCards = ownedCardRepository.getOwnedCardsByCardId(cardId).first()
            _uiState.value = _uiState.value.copy(ownedCards = ownedCards.toImmutableList())
        }
    }

    fun onPageChanged(newIndex: Int) {
        if (newIndex != _uiState.value.currentCardIndex) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            loadCardAtIndex(newIndex)
        }
    }

    fun showAddCardModal() {
        resetForm()
        // For Japanese sets, automatically set language to Japanese
        if (_uiState.value.isJapanese) {
            _formState.value = _formState.value.copy(language = Language.JAPANESE)
        }
        recomputeVariantFlags(_formState.value.language)
        _uiState.value = _uiState.value.copy(showAddCardModal = true)
    }

    fun hideAddCardModal() {
        _uiState.value = _uiState.value.copy(showAddCardModal = false)
        resetForm()
    }

    fun showEditCardModal(ownedCard: OwnedCard) {
        // Populate form with existing card data
        _formState.value = OwnershipFormState(
            language = ownedCard.language,
            edition = ownedCard.edition,
            condition = ownedCard.condition,
            count = ownedCard.count,
            isShadowless = ownedCard.isShadowless,
            isNoRarity = ownedCard.isNoRarity,
            isGraded = ownedCard.isGraded,
            gradingCompany = ownedCard.gradingCompany,
            grade = ownedCard.grade
        )
        recomputeVariantFlags(ownedCard.language)
        _uiState.value = _uiState.value.copy(
            showEditCardModal = true,
            editingOwnedCard = ownedCard
        )
    }

    fun hideEditCardModal() {
        _uiState.value = _uiState.value.copy(
            showEditCardModal = false,
            editingOwnedCard = null
        )
        resetForm()
    }

    fun updateLanguage(language: Language) {
        _formState.value = _formState.value.copy(language = language)
        recomputeVariantFlags(language)
    }

    fun clearVariantResetMessage() {
        _uiState.value = _uiState.value.copy(variantResetMessage = null)
    }

    fun updateEdition(edition: Edition) {
        val card = _uiState.value.card
        val form = _formState.value
        val currentSetId = card?.setId ?: setId
        val cardId = card?.cardId ?: ""

        val normalizedEdition = ExistenceRulesEngine.normalizeEdition(cardId, currentSetId, edition)
        val shadowlessForced = ExistenceRulesEngine.isShadowlessForced(cardId, currentSetId, form.language, normalizedEdition)
        val shadowlessAvailable = ExistenceRulesEngine.isShadowlessAvailable(currentSetId, form.language)

        _formState.value = form.copy(
            edition = normalizedEdition,
            isShadowless = when {
                shadowlessForced -> true
                !shadowlessAvailable -> false
                else -> form.isShadowless
            }
        )

        _uiState.value = _uiState.value.copy(
            isShadowlessForced = shadowlessForced
        )
    }

    fun updateCondition(condition: Condition) {
        _formState.value = _formState.value.copy(condition = condition)
    }

    fun updateCount(count: Int) {
        _formState.value = _formState.value.copy(count = count.coerceAtLeast(1))
    }

    fun updateShadowless(isShadowless: Boolean) {
        if (_uiState.value.isShadowlessForced && !isShadowless) return
        _formState.value = _formState.value.copy(isShadowless = isShadowless)
    }

    fun updateNoRarity(isNoRarity: Boolean) {
        _formState.value = _formState.value.copy(isNoRarity = isNoRarity)
    }

    fun updateGraded(isGraded: Boolean) {
        _formState.value = _formState.value.copy(
            isGraded = isGraded,
            gradingCompany = if (isGraded) GradingCompany.PSA else null,
            grade = if (isGraded) 10f else null
        )
    }

    fun updateGradingCompany(company: GradingCompany) {
        _formState.value = _formState.value.copy(gradingCompany = company)
    }

    fun updateGrade(grade: Float) {
        _formState.value = _formState.value.copy(grade = grade.coerceIn(1f, 10f))
    }

    fun addToCollection() {
        val currentCard = _uiState.value.card ?: return
        viewModelScope.launch {
            val form = _formState.value

            // Defense-in-depth: reject invalid language for this card
            if (form.language !in _uiState.value.allowedLanguages) return@launch

            val normalizedEdition = ExistenceRulesEngine.normalizeEdition(
                currentCard.cardId, currentCard.setId, form.edition
            )
            val normalizedShadowless = ExistenceRulesEngine.normalizeShadowless(
                currentCard.cardId, currentCard.setId, form.language,
                normalizedEdition, form.isShadowless
            )

            val ownedCard = OwnedCard(
                cardId = currentCard.cardId,
                language = form.language,
                edition = normalizedEdition,
                condition = form.condition,
                count = form.count,
                isShadowless = normalizedShadowless,
                isNoRarity = form.isNoRarity,
                isGraded = form.isGraded,
                gradingCompany = form.gradingCompany,
                grade = form.grade
            )
            try {
                ownedCardRepository.addOrUpdateOwnedCard(ownedCard)
            } catch (e: IllegalArgumentException) {
                _uiState.value = _uiState.value.copy(error = e.message)
                return@launch
            }
            hideAddCardModal()
            refreshOwnedCards()
        }
    }

    fun saveEditedCard() {
        val editingCard = _uiState.value.editingOwnedCard ?: return
        viewModelScope.launch {
            val form = _formState.value

            // Defense-in-depth: reject invalid language for this card
            if (form.language !in _uiState.value.allowedLanguages) return@launch

            val normalizedEdition = ExistenceRulesEngine.normalizeEdition(
                editingCard.cardId, _uiState.value.card?.setId ?: setId, form.edition
            )
            val normalizedShadowless = ExistenceRulesEngine.normalizeShadowless(
                editingCard.cardId, _uiState.value.card?.setId ?: setId, form.language,
                normalizedEdition, form.isShadowless
            )

            val updatedCard = editingCard.copy(
                language = form.language,
                edition = normalizedEdition,
                condition = form.condition,
                count = form.count,
                isShadowless = normalizedShadowless,
                isNoRarity = form.isNoRarity,
                isGraded = form.isGraded,
                gradingCompany = form.gradingCompany,
                grade = form.grade
            )
            try {
                ownedCardRepository.updateOwnedCard(updatedCard)
            } catch (e: IllegalArgumentException) {
                _uiState.value = _uiState.value.copy(error = e.message)
                return@launch
            }
            hideEditCardModal()
            refreshOwnedCards()
        }
    }

    fun deleteOwnedCard() {
        val editingCard = _uiState.value.editingOwnedCard ?: return
        viewModelScope.launch {
            ownedCardRepository.removeOwnedCard(editingCard.id)
            hideEditCardModal()
            refreshOwnedCards()
        }
    }

    /**
     * Recompute isShadowlessEnabled/isNoRarityEnabled based on the selected language,
     * and auto-reset form fields that become invalid after a language change.
     * Also handles Machoke edition forcing and Shadowless auto-forcing.
     */
    private fun recomputeVariantFlags(language: Language) {
        val card = _uiState.value.card ?: return
        val region = _uiState.value.set?.region ?: Region.WESTERN
        val mode = CollectionMode(
            nerdModeEnabled = _uiState.value.nerdModeEnabled
        )

        val variants = ExistenceRulesEngine.allowedVariants(
            cardId = card.cardId,
            setId = card.setId,
            region = region,
            language = language,
            mode = mode
        )

        val shadowlessAvailable = ExistenceRulesEngine.isShadowlessAvailable(card.setId, language)
        val noRarityAvailable = variants.any { it.id == CardVariant.NO_RARITY.id }

        // Auto-reset form fields that became invalid
        val form = _formState.value
        var updatedForm = form
        var wasReset = false

        // Force edition if card requires it (e.g. Machamp = always 1st Ed)
        val forcedEdition = ExistenceRulesEngine.isEditionForced(card.cardId, card.setId)
        if (forcedEdition != null && form.edition != forcedEdition) {
            updatedForm = updatedForm.copy(edition = forcedEdition)
            wasReset = true
        }

        // Compute shadowless forcing based on current edition
        val currentEdition = updatedForm.edition
        val shadowlessForced = ExistenceRulesEngine.isShadowlessForced(
            card.cardId, card.setId, language, currentEdition
        )

        // Auto-set/clear Shadowless
        val newShadowless = when {
            shadowlessForced -> true
            !shadowlessAvailable -> false
            else -> updatedForm.isShadowless
        }
        if (newShadowless != updatedForm.isShadowless) {
            updatedForm = updatedForm.copy(isShadowless = newShadowless)
            wasReset = true
        }

        // If isNoRarity flag was set but No Rarity is no longer available, clear it
        if (form.isNoRarity && !noRarityAvailable) {
            updatedForm = updatedForm.copy(isNoRarity = false)
            wasReset = true
        }

        if (updatedForm !== form) {
            _formState.value = updatedForm
        }

        _uiState.value = _uiState.value.copy(
            isShadowlessEnabled = shadowlessAvailable,
            isShadowlessForced = shadowlessForced,
            isEditionForced = forcedEdition != null,
            isNoRarityEnabled = noRarityAvailable,
            variantResetMessage = if (wasReset) "Variant reset to default for this language" else null
        )
    }

    private fun resetForm() {
        _formState.value = OwnershipFormState()
    }
}
