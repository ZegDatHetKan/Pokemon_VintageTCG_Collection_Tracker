package com.pokemonvintage.tracker.ui.screens.setdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.painter.ColorPainter
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.pokemonvintage.tracker.ui.theme.ConditionDamaged
import com.pokemonvintage.tracker.ui.theme.OwnedGreen
import com.pokemonvintage.tracker.ui.theme.PokemonYellow

/**
 * Optimized card grid item for smooth scrolling.
 * - Takes only primitive values (no complex objects)
 * - Precomputed asset path (no computation during render)
 * - Fixed size image decoding
 * - Minimal layout complexity
 * - Pure and stateless
 * - Ownership shown via thin border around image only (not including name)
 */
@Composable
fun UiCardGridItem(
    cardId: String,
    number: String,
    name: String,
    thumbAssetPath: String,
    ownedCount: Int,
    hasDamaged: Boolean,
    onClick: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOwned = ownedCount > 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(cardId) {
                detectTapGestures(
                    onTap = { onClick() },
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onLongPress() }
                )
            }
    ) {
        // Framed image container with ownership border - border only around image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .then(
                    if (isOwned) {
                        Modifier.border(
                            width = 2.dp,
                            color = OwnedGreen,
                            shape = RoundedCornerShape(6.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(if (isOwned) 2.dp else 0.dp) // Inner padding when bordered
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(5.dp))
        ) {
            // Card image - decode at small size for grid performance
            // 150x210 is sufficient for ~100dp cells at 1.5x density
            // RGB_565 halves memory vs ARGB_8888, acceptable for small thumbnails
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(thumbAssetPath)
                    .size(Size(150, 210)) // Small decode size for grid thumbnails
                    .allowRgb565(true) // 16-bit color reduces memory 50%
                    .memoryCacheKey("grid_$cardId")
                    .diskCacheKey("grid_$cardId")
                    .crossfade(false)
                    .build(),
                contentDescription = null,
                placeholder = ColorPainter(Color.DarkGray),
                error = ColorPainter(Color.DarkGray),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(5.dp)),
                contentScale = ContentScale.Crop
            )

            // Card number badge (top-left) - only overlay on image
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "#$number",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Name label (below image)
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )

        // Info line: count and damaged indicators (below name)
        // Ownership is shown via thin border around image only
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Count badge if more than one
            if (ownedCount > 1) {
                Text(
                    text = "x$ownedCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = PokemonYellow,
                    fontWeight = FontWeight.Bold
                )
            }

            // Damaged indicator - unchanged
            if (hasDamaged) {
                if (ownedCount > 1) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(ConditionDamaged),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = Color.White
                    )
                }
            }

            // Placeholder height to maintain consistent layout
            if (ownedCount <= 1 && !hasDamaged) {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Optimized card list item for smooth scrolling.
 */
@Composable
fun UiCardListItem(
    cardId: String,
    number: String,
    name: String,
    thumbAssetPath: String,
    ownedCount: Int,
    hasDamaged: Boolean,
    onClick: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOwned = ownedCount > 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .pointerInput(cardId) {
                detectTapGestures(
                    onTap = { onClick() },
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onLongPress() }
                )
            },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail - small decode for list view (48dp display)
            // RGB_565 halves memory vs ARGB_8888, acceptable for small thumbnails
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(thumbAssetPath)
                    .size(Size(96, 134)) // 48dp * 2 density = 96px
                    .allowRgb565(true) // 16-bit color reduces memory 50%
                    .memoryCacheKey("list_$cardId")
                    .diskCacheKey("list_$cardId")
                    .crossfade(false)
                    .build(),
                contentDescription = null,
                placeholder = ColorPainter(Color.DarkGray),
                error = ColorPainter(Color.DarkGray),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Card info
            Box(modifier = Modifier.weight(1f)) {
                Text(
                    text = "#$number $name",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Owned indicators
            if (isOwned) {
                if (ownedCount > 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PokemonYellow)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "x$ownedCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (hasDamaged) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(ConditionDamaged),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(OwnedGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color.White
                    )
                }
            }
        }
    }
}
