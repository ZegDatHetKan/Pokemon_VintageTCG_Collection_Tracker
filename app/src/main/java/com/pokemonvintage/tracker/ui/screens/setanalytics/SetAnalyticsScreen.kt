package com.pokemonvintage.tracker.ui.screens.setanalytics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pokemonvintage.tracker.domain.model.CardRarityCategory
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCollection
import com.pokemonvintage.tracker.domain.rules.ExistenceRulesEngine
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow
import com.pokemonvintage.tracker.ui.theme.ReplacementOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetAnalyticsScreen(
    setId: String,
    onBackClick: () -> Unit,
    onNavigateToHuntList: (setId: String) -> Unit = {},
    viewModel: SetAnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val addCollectionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editCollectionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // Compute available languages for this set from ExistenceRulesEngine
    val setAvailableLanguages = remember(uiState.setId, uiState.region) {
        ExistenceRulesEngine.allowedLanguagesForSet(uiState.setId, uiState.region)
            .sortedBy { it.ordinal }
    }

    // Add collection bottom sheet
    if (uiState.showAddCollection) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeAddCollectionSheet() },
            sheetState = addCollectionSheetState
        ) {
            AddCollectionSheet(
                availableLanguages = setAvailableLanguages,
                onConfirm = { name, languages, edition, minCondition, cardSubset ->
                    viewModel.addCollection(name, languages, edition, minCondition, cardSubset)
                },
                onDismiss = {
                    scope.launch { addCollectionSheetState.hide() }.invokeOnCompletion {
                        viewModel.closeAddCollectionSheet()
                    }
                }
            )
        }
    }

    // Edit collection bottom sheet
    val editingCollection = uiState.editingCollection
    if (editingCollection != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeEditCollectionSheet() },
            sheetState = editCollectionSheetState
        ) {
            EditCollectionSheet(
                collection = editingCollection,
                availableLanguages = setAvailableLanguages,
                onSave = { name, languages, edition, minCondition, cardSubset ->
                    viewModel.updateCollection(editingCollection.id, name, languages, edition, minCondition, cardSubset)
                },
                onDelete = if (!editingCollection.isDefault) {
                    { viewModel.deleteCollection(editingCollection.id) }
                } else null,
                onDismiss = {
                    scope.launch { editCollectionSheetState.hide() }.invokeOnCompletion {
                        viewModel.closeEditCollectionSheet()
                    }
                }
            )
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = PokemonYellow
                )
            )
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PokemonYellow)
                }
            }
            uiState.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Error: ${uiState.error}",
                        color = ReplacementOrange
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    item {
                        HeaderSection(uiState)
                    }

                    // Full Set Completion Section
                    item {
                        FullSetSection(uiState)
                    }

                    // Collections list
                    if (uiState.collections.isNotEmpty()) {
                        item {
                            Text(
                                text = "Collections",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PokemonYellow,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(
                            items = uiState.collections,
                            key = { it.id }
                        ) { collection ->
                            val progress = uiState.collectionProgressMap[collection.id]
                            CollectionRow(
                                collection = collection,
                                progress = progress,
                                onSettings = { viewModel.showEditCollectionSheet(collection) },
                                onDoubleTap = { onNavigateToHuntList(uiState.setId) }
                            )
                        }
                    }

                    // Add Collection button
                    item {
                        AddCollectionButton(onClick = { viewModel.showAddCollectionSheet() })
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderSection(uiState: SetAnalyticsUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = uiState.displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (uiState.isFullSetComplete) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = OwnedGreen
                    )
                }
            }
            if (uiState.isJapanese) {
                Text(
                    text = "Japanese Set",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FullSetSection(uiState: SetAnalyticsUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Full Set Completion",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "${uiState.effectiveOwnedCards}/${uiState.effectiveTotalCards}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { uiState.fullSetPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (uiState.isFullSetComplete) OwnedGreen else PokemonYellow,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${uiState.fullSetPercentage.toInt()}% complete",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.isFullSetComplete) OwnedGreen else PokemonYellow,
                        fontWeight = FontWeight.Medium
                    )
                    if (uiState.isFullSetComplete) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = OwnedGreen
                        )
                    }
                }
                Text(
                    text = "${uiState.effectiveTotalCards - uiState.effectiveOwnedCards} missing",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CollectionRow(
    collection: SetCollection,
    progress: CollectionProgress?,
    onSettings: () -> Unit,
    onDoubleTap: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() }
                )
            },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 10.dp, end = 12.dp)
        ) {
            // Top row: name + settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onSettings,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Collection settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Filter badges row
            Spacer(modifier = Modifier.height(4.dp))
            CollectionBadgeRow(collection)

            // Per-collection progress bar
            if (progress != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${progress.percentage.toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (progress.isComplete) OwnedGreen else PokemonYellow,
                            fontWeight = FontWeight.Medium
                        )
                        if (progress.isComplete) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "✓",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = OwnedGreen
                            )
                        }
                    }
                    Text(
                        text = "${progress.ownedCards}/${progress.totalCards}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.percentage / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (progress.isComplete) OwnedGreen else PokemonYellow,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CollectionBadgeRow(collection: SetCollection) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Language badges — hidden when "any" (no filter)
        if (!collection.isLanguageAny) {
            val langs = collection.languages.toList()
            if (langs.size <= 4) {
                langs.forEach { FilterBadge(it.code) }
            } else {
                langs.take(3).forEach { FilterBadge(it.code) }
                FilterBadge("+")
            }
        }

        // Edition badge — hidden when ANY (no filter)
        when (collection.edition) {
            ProgressEditionFilter.FIRST_EDITION -> FilterBadge("1ED")
            ProgressEditionFilter.UNLIMITED -> FilterBadge("UN")
            ProgressEditionFilter.ANY -> { /* no badge */ }
        }

        // Condition badge — hidden when "any" (no filter)
        if (!collection.isConditionAny && collection.minCondition != null) {
            FilterBadge(">${collection.minCondition.abbreviation}")
        }

        // Card subset badges
        if (!collection.isSubsetAll) {
            collection.cardSubset.forEach { FilterBadge(it.displayName) }
        }
    }
}

@Composable
private fun FilterBadge(text: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AddCollectionSheet(
    availableLanguages: List<Language>,
    onConfirm: (
        name: String,
        languages: Set<Language>,
        edition: ProgressEditionFilter,
        minCondition: Condition?,
        cardSubset: Set<CardRarityCategory>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedLanguages by remember { mutableStateOf(emptySet<Language>()) }
    var selectedEdition by remember { mutableStateOf(ProgressEditionFilter.ANY) }
    var selectedCondition by remember { mutableStateOf<Condition?>(null) }
    var selectedSubset by remember { mutableStateOf(emptySet<CardRarityCategory>()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Add Collection",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PokemonYellow,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Name field
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Collection Name") },
            placeholder = { Text("e.g. English 1st Edition") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PokemonYellow,
                focusedLabelColor = PokemonYellow,
                cursorColor = PokemonYellow
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Languages multi-select
        Text(
            text = "Languages",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = if (selectedLanguages.isEmpty()) "Any (no filter)" else "${selectedLanguages.size} selected",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        MultiSelectChipRow(
            options = availableLanguages.map { it to it.code },
            selected = selectedLanguages,
            onToggle = { lang ->
                selectedLanguages = if (lang in selectedLanguages) {
                    selectedLanguages - lang
                } else {
                    selectedLanguages + lang
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Edition selector
        Text(
            text = "Edition",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        EditCollectionEditionSelector(
            selected = selectedEdition,
            onSelect = { selectedEdition = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Minimum condition selector
        Text(
            text = "Minimum Condition",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        AddCollectionConditionSelector(
            selected = selectedCondition,
            onSelect = { selectedCondition = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Card subset multi-select
        Text(
            text = "Card Subset",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = if (selectedSubset.isEmpty()) "All cards" else "${selectedSubset.size} selected",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        MultiSelectChipRow(
            options = CardRarityCategory.entries.map { it to it.displayName },
            selected = selectedSubset,
            onToggle = { rarity ->
                selectedSubset = if (rarity in selectedSubset) {
                    selectedSubset - rarity
                } else {
                    selectedSubset + rarity
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Confirm button
        Button(
            onClick = {
                onConfirm(name, selectedLanguages, selectedEdition, selectedCondition, selectedSubset)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = PokemonYellow),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Create Collection",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun <T> MultiSelectChipRow(
    options: List<Pair<T, String>>,
    selected: Set<T>,
    onToggle: (T) -> Unit
) {
    // Render in rows of 4
    options.chunked(4).forEach { chunk ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            chunk.forEach { (value, label) ->
                val isSelected = value in selected
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onToggle(value) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            PokemonYellow.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = PokemonYellow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) PokemonYellow else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            // Fill remaining space if chunk has fewer than 4 items
            repeat(4 - chunk.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AddCollectionConditionSelector(
    selected: Condition?,
    onSelect: (Condition?) -> Unit
) {
    val topRow: List<Pair<Condition, String>> = listOf(
        Condition.MINT to Condition.MINT.abbreviation,
        Condition.NEAR_MINT to Condition.NEAR_MINT.abbreviation,
        Condition.LIGHT_PLAYED to Condition.LIGHT_PLAYED.abbreviation
    )
    val bottomRow: List<Pair<Condition, String>> = listOf(
        Condition.MODERATE_PLAYED to Condition.MODERATE_PLAYED.abbreviation,
        Condition.HEAVY_PLAYED to Condition.HEAVY_PLAYED.abbreviation,
        Condition.DAMAGED to Condition.DAMAGED.abbreviation
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            topRow.forEach { (value, label) ->
                ConditionChip(
                    label = label,
                    isSelected = selected == value,
                    onClick = {
                        // Toggle: clicking selected option deselects to null (any/no filter)
                        if (selected == value) onSelect(null) else onSelect(value)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            bottomRow.forEach { (value, label) ->
                ConditionChip(
                    label = label,
                    isSelected = selected == value,
                    onClick = {
                        // Toggle: clicking selected option deselects to null (any/no filter)
                        if (selected == value) onSelect(null) else onSelect(value)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AddCollectionButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = PokemonYellow
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = "Add collection",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EditCollectionSheet(
    collection: SetCollection,
    availableLanguages: List<Language>,
    onSave: (
        name: String,
        languages: Set<Language>,
        edition: ProgressEditionFilter,
        minCondition: Condition?,
        cardSubset: Set<CardRarityCategory>
    ) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(collection.name) }
    var selectedLanguages by remember { mutableStateOf(collection.languages) }
    var selectedEdition by remember { mutableStateOf(collection.edition) }
    var selectedCondition by remember { mutableStateOf(collection.minCondition) }
    var selectedSubset by remember { mutableStateOf(collection.cardSubset) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Edit Collection",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PokemonYellow,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Name field
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Collection Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PokemonYellow,
                focusedLabelColor = PokemonYellow,
                cursorColor = PokemonYellow
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Languages multi-select
        Text(
            text = "Languages",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = if (selectedLanguages.isEmpty()) "Any (no filter)" else "${selectedLanguages.size} selected",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        MultiSelectChipRow(
            options = availableLanguages.map { it to it.code },
            selected = selectedLanguages,
            onToggle = { lang ->
                selectedLanguages = if (lang in selectedLanguages) {
                    selectedLanguages - lang
                } else {
                    selectedLanguages + lang
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Edition selector
        Text(
            text = "Edition",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        EditCollectionEditionSelector(
            selected = selectedEdition,
            onSelect = { selectedEdition = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Minimum condition selector
        Text(
            text = "Minimum Condition",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        AddCollectionConditionSelector(
            selected = selectedCondition,
            onSelect = { selectedCondition = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Card subset multi-select
        Text(
            text = "Card Subset",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = if (selectedSubset.isEmpty()) "All cards" else "${selectedSubset.size} selected",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        MultiSelectChipRow(
            options = CardRarityCategory.entries.map { it to it.displayName },
            selected = selectedSubset,
            onToggle = { rarity ->
                selectedSubset = if (rarity in selectedSubset) {
                    selectedSubset - rarity
                } else {
                    selectedSubset + rarity
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Save button
        Button(
            onClick = {
                onSave(name, selectedLanguages, selectedEdition, selectedCondition, selectedSubset)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = PokemonYellow),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Save Changes",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Delete button (only for non-default collections)
        if (onDelete != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDelete() }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Delete Collection",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ReplacementOrange,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun EditCollectionEditionSelector(
    selected: ProgressEditionFilter,
    onSelect: (ProgressEditionFilter) -> Unit
) {
    val options = listOf(
        ProgressEditionFilter.FIRST_EDITION to "1st Ed",
        ProgressEditionFilter.UNLIMITED to "Unlimited"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        // Toggle: clicking selected option deselects to ANY (no filter)
                        if (isSelected) onSelect(ProgressEditionFilter.ANY) else onSelect(value)
                    },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        PokemonYellow.copy(alpha = 0.2f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = PokemonYellow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) PokemonYellow else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ConditionChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                PokemonYellow.copy(alpha = 0.2f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = PokemonYellow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) PokemonYellow else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

