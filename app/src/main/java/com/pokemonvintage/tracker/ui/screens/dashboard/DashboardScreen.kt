package com.pokemonvintage.tracker.ui.screens.dashboard

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pokemonvintage.tracker.domain.model.CollectionProgressSettings
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.SetCompletionSummary
import com.pokemonvintage.tracker.ui.components.SetLogo
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow
import com.pokemonvintage.tracker.ui.theme.ReplacementOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onCardClick: (setId: String, cardId: String) -> Unit,
    onMissingCardsClick: () -> Unit = {},
    onTradablesClick: () -> Unit = {},
    onSetAnalyticsClick: (setId: String) -> Unit = {},
    bottomPadding: Dp = 0.dp,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    // Options bottom sheet
    if (uiState.showProgressOptionsMenu) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeProgressOptionsMenu() },
            sheetState = sheetState
        ) {
            CollectionProgressOptionsSheet(
                settings = uiState.progressSettings,
                allSets = uiState.sets,
                onLanguageAny = { viewModel.setLanguageAny() },
                onLanguageToggle = { viewModel.toggleLanguageSelection(it) },
                onEditionChange = { viewModel.setGlobalEdition(it) },
                onToggleSetVisibility = { viewModel.toggleSetVisibility(it) },
                onShowWesternSetsChange = { viewModel.setShowWesternSets(it) },
                onShowJapaneseSetsChange = { viewModel.setShowJapaneseSets(it) },
                onMinimumConditionChange = { viewModel.setMinimumCondition(it) },
                onShowTotalProgressBarChange = { viewModel.setShowTotalProgressBar(it) },
                onConfirm = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        viewModel.applySettingsAndRefresh()
                    }
                },
                onDismiss = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        viewModel.closeProgressOptionsMenu()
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
                        text = "Dashboard",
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
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 16.dp + bottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // SECTION A: PROGRESS (Quick Stats)
                    item(key = "section_progress") { SectionHeader("Progress") }

                    // Quick Stats Row
                    item(key = "quick_stats") {
                        QuickStatsRow(
                            totalOwned = uiState.aggregatedOwnedCards ?: uiState.totalUniqueCards,
                            totalPossible = uiState.aggregatedTotalCards ?: uiState.totalCardsInAllSets,
                            completedSets = uiState.completedSets.size,
                            totalSets = uiState.sets.size
                        )
                    }

                    // Total Collection Progress Bar
                    if (uiState.progressSettings.showTotalProgressBar) {
                        item(key = "total_progress_bar") {
                            val totalOwned = uiState.aggregatedOwnedCards ?: uiState.totalUniqueCards
                            val totalPossible = uiState.aggregatedTotalCards ?: uiState.totalCardsInAllSets
                            TotalCollectionProgressBar(
                                ownedCards = totalOwned,
                                totalCards = totalPossible
                            )
                        }
                    }

                    // SECTION B: COLLECTION PROGRESS (merged In Progress + Set Completion)
                    if (uiState.setCompletionSummaries.isNotEmpty()) {
                        item(key = "section_collection_progress") {
                            SectionHeaderWithOptions(
                                title = "Collection Progress",
                                onOptionsClick = { viewModel.toggleProgressOptionsMenu() }
                            )
                        }

                        items(
                            items = uiState.setCompletionSummaries,
                            key = { summary -> "collection_${summary.setId}" }
                        ) { summary ->
                            val onClick = remember(summary.setId) { { onSetAnalyticsClick(summary.setId) } }
                            SetCompletionSummaryCard(
                                summary = summary,
                                onClick = onClick
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = PokemonYellow,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun SectionHeaderWithOptions(
    title: String,
    onOptionsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PokemonYellow,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        IconButton(
            onClick = onOptionsClick,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Options",
                tint = PokemonYellow,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun QuickStatsRow(
    totalOwned: Int,
    totalPossible: Int,
    completedSets: Int,
    totalSets: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cards owned stat
        QuickStatCard(
            label = "Cards",
            value = "$totalOwned/$totalPossible",
            modifier = Modifier.weight(1f)
        )
        // Sets completed stat
        QuickStatCard(
            label = "Sets Complete",
            value = "$completedSets/$totalSets",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OwnedGreen
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TotalCollectionProgressBar(
    ownedCards: Int,
    totalCards: Int
) {
    val percentage = if (totalCards > 0) {
        minOf((ownedCards.toFloat() / totalCards) * 100f, 100f)
    } else 0f
    val isComplete = ownedCards >= totalCards && totalCards > 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Collection",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${percentage.toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isComplete) OwnedGreen else PokemonYellow
                )
            }
            LinearProgressIndicator(
                progress = { percentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (isComplete) OwnedGreen else PokemonYellow,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun SetCompletionSummaryCard(
    summary: SetCompletionSummary,
    onClick: () -> Unit = {}
) {
    // Use effective values (respects per-set override or global settings)
    val isComplete = summary.isEffectivelyComplete
    val progressPercentage = summary.effectivePercentage

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (summary.hasOverride) {
                PokemonYellow.copy(alpha = 0.05f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Set name + completion percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Set logo + name (with override indicator if applicable)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.size(28.dp)) {
                        SetLogo(setId = summary.setId)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = summary.getDisplayLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    // Show indicator if using per-set override
                    if (summary.hasOverride) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "*",
                            style = MaterialTheme.typography.bodySmall,
                            color = PokemonYellow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Completion stats: owned/total and percentage
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${summary.effectiveOwnedCards}/${summary.effectiveTotalCards}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isComplete) OwnedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${progressPercentage.toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isComplete) OwnedGreen else PokemonYellow
                    )
                }
            }

            // Row 2: Progress bar
            LinearProgressIndicator(
                progress = { progressPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isComplete) OwnedGreen else PokemonYellow,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

// ==================== Collection Progress Options Sheet ====================

@Composable
private fun CollectionProgressOptionsSheet(
    settings: CollectionProgressSettings,
    allSets: List<com.pokemonvintage.tracker.domain.model.PokemonSet>,
    onLanguageAny: () -> Unit,
    onLanguageToggle: (Language) -> Unit,
    onEditionChange: (ProgressEditionFilter) -> Unit,
    onToggleSetVisibility: (String) -> Unit,
    onShowWesternSetsChange: (Boolean) -> Unit,
    onShowJapaneseSetsChange: (Boolean) -> Unit,
    onMinimumConditionChange: (Condition) -> Unit,
    onShowTotalProgressBarChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Collection Progress Options",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PokemonYellow,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // SET VISIBILITY BY REGION SECTION
        OptionsSectionHeader("Set Visibility")
        Text(
            text = "Show/hide sets by region",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Show Western Sets toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Show Western Sets",
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = settings.showWesternSets,
                onCheckedChange = onShowWesternSetsChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PokemonYellow,
                    checkedTrackColor = PokemonYellow.copy(alpha = 0.5f)
                )
            )
        }

        // Show Japanese Sets toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Show Japanese Sets",
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = settings.showJapaneseSets,
                onCheckedChange = onShowJapaneseSetsChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PokemonYellow,
                    checkedTrackColor = PokemonYellow.copy(alpha = 0.5f)
                )
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        // DASHBOARD DISPLAY SECTION
        OptionsSectionHeader("Dashboard Display")

        // Show Total Progress Bar toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Show Total Progress Bar",
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = settings.showTotalProgressBar,
                onCheckedChange = onShowTotalProgressBarChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PokemonYellow,
                    checkedTrackColor = PokemonYellow.copy(alpha = 0.5f)
                )
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        // GLOBAL CONSTRAINTS SECTION
        OptionsSectionHeader("Global Constraints")
        Text(
            text = "Apply to all sets (override default rules)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Language filter
        Text(
            text = "Language",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )
        LanguageSelector(
            selectedLanguages = settings.selectedLanguages,
            preferredLanguages = settings.preferredLanguages,
            otherLanguages = settings.otherEnabledLanguages,
            onSelectAny = onLanguageAny,
            onToggleLanguage = onLanguageToggle
        )

        // Edition filter
        Text(
            text = "Edition",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )
        OptionsRadioGroup(
            options = listOf(
                ProgressEditionFilter.ANY to "Any",
                ProgressEditionFilter.FIRST_EDITION to "1st Edition",
                ProgressEditionFilter.UNLIMITED to "Unlimited"
            ),
            selected = settings.globalEdition,
            onSelect = onEditionChange
        )

        // Minimum Condition filter
        Text(
            text = "Minimum Condition",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )
        OptionsRadioGroup(
            options = listOf(
                Condition.MINT to "M",
                Condition.NEAR_MINT to "NM",
                Condition.LIGHT_PLAYED to "LP"
            ),
            selected = settings.minimumCondition,
            onSelect = onMinimumConditionChange
        )
        OptionsRadioGroup(
            options = listOf(
                Condition.MODERATE_PLAYED to "MP",
                Condition.HEAVY_PLAYED to "HP",
                Condition.DAMAGED to "DMG"
            ),
            selected = settings.minimumCondition,
            onSelect = onMinimumConditionChange
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        // SHOW/HIDE SETS SECTION
        OptionsSectionHeader("Show/Hide Individual Sets")

        var showSetVisibilityDialog by remember { mutableStateOf(false) }

        val visibleCount = allSets.count { it.setId !in settings.hiddenSetIds }
        Text(
            text = "$visibleCount of ${allSets.size} sets visible",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Button(
            onClick = { showSetVisibilityDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Select sets to display",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (showSetVisibilityDialog) {
            SetVisibilitySelectorDialog(
                allSets = allSets,
                hiddenSetIds = settings.hiddenSetIds,
                onToggleSetVisibility = onToggleSetVisibility,
                onDismiss = { showSetVisibilityDialog = false }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Confirm button — applies all settings and refreshes dashboard
        Button(
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PokemonYellow
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Confirm",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun OptionsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun <T> OptionsRadioGroup(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(value) },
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
private fun SetVisibilitySelectorDialog(
    allSets: List<com.pokemonvintage.tracker.domain.model.PokemonSet>,
    hiddenSetIds: Set<String>,
    onToggleSetVisibility: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Show/Hide Sets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PokemonYellow
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                allSets.forEach { set ->
                    val isVisible = set.setId !in hiddenSetIds
                    val displayName = set.displayName
                    SetVisibilityItem(
                        setName = displayName,
                        isVisible = isVisible,
                        onClick = { onToggleSetVisibility(set.setId) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = PokemonYellow)
            }
        }
    )
}

@Composable
private fun SetVisibilityItem(
    setName: String,
    isVisible: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = setName,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isVisible) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            }
        )
        if (isVisible) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Visible",
                tint = OwnedGreen,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Language selector with ANY | preferred languages | "+" button for more.
 * Supports multi-select: empty set = ANY, non-empty = specific languages.
 */
@Composable
private fun LanguageSelector(
    selectedLanguages: Set<Language>,
    preferredLanguages: List<Language>,
    otherLanguages: List<Language>,
    onSelectAny: () -> Unit,
    onToggleLanguage: (Language) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // ANY button
        val isAny = selectedLanguages.isEmpty()
        LanguageChip(
            text = "Any",
            isSelected = isAny,
            onClick = onSelectAny
        )

        // Preferred languages (shown directly)
        preferredLanguages.forEach { language ->
            val isSelected = language in selectedLanguages
            LanguageChip(
                text = language.code,
                isSelected = isSelected,
                onClick = { onToggleLanguage(language) }
            )
        }

        // "+" button or expanded view for other languages
        if (otherLanguages.isNotEmpty()) {
            if (!isExpanded) {
                LanguageChip(
                    text = "+",
                    isSelected = false,
                    onClick = { isExpanded = true }
                )
            }
        }
    }

    // Show additional languages when expanded
    if (isExpanded && otherLanguages.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            otherLanguages.forEach { language ->
                val isSelected = language in selectedLanguages
                LanguageChip(
                    text = language.code,
                    isSelected = isSelected,
                    onClick = { onToggleLanguage(language) }
                )
            }
        }
    }
}

@Composable
private fun LanguageChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.clickable { onClick() },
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) PokemonYellow else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

