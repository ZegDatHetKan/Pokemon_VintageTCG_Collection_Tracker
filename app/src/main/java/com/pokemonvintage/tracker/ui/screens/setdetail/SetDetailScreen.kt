package com.pokemonvintage.tracker.ui.screens.setdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pokemonvintage.tracker.domain.model.Region
import com.pokemonvintage.tracker.domain.rules.ExistenceRulesEngine
import com.pokemonvintage.tracker.ui.theme.PokemonYellow
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetDetailScreen(
    setId: String,
    onBackClick: () -> Unit,
    onCardClick: (String) -> Unit,
    onCardLongPress: (String) -> Unit,
    viewModel: SetDetailViewModel = hiltViewModel()
) {
    // Collect state ONCE at screen level - not inside items
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uiCards by viewModel.uiCards.collectAsStateWithLifecycle()
    val ownedById by viewModel.ownedById.collectAsStateWithLifecycle()

    var isSearchActive by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Bulk add modal state
    val bulkAddSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Show snackbar when bulk add completes
    LaunchedEffect(uiState.bulkAddResult) {
        uiState.bulkAddResult?.let { result ->
            snackbarHostState.showSnackbar(result.message)
            viewModel.clearBulkAddResult()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { isSearchActive = !isSearchActive }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    }
                    IconButton(onClick = { viewModel.toggleViewMode() }) {
                        Icon(
                            imageVector = if (uiState.isGridView) Icons.Default.List else Icons.Default.GridView,
                            contentDescription = if (uiState.isGridView) "List view" else "Grid view"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = PokemonYellow
                )
            )
        },
        floatingActionButton = {
            if (!uiState.isLoading) {
                FloatingActionButton(
                    onClick = { viewModel.showBulkAddModal() },
                    containerColor = PokemonYellow
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Bulk Add",
                        tint = MaterialTheme.colorScheme.background
                    )
                }
            }
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search bar
            if (isSearchActive) {
                SearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = { viewModel.onSearchQueryChange(it) },
                    onSearch = { },
                    active = false,
                    onActiveChange = { },
                    placeholder = { Text("Search cards...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = SearchBarDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) { }
            }

            // Cards content
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.error != null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = uiState.error ?: "Unknown error",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { viewModel.retry() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PokemonYellow
                                )
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                    uiState.isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = PokemonYellow
                        )
                    }
                    uiCards.isEmpty() && !uiState.isLoading -> {
                        Text(
                            text = if (uiState.searchQuery.isNotEmpty()) "No cards found" else "No cards",
                            modifier = Modifier.align(Alignment.Center),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        if (uiState.isGridView) {
                            CardGrid(
                                cards = uiCards,
                                ownedById = ownedById,
                                onCardClick = onCardClick,
                                onCardDoubleTap = { viewModel.quickAddCard(it) },
                                onCardLongPress = onCardLongPress
                            )
                        } else {
                            CardList(
                                cards = uiCards,
                                ownedById = ownedById,
                                onCardClick = onCardClick,
                                onCardDoubleTap = { viewModel.quickAddCard(it) },
                                onCardLongPress = onCardLongPress
                            )
                        }
                    }
                }
            }
        }
    }

    // Bulk Add Modal
    if (uiState.showBulkAddModal) {
        // Filter language lists by what's actually valid for this set
        val currentSetId = uiState.cardSet?.setId ?: ""
        val currentRegion = uiState.cardSet?.region ?: Region.WESTERN
        val allowedLanguages = remember(currentSetId, currentRegion) {
            ExistenceRulesEngine.allowedLanguagesForSet(currentSetId, currentRegion)
        }
        val filteredPreferred = uiState.preferredLanguages.filter { it in allowedLanguages }
        val filteredOther = uiState.otherEnabledLanguages.filter { it in allowedLanguages }

        BulkAddModal(
            sheetState = bulkAddSheetState,
            formState = uiState.bulkAddFormState,
            isJapanese = uiState.isJapanese,
            isShadowlessSet = uiState.isShadowlessSet,
            preferredLanguages = filteredPreferred,
            otherEnabledLanguages = filteredOther,
            onDismiss = { viewModel.dismissBulkAddModal() },
            onActionChange = { viewModel.onBulkAddActionChange(it) },
            onLanguageChange = { viewModel.onBulkAddLanguageChange(it) },
            onFirstEditionChange = { viewModel.onBulkAddFirstEditionChange(it) },
            onConditionChange = { viewModel.onBulkAddConditionChange(it) },
            onExceptNumbersChange = { viewModel.onBulkAddExceptNumbersChange(it) },
            onAddClick = { viewModel.executeBulkAdd() }
        )
    }
}

@Composable
private fun CardGrid(
    cards: ImmutableList<UiCard>,
    ownedById: Map<String, OwnedState>,
    onCardClick: (String) -> Unit,
    onCardDoubleTap: (String) -> Unit,
    onCardLongPress: (String) -> Unit
) {
    val hasYearData = remember(cards) { cards.any { it.year != null } }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (hasYearData) {
            val groupedByYear = cards.groupBy { it.year ?: 0 }
            groupedByYear.forEach { (year, yearCards) ->
                item(
                    key = "year_header_$year",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    YearHeader(year = year)
                }
                items(
                    items = yearCards,
                    key = { it.cardId }
                ) { card ->
                    val owned = ownedById[card.cardId]
                    val onClick = remember(card.cardId) { { onCardClick(card.cardId) } }
                    val onDoubleTap = remember(card.cardId) { { onCardDoubleTap(card.cardId) } }
                    val onLongPress = remember(card.cardId) { { onCardLongPress(card.cardId) } }
                    UiCardGridItem(
                        cardId = card.cardId,
                        number = card.number,
                        name = card.name,
                        thumbAssetPath = card.thumbAssetPath,
                        ownedCount = owned?.count ?: 0,
                        hasDamaged = owned?.hasDamaged ?: false,
                        onClick = onClick,
                        onDoubleTap = onDoubleTap,
                        onLongPress = onLongPress
                    )
                }
            }
        } else {
            items(
                items = cards,
                key = { it.cardId }
            ) { card ->
                val owned = ownedById[card.cardId]
                val onClick = remember(card.cardId) { { onCardClick(card.cardId) } }
                val onDoubleTap = remember(card.cardId) { { onCardDoubleTap(card.cardId) } }
                val onLongPress = remember(card.cardId) { { onCardLongPress(card.cardId) } }
                UiCardGridItem(
                    cardId = card.cardId,
                    number = card.number,
                    name = card.name,
                    thumbAssetPath = card.thumbAssetPath,
                    ownedCount = owned?.count ?: 0,
                    hasDamaged = owned?.hasDamaged ?: false,
                    onClick = onClick,
                    onDoubleTap = onDoubleTap,
                    onLongPress = onLongPress
                )
            }
        }
    }
}

@Composable
private fun CardList(
    cards: ImmutableList<UiCard>,
    ownedById: Map<String, OwnedState>,
    onCardClick: (String) -> Unit,
    onCardDoubleTap: (String) -> Unit,
    onCardLongPress: (String) -> Unit
) {
    val hasYearData = remember(cards) { cards.any { it.year != null } }

    LazyColumn(
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (hasYearData) {
            val groupedByYear = cards.groupBy { it.year ?: 0 }
            groupedByYear.forEach { (year, yearCards) ->
                item(key = "year_header_$year") {
                    YearHeader(year = year)
                }
                items(
                    items = yearCards,
                    key = { it.cardId }
                ) { card ->
                    val owned = ownedById[card.cardId]
                    val onClick = remember(card.cardId) { { onCardClick(card.cardId) } }
                    val onDoubleTap = remember(card.cardId) { { onCardDoubleTap(card.cardId) } }
                    val onLongPress = remember(card.cardId) { { onCardLongPress(card.cardId) } }
                    UiCardListItem(
                        cardId = card.cardId,
                        number = card.number,
                        name = card.name,
                        thumbAssetPath = card.thumbAssetPath,
                        ownedCount = owned?.count ?: 0,
                        hasDamaged = owned?.hasDamaged ?: false,
                        onClick = onClick,
                        onDoubleTap = onDoubleTap,
                        onLongPress = onLongPress
                    )
                }
            }
        } else {
            items(
                items = cards,
                key = { it.cardId }
            ) { card ->
                val owned = ownedById[card.cardId]
                val onClick = remember(card.cardId) { { onCardClick(card.cardId) } }
                val onDoubleTap = remember(card.cardId) { { onCardDoubleTap(card.cardId) } }
                val onLongPress = remember(card.cardId) { { onCardLongPress(card.cardId) } }
                UiCardListItem(
                    cardId = card.cardId,
                    number = card.number,
                    name = card.name,
                    thumbAssetPath = card.thumbAssetPath,
                    ownedCount = owned?.count ?: 0,
                    hasDamaged = owned?.hasDamaged ?: false,
                    onClick = onClick,
                    onDoubleTap = onDoubleTap,
                    onLongPress = onLongPress
                )
            }
        }
    }
}

@Composable
private fun YearHeader(year: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PokemonYellow,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
