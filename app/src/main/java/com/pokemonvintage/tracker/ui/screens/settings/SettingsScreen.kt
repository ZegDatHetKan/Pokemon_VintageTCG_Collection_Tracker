package com.pokemonvintage.tracker.ui.screens.settings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    bottomPadding: Dp = 0.dp,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomPadding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Region Visibility Section
            Text(
                text = "Region Visibility",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SettingsToggleCard(
                title = "Show Western Sets",
                subtitle = "Display English, Italian, and other Western region sets",
                checked = uiState.showWesternSets,
                onCheckedChange = { viewModel.setShowWesternSets(it) }
            )

            SettingsToggleCard(
                title = "Show Japanese Sets",
                subtitle = "Display Japanese region sets",
                checked = uiState.showJapaneseSets,
                onCheckedChange = { viewModel.setShowJapaneseSets(it) }
            )

            uiState.regionToggleError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Language Priority Section
            Text(
                text = "Language Priority",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Preferred languages appear directly in pickers. Others are accessible via '+'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Select Preferred Languages Button + Popup
            var showLanguageDialog by remember { mutableStateOf(false) }

            SettingsCard(
                icon = Icons.Default.Language,
                title = "Select preferred languages",
                subtitle = "Choose which languages appear in pickers",
                onClick = { showLanguageDialog = true }
            )

            if (showLanguageDialog) {
                LanguageSelectorDialog(
                    preferredLanguages = uiState.preferredLanguages,
                    disabledLanguages = uiState.disabledLanguages,
                    onAddToPreferred = { viewModel.addToPreferredLanguages(it) },
                    onRemovePreferred = { viewModel.removeFromPreferredLanguages(it) },
                    onMoveUp = { viewModel.movePreferredLanguageUp(it) },
                    onMoveDown = { viewModel.movePreferredLanguageDown(it) },
                    onToggleDisabled = { viewModel.toggleLanguageDisabled(it) },
                    onDismiss = { showLanguageDialog = false }
                )
            }

            // Show selected preferred languages outside the popup
            if (uiState.preferredLanguages.isNotEmpty()) {
                PreferredLanguagesPreview(
                    preferredLanguages = uiState.preferredLanguages
                )
            }

            uiState.languageSettingsError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Nerd Mode Section
            Text(
                text = "Advanced (Experimental)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SettingsToggleCard(
                title = "NERD MODE",
                subtitle = "Enable obscure variants, patterns, alt arts, known oddities",
                checked = uiState.nerdModeEnabled,
                onCheckedChange = { viewModel.setNerdModeEnabled(it) }
            )

            Text(
                text = "Experimental feature — under development. Some variants may be incomplete or inaccurate.",
                style = MaterialTheme.typography.bodySmall,
                color = PokemonYellow.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Export Section
            Text(
                text = "Data Export",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SettingsCard(
                icon = Icons.Default.FileDownload,
                title = "Export to CSV",
                subtitle = "Generate CSV files for sets, cards, and owned cards",
                onClick = { viewModel.exportToCsv() },
                trailing = {
                    when {
                        uiState.isExporting -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = PokemonYellow,
                                strokeWidth = 2.dp
                            )
                        }
                        uiState.exportSuccess == true -> {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Success",
                                tint = OwnedGreen,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            )

            if (uiState.exportSuccess == true) {
                SettingsCard(
                    icon = Icons.Default.Share,
                    title = "Share Exported Files",
                    subtitle = "Share the CSV files via other apps",
                    onClick = {
                        viewModel.shareExportedFiles()?.let { intent ->
                            context.startActivity(Intent.createChooser(intent, "Share CSV files"))
                        }
                    }
                )
            }

            if (uiState.exportError != null) {
                Text(
                    text = "Error: ${uiState.exportError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // About Section
            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SettingsCard(
                icon = Icons.Default.Info,
                title = "Pokemon Vintage Tracker",
                subtitle = "Version 1.0\nTrack your vintage Pokemon card collection",
                onClick = { }
            )
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PokemonYellow,
                modifier = Modifier.size(28.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            trailing?.invoke()
        }
    }
}

@Composable
private fun SettingsToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val contentAlpha = if (enabled) 1f else 0.38f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PokemonYellow,
                    checkedTrackColor = PokemonYellow.copy(alpha = 0.5f)
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferredLanguagesPreview(
    preferredLanguages: List<Language>
) {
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
                text = "Selected Languages",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = PokemonYellow
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                preferredLanguages.forEach { language ->
                    Surface(
                        color = PokemonYellow.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${language.displayName} (${language.code})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageSelectorDialog(
    preferredLanguages: List<Language>,
    disabledLanguages: Set<Language>,
    onAddToPreferred: (Language) -> Unit,
    onRemovePreferred: (Language) -> Unit,
    onMoveUp: (Language) -> Unit,
    onMoveDown: (Language) -> Unit,
    onToggleDisabled: (Language) -> Unit,
    onDismiss: () -> Unit
) {
    // Use centralized western entries — Japanese is handled via region visibility
    val selectableLanguages = Language.westernEntries

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Preferred Languages",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PokemonYellow
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section 1: Preferred Languages (with reorder)
                if (preferredLanguages.isNotEmpty()) {
                    Text(
                        text = "Preferred (shown in pickers)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PokemonYellow
                    )
                    preferredLanguages.filter { it in selectableLanguages }.forEach { language ->
                        DialogPreferredLanguageRow(
                            language = language,
                            canMoveUp = preferredLanguages.indexOf(language) > 0,
                            canMoveDown = preferredLanguages.indexOf(language) < preferredLanguages.size - 1,
                            canRemove = preferredLanguages.size > 1,
                            onMoveUp = { onMoveUp(language) },
                            onMoveDown = { onMoveDown(language) },
                            onRemove = { onRemovePreferred(language) }
                        )
                    }
                }

                // Section 2: Available (not preferred, not disabled)
                val availableLanguages = selectableLanguages.filter {
                    it !in preferredLanguages && it !in disabledLanguages
                }
                if (availableLanguages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Available (via '+' in pickers)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    availableLanguages.forEach { language ->
                        DialogAvailableLanguageRow(
                            language = language,
                            onAddToPreferred = { onAddToPreferred(language) },
                            onDisable = { onToggleDisabled(language) }
                        )
                    }
                }

                // Section 3: Disabled Languages (only western, Japanese is handled via region)
                val disabledSelectable = disabledLanguages.filter { it in Language.westernEntries }
                if (disabledSelectable.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Disabled (hidden from pickers)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    )
                    disabledSelectable.forEach { language ->
                        DialogDisabledLanguageRow(
                            language = language,
                            onEnable = { onToggleDisabled(language) }
                        )
                    }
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
private fun DialogPreferredLanguageRow(
    language: Language,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PokemonYellow.copy(alpha = 0.1f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Move up",
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canMoveUp) { onMoveUp() },
                    tint = if (canMoveUp) PokemonYellow else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Move down",
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canMoveDown) { onMoveDown() },
                    tint = if (canMoveDown) PokemonYellow else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = language.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            if (canRemove) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove from preferred",
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable { onRemove() },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DialogAvailableLanguageRow(
    language: Language,
    onAddToPreferred: () -> Unit,
    onDisable: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add to preferred",
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { onAddToPreferred() },
                tint = PokemonYellow
            )

            Spacer(modifier = Modifier.width(12.dp))

            Icon(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = "Disable language",
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { onDisable() },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DialogDisabledLanguageRow(
    language: Language,
    onEnable: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Enable language",
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { onEnable() },
                tint = OwnedGreen
            )
        }
    }
}
