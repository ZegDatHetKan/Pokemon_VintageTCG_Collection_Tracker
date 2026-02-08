@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pokemonvintage.tracker.ui.screens.carddetail

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow
import com.pokemonvintage.tracker.util.CardImageResolver

@Composable
fun CardDetailScreen(
    setId: String,
    cardId: String,
    onBackClick: () -> Unit,
    onDoubleTapToCardView: (String) -> Unit,
    viewModel: CardDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Create pager state when card IDs are loaded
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

    // Full screen image only - tap to go back, double-tap to navigate to Card View
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onBackClick() },
                    onDoubleTap = {
                        // Double-tap navigates to the normal Card View (CardPreviewScreen)
                        val currentCardId = uiState.cardIds.getOrNull(uiState.currentCardIndex)
                        if (currentCardId != null) {
                            onDoubleTapToCardView(currentCardId)
                        }
                    }
                )
            }
    ) {
        when {
            uiState.error != null -> {
                val errorText = uiState.error
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp)
                    )
                }
            }
            uiState.cardIds.isEmpty() -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = PokemonYellow
                )
            }
            else -> {
                // Card pager - full screen
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    CardPage(
                        cardId = uiState.cardIds.getOrNull(page),
                        card = if (page == uiState.currentCardIndex) uiState.card else null,
                        set = if (page == uiState.currentCardIndex) uiState.set else null,
                        isLoading = page == uiState.currentCardIndex && uiState.isLoading,
                        isOwned = uiState.ownedVariants.isNotEmpty()
                    )
                }
            }
        }
    }
}

@Composable
private fun CardPage(
    cardId: String?,
    card: com.pokemonvintage.tracker.domain.model.PokemonCard?,
    set: PokemonSet?,
    isLoading: Boolean,
    isOwned: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = PokemonYellow)
        } else if (card != null) {
            // Load max-quality image from local assets (no downsampling, full resolution)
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
                    .padding(8.dp),
                contentScale = ContentScale.Fit
            )

            // Metadata overlay at bottom (moved from top to avoid covering art)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pokemon name
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PokemonYellow,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Set name and card number
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${set?.displayName ?: ""} #${card.number}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }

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
                }

                // Ownership indicator inside the metadata box
                if (isOwned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(OwnedGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Owned",
                            modifier = Modifier.size(16.dp),
                            tint = Color.White
                        )
                    }
                }
            }
        } else if (cardId != null) {
            // Placeholder for cards not yet loaded
            Text(
                text = "Loading...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
