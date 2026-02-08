@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pokemonvintage.tracker.ui.screens.cardpreview

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.OwnedCard
import com.pokemonvintage.tracker.domain.model.PokemonCard
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.ui.screens.carddetail.AddCardModal
import com.pokemonvintage.tracker.ui.screens.carddetail.EditCardModal
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow
import com.pokemonvintage.tracker.util.CardImageResolver

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CardPreviewScreen(
    setId: String,
    cardId: String,
    onBackClick: () -> Unit,
    onCardLongPress: (String) -> Unit,
    viewModel: CardPreviewViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snackbarHostState = remember { SnackbarHostState() }

    // Show info message when variant is auto-reset due to language change
    LaunchedEffect(uiState.variantResetMessage) {
        uiState.variantResetMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearVariantResetMessage()
        }
    }

    // Create pager state for swiping between cards
    val pagerState = rememberPagerState(
        initialPage = uiState.currentCardIndex,
        pageCount = { uiState.cardIds.size.coerceAtLeast(1) }
    )

    // Sync pager with ViewModel
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            viewModel.onPageChanged(page)
        }
    }

    // Jump to card when cardIds are first loaded
    LaunchedEffect(uiState.cardIds, uiState.currentCardIndex) {
        if (uiState.cardIds.isNotEmpty() && pagerState.currentPage != uiState.currentCardIndex) {
            pagerState.scrollToPage(uiState.currentCardIndex)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.cardIds.isEmpty() -> {
                    CircularProgressIndicator(color = PokemonYellow)
                }
                else -> {
                    // HorizontalPager for swiping between cards
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        CardPreviewPage(
                            cardId = uiState.cardIds.getOrNull(page),
                            card = if (page == uiState.currentCardIndex) uiState.card else null,
                            set = if (page == uiState.currentCardIndex) uiState.set else null,
                            isLoading = page == uiState.currentCardIndex && uiState.isLoading,
                            ownedCards = if (page == uiState.currentCardIndex) uiState.ownedCards else emptyList(),
                            isJapanese = uiState.isJapanese,
                            onLongPress = { uiState.cardIds.getOrNull(page)?.let { onCardLongPress(it) } },
                            onOwnedCardClick = { viewModel.showEditCardModal(it) },
                            onAddCardClick = { viewModel.showAddCardModal() }
                        )
                    }
                }
            }
        }
    }

    // Filter language lists by what's actually valid for this card
    val filteredPreferredLanguages = uiState.preferredLanguages.filter { it in uiState.allowedLanguages }
    val filteredOtherEnabledLanguages = uiState.otherEnabledLanguages.filter { it in uiState.allowedLanguages }

    // Add Card Modal
    if (uiState.showAddCardModal) {
        AddCardModal(
            sheetState = addSheetState,
            formState = formState,
            isJapanese = uiState.isJapanese,
            isShadowlessEnabled = uiState.isShadowlessEnabled,
            isShadowlessForced = uiState.isShadowlessForced,
            isEditionForced = uiState.isEditionForced,
            isNoRarityEnabled = uiState.isNoRarityEnabled,
            preferredLanguages = filteredPreferredLanguages,
            otherEnabledLanguages = filteredOtherEnabledLanguages,
            onDismiss = { viewModel.hideAddCardModal() },
            onLanguageChange = { viewModel.updateLanguage(it) },
            onEditionChange = { viewModel.updateEdition(it) },
            onConditionChange = { viewModel.updateCondition(it) },
            onCountChange = { viewModel.updateCount(it) },
            onShadowlessChange = { viewModel.updateShadowless(it) },
            onNoRarityChange = { viewModel.updateNoRarity(it) },
            onGradedChange = { viewModel.updateGraded(it) },
            onGradingCompanyChange = { viewModel.updateGradingCompany(it) },
            onGradeChange = { viewModel.updateGrade(it) },
            onAddClick = { viewModel.addToCollection() }
        )
    }

    // Edit Card Modal
    if (uiState.showEditCardModal) {
        EditCardModal(
            sheetState = editSheetState,
            formState = formState,
            isJapanese = uiState.isJapanese,
            isShadowlessEnabled = uiState.isShadowlessEnabled,
            isShadowlessForced = uiState.isShadowlessForced,
            isEditionForced = uiState.isEditionForced,
            isNoRarityEnabled = uiState.isNoRarityEnabled,
            preferredLanguages = filteredPreferredLanguages,
            otherEnabledLanguages = filteredOtherEnabledLanguages,
            onDismiss = { viewModel.hideEditCardModal() },
            onLanguageChange = { viewModel.updateLanguage(it) },
            onEditionChange = { viewModel.updateEdition(it) },
            onConditionChange = { viewModel.updateCondition(it) },
            onCountChange = { viewModel.updateCount(it) },
            onShadowlessChange = { viewModel.updateShadowless(it) },
            onNoRarityChange = { viewModel.updateNoRarity(it) },
            onGradedChange = { viewModel.updateGraded(it) },
            onGradingCompanyChange = { viewModel.updateGradingCompany(it) },
            onGradeChange = { viewModel.updateGrade(it) },
            onSaveClick = { viewModel.saveEditedCard() },
            onDeleteClick = { viewModel.deleteOwnedCard() }
        )
    }
}

@Composable
private fun CardPreviewPage(
    cardId: String?,
    card: PokemonCard?,
    set: PokemonSet?,
    isLoading: Boolean,
    ownedCards: List<OwnedCard>,
    isJapanese: Boolean,
    onLongPress: () -> Unit,
    onOwnedCardClick: (OwnedCard) -> Unit,
    onAddCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(cardId) {
                detectTapGestures(
                    onLongPress = { onLongPress() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(color = PokemonYellow)
            }
            card != null -> {
                // Card image - Full-screen detail view with highest quality
                val context = LocalContext.current
                val assetPath = CardImageResolver.getAssetPath(card.cardId, card.setId, card.sortKey)

                // Build high-quality image request: no downsampling, full resolution
                val imageRequest = ImageRequest.Builder(context)
                    .data(assetPath)
                    .size(Size.ORIGINAL) // Load full resolution, no downsampling
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.DISABLED) // Local assets don't need disk cache
                    .crossfade(true)
                    .build()

                AsyncImage(
                    model = imageRequest,
                    contentDescription = card.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 48.dp, vertical = 24.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )

                // Metadata overlay at top
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Card name
                        Text(
                            text = card.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PokemonYellow,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Card number
                        Text(
                            text = "#${card.number}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        // Rarity if available
                        if (!card.rarity.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = card.rarity,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Distribution context for promo cards
                        if (!card.promotion.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = card.promotion,
                                style = MaterialTheme.typography.bodySmall,
                                color = PokemonYellow.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Extended description for promo cards
                        if (!card.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = card.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Bottom section with action buttons and owned cards
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Owned cards list - clickable to edit
                    if (ownedCards.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ownedCards.forEach { ownedCard ->
                                OwnedCardChip(
                                    ownedCard = ownedCard,
                                    isJapanese = isJapanese,
                                    onClick = { onOwnedCardClick(ownedCard) }
                                )
                            }
                        }
                    }

                    // Action buttons row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // "Add Card" button - always visible
                        Button(
                            onClick = onAddCardClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PokemonYellow,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "Add Card",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            cardId != null -> {
                // Placeholder for cards not yet loaded
                Text(
                    text = "Loading...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                Text(
                    text = "Card not found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OwnedCardChip(
    ownedCard: OwnedCard,
    isJapanese: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipColor = if (ownedCard.isLegacyInvalid) {
        Color(0xFFFF9800).copy(alpha = 0.9f) // Amber/warning for legacy
    } else {
        OwnedGreen.copy(alpha = 0.9f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = chipColor
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Format: "ENG 1ED" or "ITA" (UNL implicit) or "(JP)" for Japanese
                val displayText = buildString {
                    if (ownedCard.isLegacyInvalid) {
                        append("(Legacy) ")
                    }
                    if (isJapanese) {
                        append("(JP)")
                    } else {
                        append(ownedCard.language.code)
                        if (ownedCard.edition == Edition.FIRST_EDITION) {
                            append(" 1ED")
                        }
                        if (ownedCard.isShadowless) {
                            append(" Shadowless")
                        }
                        // UNL is implicit - nothing appended
                    }
                    append(" • ")
                    append(ownedCard.condition.abbreviation)
                    if (ownedCard.count > 1) {
                        append(" x${ownedCard.count}")
                    }
                    if (ownedCard.isGraded && ownedCard.grade != null) {
                        append(" • Graded ${ownedCard.grade.toInt()}")
                    }
                }
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit",
                modifier = Modifier.size(16.dp),
                tint = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}
