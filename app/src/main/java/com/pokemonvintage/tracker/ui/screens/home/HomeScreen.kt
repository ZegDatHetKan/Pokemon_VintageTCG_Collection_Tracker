package com.pokemonvintage.tracker.ui.screens.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onSetClick: (String) -> Unit,
    onPromosExtrasClick: () -> Unit,
    onJpPromosExtrasClick: () -> Unit,
    bottomPadding: Dp = 0.dp,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Calculate available pages based on region visibility
    val availablePages = listOfNotNull(
        if (uiState.showWesternSets) 0 else null,
        if (uiState.showJapaneseSets) 1 else null
    )
    val pageCount = availablePages.size

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pageCount.coerceAtLeast(1) }
    )

    // Persist page selection when user swipes
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            viewModel.onPageChanged(page)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pokemon Vintage Tracker",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = PokemonYellow
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = PokemonYellow
                    )
                }
                uiState.error != null -> {
                    Text(
                        text = "Error: ${uiState.error}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Page indicator with titles (only show if both regions are visible)
                        if (uiState.showWesternSets && uiState.showJapaneseSets) {
                            PageIndicator(
                                currentPage = pagerState.currentPage,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }

                        // Swipeable pager for sets
                        if (pageCount > 0) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { pageIndex ->
                                val actualPage = availablePages.getOrNull(pageIndex) ?: 0
                                val sets = if (actualPage == 0) uiState.westernSets else uiState.japaneseSets
                                val showPromos = actualPage == 0 && uiState.showWesternSets
                                val showJpPromos = actualPage == 1 && uiState.showJapaneseSets
                                SetGridPage(
                                    sets = sets,
                                    onSetClick = onSetClick,
                                    showPromosExtras = showPromos || showJpPromos,
                                    onPromosExtrasClick = if (showJpPromos) onJpPromosExtrasClick else onPromosExtrasClick,
                                    promosOwnedCards = if (showJpPromos) uiState.jpPromosOwnedCards else uiState.promosOwnedCards,
                                    promosTotalCards = if (showJpPromos) uiState.jpPromosTotalCards else uiState.promosTotalCards,
                                    promosCompletionPercentage = if (showJpPromos) uiState.jpPromosCompletionPercentage else uiState.promosCompletionPercentage,
                                    bottomPadding = bottomPadding
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageIndicator(
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Western indicator
        Text(
            text = "Western",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (currentPage == 0) FontWeight.Bold else FontWeight.Normal,
            color = if (currentPage == 0) PokemonYellow else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Dot indicators
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { index ->
                Surface(
                    modifier = Modifier
                        .size(if (currentPage == index) 10.dp else 8.dp)
                        .clip(CircleShape),
                    color = if (currentPage == index) PokemonYellow else MaterialTheme.colorScheme.surfaceVariant
                ) {}
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Japanese indicator
        Text(
            text = "Japanese",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (currentPage == 1) FontWeight.Bold else FontWeight.Normal,
            color = if (currentPage == 1) PokemonYellow else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SetGridPage(
    sets: List<PokemonSet>,
    onSetClick: (String) -> Unit,
    showPromosExtras: Boolean = false,
    onPromosExtrasClick: () -> Unit = {},
    promosOwnedCards: Int = 0,
    promosTotalCards: Int = 0,
    promosCompletionPercentage: Float = 0f,
    bottomPadding: Dp = 0.dp
) {
    if (sets.isEmpty() && !showPromosExtras) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No sets found",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Pull to refresh or check your connection",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        // Fixed grid that fills available space without vertical scrolling
        // Using a fixed number of columns (4) and rows calculated to fit all sets
        // Add +1 for Promos & Extras tile if showing
        val totalItems = sets.size + if (showPromosExtras) 1 else 0
        val columns = 4
        val rows = (totalItems + columns - 1) / columns // Ceiling division

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (col in 0 until columns) {
                        val index = row * columns + col
                        when {
                            // First, show regular sets
                            index < sets.size -> {
                                val set = sets[index]
                                key(set.setId) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(4.dp)
                                    ) {
                                        SetCard(
                                            set = set,
                                            onClick = { onSetClick(set.setId) }
                                        )
                                    }
                                }
                            }
                            // Then show Promos & Extras tile at the end
                            showPromosExtras && index == sets.size -> {
                                key("promos_extras") {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(4.dp)
                                    ) {
                                        PromosExtrasCard(
                                            onClick = onPromosExtrasClick,
                                            ownedCards = promosOwnedCards,
                                            totalCards = promosTotalCards,
                                            completionPercentage = promosCompletionPercentage
                                        )
                                    }
                                }
                            }
                            else -> {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromosExtrasCard(
    onClick: () -> Unit,
    ownedCards: Int = 0,
    totalCards: Int = 0,
    completionPercentage: Float = 0f,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Placeholder icon instead of logo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.5f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Promos & Extras",
                    tint = PokemonYellow,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Promos & Extras",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "$ownedCards/$totalCards",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { completionPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (completionPercentage >= 100f) OwnedGreen else PokemonYellow,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${completionPercentage.toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (completionPercentage >= 100f) OwnedGreen else PokemonYellow,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
