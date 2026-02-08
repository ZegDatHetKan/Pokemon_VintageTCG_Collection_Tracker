package com.pokemonvintage.tracker.ui.screens.setdetail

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.ui.components.LanguagePicker
import com.pokemonvintage.tracker.ui.theme.ConditionDamaged
import com.pokemonvintage.tracker.ui.theme.ConditionHeavyPlayed
import com.pokemonvintage.tracker.ui.theme.ConditionLightPlayed
import com.pokemonvintage.tracker.ui.theme.ConditionMint
import com.pokemonvintage.tracker.ui.theme.ConditionModeratePlayed
import com.pokemonvintage.tracker.ui.theme.ConditionNearMint
import com.pokemonvintage.tracker.ui.theme.PokemonYellow

/**
 * Bulk add action types.
 */
enum class BulkAddAction(val displayName: String) {
    FULL_SET("Full Set"),
    COMMONS("All Commons"),
    UNCOMMONS("All Uncommons"),
    EXCEPT("All Except...")
}

/**
 * Form state for bulk add operation.
 */
data class BulkAddFormState(
    val action: BulkAddAction = BulkAddAction.FULL_SET,
    val language: Language = Language.ENGLISH, // Default to English; overridden by user's preferred language
    val isFirstEdition: Boolean = false,
    val condition: Condition = Condition.NEAR_MINT,
    val exceptNumbers: String = "", // Comma-separated card numbers to exclude
    val isLoading: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BulkAddModal(
    sheetState: SheetState,
    formState: BulkAddFormState,
    isJapanese: Boolean,
    isShadowlessSet: Boolean,
    preferredLanguages: List<Language>,
    otherEnabledLanguages: List<Language>,
    onDismiss: () -> Unit,
    onActionChange: (BulkAddAction) -> Unit,
    onLanguageChange: (Language) -> Unit,
    onFirstEditionChange: (Boolean) -> Unit,
    onConditionChange: (Condition) -> Unit,
    onExceptNumbersChange: (String) -> Unit,
    onAddClick: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Bulk Add Cards",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PokemonYellow
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action selection
            Text(
                text = "Action",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BulkAddAction.entries.forEach { action ->
                    SelectableChip(
                        text = action.displayName,
                        selected = formState.action == action,
                        onClick = { onActionChange(action) }
                    )
                }
            }

            // Except numbers input (only shown when EXCEPT action is selected)
            if (formState.action == BulkAddAction.EXCEPT) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = formState.exceptNumbers,
                    onValueChange = onExceptNumbersChange,
                    label = { Text("Except card numbers") },
                    placeholder = { Text("e.g., 1,5,83") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PokemonYellow,
                        focusedLabelColor = PokemonYellow,
                        cursorColor = PokemonYellow
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Condition selection
            Text(
                text = "Condition",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Condition.entries.forEach { condition ->
                    ConditionChip(
                        condition = condition,
                        selected = formState.condition == condition,
                        onClick = { onConditionChange(condition) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Language selection (Western only, JP is fixed)
            if (!isJapanese) {
                Text(
                    text = "Language",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Languages are pre-filtered by the caller using ExistenceRulesEngine
                LanguagePicker(
                    selectedLanguage = formState.language,
                    preferredLanguages = preferredLanguages,
                    otherEnabledLanguages = otherEnabledLanguages,
                    onLanguageSelected = onLanguageChange
                )

                Spacer(modifier = Modifier.height(16.dp))

                // First Edition toggle (Western only, UNL is implicit default)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "1st Edition",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = formState.isFirstEdition,
                        onCheckedChange = onFirstEditionChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.background,
                            checkedTrackColor = PokemonYellow
                        )
                    )
                }
            } else {
                // Japanese sets: show fixed JP label
                Text(
                    text = "Language",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Japanese (fixed)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Add button
            Button(
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !formState.isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PokemonYellow
                )
            ) {
                if (formState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .height(20.dp)
                            .width(20.dp),
                        color = MaterialTheme.colorScheme.background,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Adding...",
                        color = MaterialTheme.colorScheme.background,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "Add Cards",
                        color = MaterialTheme.colorScheme.background,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) PokemonYellow
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                width = 1.dp,
                color = if (selected) PokemonYellow else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.background
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun ConditionChip(
    condition: Condition,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val conditionColor = when (condition) {
        Condition.MINT -> ConditionMint
        Condition.NEAR_MINT -> ConditionNearMint
        Condition.LIGHT_PLAYED -> ConditionLightPlayed
        Condition.MODERATE_PLAYED -> ConditionModeratePlayed
        Condition.HEAVY_PLAYED -> ConditionHeavyPlayed
        Condition.DAMAGED -> ConditionDamaged
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) conditionColor
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                width = 1.dp,
                color = if (selected) conditionColor else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = condition.abbreviation,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.background
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
