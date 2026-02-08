package com.pokemonvintage.tracker.ui.screens.tradables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.pokemonvintage.tracker.domain.model.TradableCard
import com.pokemonvintage.tracker.domain.model.TradablesBySet
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.ui.components.SetLogo
import com.pokemonvintage.tracker.ui.screens.missing.SetWithMissingCount
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow
import com.pokemonvintage.tracker.ui.theme.ReplacementOrange
import com.pokemonvintage.tracker.util.CardImageResolver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradablesScreen(
    onBackClick: (() -> Unit)? = null,
    onMissingSetClick: ((String) -> Unit)? = null,
    bottomPadding: Dp = 0.dp,
    viewModel: TradablesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Trade",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = if (onBackClick != null) {
                    {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                } else {
                    {}
                },
                actions = {
                    if (uiState.selectedTab == TradeTab.TRADE) {
                        IconButton(onClick = { viewModel.toggleViewMode() }) {
                            Icon(
                                imageVector = if (uiState.isGridView) Icons.Default.List else Icons.Default.GridView,
                                contentDescription = if (uiState.isGridView) "List view" else "Grid view"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = PokemonYellow
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab row: Trade / Miss
            TabRow(
                selectedTabIndex = if (uiState.selectedTab == TradeTab.TRADE) 0 else 1,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = PokemonYellow,
                indicator = { tabPositions ->
                    SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[if (uiState.selectedTab == TradeTab.TRADE) 0 else 1]),
                        color = PokemonYellow
                    )
                }
            ) {
                Tab(
                    selected = uiState.selectedTab == TradeTab.TRADE,
                    onClick = { viewModel.onTabSelected(TradeTab.TRADE) },
                    text = {
                        Text(
                            text = if (uiState.totalTradableCount > 0) "Trade (${uiState.totalTradableCount})" else "Trade",
                            fontWeight = if (uiState.selectedTab == TradeTab.TRADE) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    selectedContentColor = PokemonYellow,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Tab(
                    selected = uiState.selectedTab == TradeTab.MISS,
                    onClick = { viewModel.onTabSelected(TradeTab.MISS) },
                    text = {
                        Text(
                            text = if (uiState.totalMissingCount > 0) "Miss (${uiState.totalMissingCount})" else "Miss",
                            fontWeight = if (uiState.selectedTab == TradeTab.MISS) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    selectedContentColor = PokemonYellow,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PokemonYellow)
                    }
                }
                uiState.selectedTab == TradeTab.TRADE -> {
                    TradeContent(
                        uiState = uiState,
                        bottomPadding = bottomPadding
                    )
                }
                uiState.selectedTab == TradeTab.MISS -> {
                    MissContent(
                        uiState = uiState,
                        onSetClick = onMissingSetClick,
                        bottomPadding = bottomPadding
                    )
                }
            }
        }
    }
}

@Composable
private fun TradeContent(
    uiState: TradablesUiState,
    bottomPadding: Dp
) {
    if (uiState.tradablesBySet.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "No Tradables",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "You don't have any surplus cards to trade",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else if (uiState.isGridView) {
        TradeGridContent(uiState = uiState, bottomPadding = bottomPadding)
    } else {
        TradeListContent(uiState = uiState, bottomPadding = bottomPadding)
    }
}

@Composable
private fun TradeListContent(
    uiState: TradablesUiState,
    bottomPadding: Dp
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = 16.dp + bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Summary card
        item {
            SummaryCard(
                totalKept = uiState.totalKeptCount,
                totalTradable = uiState.totalTradableCount
            )
        }

        // Cards grouped by set
        uiState.tradablesBySet.forEachIndexed { index, setGroup ->
            item(key = "header_${setGroup.setId}") {
                TradeSetHeader(
                    setGroup = setGroup,
                    isFirstSet = index == 0
                )
            }

            items(
                items = setGroup.tradableCards,
                key = { it.cardId }
            ) { card ->
                TradableCardItem(card = card)
            }
        }
    }
}

@Composable
private fun TradeGridContent(
    uiState: TradablesUiState,
    bottomPadding: Dp
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(
            start = 8.dp,
            end = 8.dp,
            top = 8.dp,
            bottom = 8.dp + bottomPadding
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Summary card - full width
        item(
            key = "summary",
            span = { GridItemSpan(maxLineSpan) }
        ) {
            SummaryCard(
                totalKept = uiState.totalKeptCount,
                totalTradable = uiState.totalTradableCount
            )
        }

        // Cards grouped by set
        uiState.tradablesBySet.forEachIndexed { index, setGroup ->
            item(
                key = "header_${setGroup.setId}",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                TradeSetHeader(
                    setGroup = setGroup,
                    isFirstSet = index == 0
                )
            }

            items(
                items = setGroup.tradableCards,
                key = { it.cardId }
            ) { card ->
                TradableGridItem(card = card)
            }
        }
    }
}

@Composable
private fun MissContent(
    uiState: TradablesUiState,
    onSetClick: ((String) -> Unit)?,
    bottomPadding: Dp
) {
    if (uiState.setsWithMissingCards.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Collection Complete!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = OwnedGreen
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "You have all the cards!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 16.dp + bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = uiState.setsWithMissingCards,
                key = { it.setId }
            ) { setWithMissing ->
                val onClick = remember(setWithMissing.setId) { { onSetClick?.invoke(setWithMissing.setId); Unit } }
                SetWithMissingRow(
                    setWithMissing = setWithMissing,
                    onClick = onClick
                )
            }
        }
    }
}

@Composable
private fun SetWithMissingRow(
    setWithMissing: SetWithMissingCount,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Set logo
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                SetLogo(
                    setId = setWithMissing.setId,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Set name
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = PokemonSet.formatDisplayName(setWithMissing.setId, setWithMissing.setName),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Missing count
            Text(
                text = "${setWithMissing.missingCount} missing",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = ReplacementOrange
            )

            Spacer(modifier = Modifier.width(4.dp))

            // Chevron indicator
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "View missing cards",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryCard(
    totalKept: Int,
    totalTradable: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$totalKept",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = OwnedGreen
                )
                Text(
                    text = "Cards Kept",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$totalTradable",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = PokemonYellow
                )
                Text(
                    text = "For Trade",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TradeSetHeader(
    setGroup: TradablesBySet,
    isFirstSet: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = if (isFirstSet) 8.dp else 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Set logo
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                SetLogo(
                    setId = setGroup.setId,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = PokemonSet.formatDisplayName(setGroup.setId, setGroup.setName),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = PokemonYellow,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${setGroup.totalTradableCount} tradable",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Subtle divider line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .height(1.dp)
                .background(PokemonYellow.copy(alpha = 0.3f))
        )
    }
}

@Composable
private fun TradableCardItem(card: TradableCard) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Card thumbnail
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val assetPath = remember(card.cardId, card.setId, card.sortKey) {
                    CardImageResolver.getAssetPath(card.cardId, card.setId, card.sortKey)
                }
                AsyncImage(
                    model = assetPath,
                    contentDescription = card.cardName,
                    placeholder = ColorPainter(Color.DarkGray),
                    error = ColorPainter(Color.DarkGray),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Card info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.cardName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "#${card.cardNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Tradable count
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${card.tradableCount}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PokemonYellow
                )
                Text(
                    text = "tradable",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TradableGridItem(card: TradableCard) {
    val context = LocalContext.current
    val assetPath = remember(card.cardId, card.setId, card.sortKey) {
        CardImageResolver.getAssetPath(card.cardId, card.setId, card.sortKey)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Card image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(5.dp))
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(assetPath)
                    .size(Size(150, 210))
                    .allowRgb565(true)
                    .memoryCacheKey("trade_grid_${card.cardId}")
                    .diskCacheKey("trade_grid_${card.cardId}")
                    .crossfade(false)
                    .build(),
                contentDescription = card.cardName,
                placeholder = ColorPainter(Color.DarkGray),
                error = ColorPainter(Color.DarkGray),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(5.dp)),
                contentScale = ContentScale.Crop
            )

            // Card number badge (top-left)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "#${card.cardNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            // Tradable count badge (top-right)
            if (card.tradableCount > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(PokemonYellow)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "x${card.tradableCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Card name
        Text(
            text = card.cardName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}
