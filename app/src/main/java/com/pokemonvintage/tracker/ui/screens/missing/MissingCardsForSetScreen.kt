package com.pokemonvintage.tracker.ui.screens.missing

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import coil.compose.AsyncImage
import com.pokemonvintage.tracker.domain.model.MissingCard
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.ui.theme.PokemonYellow
import com.pokemonvintage.tracker.ui.theme.ReplacementOrange
import com.pokemonvintage.tracker.util.CardImageResolver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissingCardsForSetScreen(
    setId: String,
    onBackClick: () -> Unit,
    onCardClick: (String, String) -> Unit, // (setId, cardId)
    bottomPadding: Dp = 0.dp,
    viewModel: MissingCardsForSetViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (uiState.setName.isEmpty()) "Missing Cards"
                                else PokemonSet.formatDisplayName(uiState.setId, uiState.setName),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.missingCards.isNotEmpty()) {
                            val uniqueCount = uiState.missingCards.map { it.cardId }.distinct().size
                            Text(
                                text = "$uniqueCount cards to find",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
            uiState.missingCards.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Set Complete!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = PokemonYellow
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "You have all the cards from this set!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.missingCardsByCollection.isNotEmpty()) {
                        // Show cards grouped by collection
                        for (group in uiState.missingCardsByCollection) {
                            item(key = "header_${group.collectionId}") {
                                CollectionHeader(
                                    collectionName = group.collectionName,
                                    count = group.count
                                )
                            }
                            items(
                                items = group.cards,
                                key = { "${it.cardId}_${it.collectionId}" }
                            ) { card ->
                                val onClick = remember(card.cardId) { { onCardClick(card.setId, card.cardId) } }
                                MissingCardRow(
                                    card = card,
                                    onClick = onClick
                                )
                            }
                        }
                    } else {
                        // No collections — flat list
                        items(
                            items = uiState.missingCards,
                            key = { it.cardId }
                        ) { card ->
                            val onClick = remember(card.cardId) { { onCardClick(card.setId, card.cardId) } }
                            MissingCardRow(
                                card = card,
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
private fun MissingCardRow(
    card: MissingCard,
    onClick: () -> Unit
) {
    val sortKey = card.cardNumber.filter { it.isDigit() }.toIntOrNull() ?: 1
    val imagePath = CardImageResolver.getAssetPath(card.cardId, card.setId, sortKey)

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
            // Card thumbnail
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = imagePath,
                    contentDescription = card.cardName,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (card.rarity != null) {
                    Text(
                        text = card.rarity,
                        style = MaterialTheme.typography.labelSmall,
                        color = PokemonYellow
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Missing reason indicator
            Text(
                text = card.reason,
                style = MaterialTheme.typography.labelSmall,
                color = ReplacementOrange
            )
        }
    }
}

@Composable
private fun CollectionHeader(
    collectionName: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = collectionName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = PokemonYellow,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                )
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
