package com.pokemonvintage.tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Set logo configuration for offline display.
 */
object SetLogoConfig {
    // Gold color for promo logos
    val goldColor = Color(0xFFD4AF37)

    // Vending series colors (as per task spec)
    val vendingColors = mapOf(
        "jp-vending1" to Color(0xFF4CAF50), // Green
        "jp-vending2" to Color(0xFF2196F3), // Blue
        "jp-vending3" to Color(0xFFF44336)  // Red
    )

    // Promo sets that use programmatic logos
    const val WOTC_BLACK_STAR = "wotc_black_star_promos"
    const val WOTC_W_STAMP = "wotc_w_stamp_promos"
    const val WOTC_PRERELEASE = "wotc_prerelease_promos"
    const val WOTC_MISC = "wotc_misc_unnumbered_promos"
    const val SOUTHERN_ISLANDS = "southern_islands"
    const val JP_SOUTHERN_ISLANDS = "jp_southern_islands"
    const val PIKACHU_WORLD = "pikachu_world_collection"

    fun isVendingSet(setId: String): Boolean {
        return setId.startsWith("jp-vending")
    }

    fun isJpUnnumberedPromoSet(setId: String): Boolean {
        return setId.startsWith("jp-unp-")
    }

    // Promo sets that have actual PNG logos in seed/set_logos/logos/
    private val promoLogoFiles = mapOf(
        WOTC_BLACK_STAR to "black_star.png",
        WOTC_W_STAMP to "w_stamped.png",
        SOUTHERN_ISLANDS to "southern_island.png",
        JP_SOUTHERN_ISLANDS to "southern_island.png",
        PIKACHU_WORLD to "60px-Pikachu_World_Collection_Symbol.png"
    )

    fun isPromoSetWithProgrammaticLogo(setId: String): Boolean {
        return setId in listOf(WOTC_PRERELEASE, WOTC_MISC) ||
            isJpUnnumberedPromoSet(setId)
    }

    fun hasPromoLogoPng(setId: String): Boolean {
        return setId in promoLogoFiles
    }

    fun getVendingColor(setId: String): Color {
        return vendingColors[setId] ?: Color.Gray
    }

    /**
     * Returns the asset path for a set logo.
     * Regular set logos: assets/set_logos/{setId}.png
     * Promo set logos: assets/seed/set_logos/logos/{filename}
     */
    fun getLogoAssetPath(setId: String): String {
        promoLogoFiles[setId]?.let { filename ->
            return "file:///android_asset/seed/set_logos/logos/$filename"
        }
        return "file:///android_asset/set_logos/$setId.png"
    }
}

/**
 * Composable that displays a set logo based on setId.
 * - For vending series: Displays custom pokeball logo with series color
 * - For promo sets: Displays programmatic logos (Black Star, W-Stamp, PRE, etc.)
 * - For all other sets: Loads pre-downloaded PNG from local assets (no network calls)
 *
 * @param setId The set identifier
 * @param modifier Modifier for the logo container
 */
@Composable
fun SetLogo(
    setId: String,
    modifier: Modifier = Modifier
) {
    when {
        SetLogoConfig.isVendingSet(setId) -> {
            // Vending series: Custom pokeball logo with series color
            PokeballLogo(
                color = SetLogoConfig.getVendingColor(setId),
                modifier = modifier
            )
        }
        SetLogoConfig.hasPromoLogoPng(setId) -> {
            // Promo sets with actual PNG logos (Black Star, W-Stamp, Southern Islands, Pikachu World)
            val logoPath = remember(setId) { SetLogoConfig.getLogoAssetPath(setId) }
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = logoPath,
                    contentDescription = "Set logo for $setId",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
        setId == SetLogoConfig.WOTC_PRERELEASE -> {
            // Prerelease: Golden "PRE" text (no PNG available)
            PrereleaseLogo(modifier = modifier)
        }
        setId == SetLogoConfig.WOTC_MISC -> {
            // Miscellaneous: Gold star icon (no PNG available)
            MiscPromoStarLogo(modifier = modifier)
        }
        SetLogoConfig.isJpUnnumberedPromoSet(setId) -> {
            // JP Unnumbered Promos (per-year sets): Pokéball with red/white Japanese-themed color
            PokeballLogo(
                color = Color(0xFFE53935),
                modifier = modifier
            )
        }
        else -> {
            // All other sets: Load from local assets (pre-downloaded PNG)
            val logoPath = remember(setId) { SetLogoConfig.getLogoAssetPath(setId) }
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = logoPath,
                    contentDescription = "Set logo for $setId",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

/**
 * Pokeball-shaped logo for Vending series.
 */
@Composable
fun PokeballLogo(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val radius = minOf(canvasWidth, canvasHeight) / 2 * 0.9f
        val center = Offset(canvasWidth / 2, canvasHeight / 2)
        val strokeWidth = radius * 0.08f

        // Outer circle (pokeball outline)
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Fill top half with color
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
        )

        // Middle line
        drawLine(
            color = color,
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = strokeWidth
        )

        // Center circle (button) - outer
        drawCircle(
            color = color,
            radius = radius * 0.25f,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Center circle (button) - inner white
        drawCircle(
            color = Color.White,
            radius = radius * 0.15f,
            center = center
        )
    }
}

/**
 * Prerelease Promos logo - Golden "PRE" text.
 */
@Composable
fun PrereleaseLogo(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "PRE",
            color = SetLogoConfig.goldColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Miscellaneous Promos logo - Gold 5-pointed star.
 */
@Composable
fun MiscPromoStarLogo(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val centerX = canvasWidth / 2
        val centerY = canvasHeight / 2
        val radius = minOf(canvasWidth, canvasHeight) / 2 * 0.85f

        val path = androidx.compose.ui.graphics.Path()
        val points = 5
        val innerRadius = radius * 0.4f

        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) radius else innerRadius
            val angle = Math.toRadians((i * 36.0 - 90.0))
            val x = centerX + (r * kotlin.math.cos(angle)).toFloat()
            val y = centerY + (r * kotlin.math.sin(angle)).toFloat()

            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        path.close()

        drawPath(
            path = path,
            color = SetLogoConfig.goldColor
        )
    }
}

