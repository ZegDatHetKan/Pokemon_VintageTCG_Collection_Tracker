package com.pokemonvintage.tracker.ui.screens.carddetail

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.GradingCompany
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.ui.components.LanguagePicker
import com.pokemonvintage.tracker.ui.theme.ConditionDamaged
import com.pokemonvintage.tracker.ui.theme.ConditionHeavyPlayed
import com.pokemonvintage.tracker.ui.theme.ConditionLightPlayed
import com.pokemonvintage.tracker.ui.theme.ConditionMint
import com.pokemonvintage.tracker.ui.theme.ConditionModeratePlayed
import com.pokemonvintage.tracker.ui.theme.ConditionNearMint
import com.pokemonvintage.tracker.ui.theme.PokemonYellow

// Grading scales per company
private val psaGrades = listOf(1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f, 9f, 10f)
private val bgsGrades = listOf(1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f, 8.5f, 9f, 9.5f, 10f)
private val cgcGrades = listOf(1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f, 8.5f, 9f, 9.5f, 10f)

// Supported grading companies (only PSA, BGS, CGC per requirements)
private val supportedGradingCompanies = listOf(GradingCompany.PSA, GradingCompany.BGS, GradingCompany.CGC)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditCardModal(
    sheetState: SheetState,
    formState: OwnershipFormState,
    isJapanese: Boolean,
    isShadowlessEnabled: Boolean,
    isShadowlessForced: Boolean = false,
    isEditionForced: Boolean = false,
    isNoRarityEnabled: Boolean,
    preferredLanguages: List<Language>,
    otherEnabledLanguages: List<Language>,
    onDismiss: () -> Unit,
    onLanguageChange: (Language) -> Unit,
    onEditionChange: (Edition) -> Unit,
    onConditionChange: (Condition) -> Unit,
    onCountChange: (Int) -> Unit,
    onShadowlessChange: (Boolean) -> Unit,
    onNoRarityChange: (Boolean) -> Unit,
    onGradedChange: (Boolean) -> Unit,
    onGradingCompanyChange: (GradingCompany) -> Unit,
    onGradeChange: (Float) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit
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
                text = "Edit Card",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PokemonYellow
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Condition selection (hidden when graded is enabled)
            if (!formState.isGraded) {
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
            }

            // Edition selection - Only shown for Western sets
            // Shadowless is an independent boolean toggle for Base Set English
            if (!isJapanese) {
                // 1st Edition toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "1st Edition",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isEditionForced)
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = formState.edition == Edition.FIRST_EDITION,
                        onCheckedChange = { isFirstEdition ->
                            if (isFirstEdition) {
                                onEditionChange(Edition.FIRST_EDITION)
                            } else {
                                onEditionChange(Edition.UNLIMITED)
                            }
                        },
                        enabled = !isEditionForced,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.background,
                            checkedTrackColor = PokemonYellow
                        )
                    )
                }

                // Shadowless toggle - Independent boolean for Base Set English
                if (isShadowlessEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Shadowless",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isShadowlessForced)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = formState.isShadowless,
                            onCheckedChange = { isShadowless ->
                                onShadowlessChange(isShadowless)
                            },
                            enabled = !isShadowlessForced,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.background,
                                checkedTrackColor = PokemonYellow
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Graded toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Graded",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = formState.isGraded,
                    onCheckedChange = onGradedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.background,
                        checkedTrackColor = PokemonYellow
                    )
                )
            }

            // Grading details (only shown when graded is enabled)
            if (formState.isGraded) {
                Spacer(modifier = Modifier.height(8.dp))

                // Grading company selection (only PSA, BGS, CGC)
                Text(
                    text = "Grading Company",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    supportedGradingCompanies.forEach { company ->
                        SelectableChip(
                            text = company.displayName,
                            selected = formState.gradingCompany == company,
                            onClick = { onGradingCompanyChange(company) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Grade selection buttons (company-specific)
                Text(
                    text = "Grade",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                val grades = when (formState.gradingCompany) {
                    GradingCompany.PSA -> psaGrades
                    GradingCompany.BGS -> bgsGrades
                    GradingCompany.CGC -> cgcGrades
                    else -> psaGrades // fallback
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    grades.forEach { grade ->
                        GradeChip(
                            grade = grade,
                            selected = formState.grade == grade,
                            onClick = { onGradeChange(grade) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Count selector
            Text(
                text = "Count",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onCountChange(formState.count - 1) },
                    enabled = formState.count > 1
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrease count"
                    )
                }
                Text(
                    text = "${formState.count}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                IconButton(onClick = { onCountChange(formState.count + 1) }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase count"
                    )
                }
            }

            // No Rarity option - ONLY for Japanese Base Set (jp-base)
            if (isNoRarityEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No Rarity",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onNoRarityChange(!formState.isNoRarity) }
                ) {
                    Checkbox(
                        checked = formState.isNoRarity,
                        onCheckedChange = onNoRarityChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PokemonYellow
                        )
                    )
                    Text(
                        text = "No Rarity Symbol",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Language selection (only for Western sets - JP is fixed)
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

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Save and Delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Delete button
                OutlinedButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Text(
                        text = "Delete",
                        fontWeight = FontWeight.Bold
                    )
                }

                // Save button
                Button(
                    onClick = onSaveClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PokemonYellow
                    )
                ) {
                    Text(
                        text = "Save",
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
private fun GradeChip(
    grade: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayText = if (grade == grade.toLong().toFloat()) {
        grade.toInt().toString()
    } else {
        String.format("%.1f", grade)
    }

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
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.bodySmall,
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
