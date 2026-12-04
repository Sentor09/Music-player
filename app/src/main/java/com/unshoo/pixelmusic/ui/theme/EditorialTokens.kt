package com.unshoo.pixelmusic.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared dimensions for the editorial UI. */
object EditorialSpacing {
    val xSmall = 4.dp
    val small = 8.dp
    val medium = 16.dp
    val screen = 20.dp
    val large = 24.dp
    val section = 32.dp
    val listVertical = 12.dp
}

object EditorialDimensions {
    val mediaCard = 160.dp
    val favoriteCard = 120.dp
    val detailArt = 200.dp
    val artistArt = 96.dp
    val zero = 0.dp
    val touchTarget = 48.dp
    val playbackButton = 72.dp
    val playbackIcon = 32.dp
    val miniArtwork = 40.dp
    val progressStroke = 2.dp
    val placeholderIcon = 96.dp
}

object EditorialColors {
    val fallbackSeed = Color(0xFF7C5CFF)
    val darkBackground = Color(0xFF0B0B0F)
    val darkSurface = Color(0xFF121218)
    val darkContainer = Color(0xFF1A1A22)
    val darkContainerHigh = Color(0xFF23232E)
    val darkOnSurface = Color(0xFFECECF1)
    val darkOnSurfaceVariant = Color(0xFFA6A6B3)
    val darkOutline = Color(0xFF3A3A48)
    val lightBackground = Color(0xFFFAF9FD)
    val lightSurface = Color.White
    val lightContainer = Color(0xFFF1EFF7)
    val lightOnSurface = Color(0xFF1A1A22)
}

val LocalAlbumColor = compositionLocalOf { EditorialColors.fallbackSeed }

/** Uses the app's existing HCT generator; callers keep control over light/dark choice. */
@Composable
fun DynamicColorScheme(seed: Color, darkTheme: Boolean): ColorScheme {
    val pair = remember(seed) { generateColorSchemeFromSeed(seed) }
    return if (darkTheme) pair.dark else pair.light
}

val EditorialSpring = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)

private fun editorialStyle(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) =
    TextStyle(fontFamily = ManropeFamily, fontSize = size.sp, lineHeight = line.sp,
        fontWeight = weight, letterSpacing = tracking.sp)

val EditorialTypography = Typography(
    displayLarge = editorialStyle(57, 64, FontWeight.Bold, -0.5f),
    displayMedium = editorialStyle(45, 52, FontWeight.Bold, -0.5f),
    displaySmall = editorialStyle(36, 44, FontWeight.Bold, -0.5f),
    headlineLarge = editorialStyle(32, 40, FontWeight.Bold, -0.5f),
    headlineMedium = editorialStyle(28, 36, FontWeight.Bold, -0.5f),
    headlineSmall = editorialStyle(24, 32, FontWeight.Bold, -0.5f),
    titleLarge = editorialStyle(22, 28, FontWeight.Bold, -0.5f),
    titleMedium = editorialStyle(16, 24, FontWeight.Medium),
    titleSmall = editorialStyle(14, 20, FontWeight.Medium),
    bodyLarge = editorialStyle(16, 24), bodyMedium = editorialStyle(14, 20),
    bodySmall = editorialStyle(12, 16), labelLarge = editorialStyle(14, 20, FontWeight.Medium),
    labelMedium = editorialStyle(12, 16, FontWeight.Medium),
    labelSmall = editorialStyle(11, 16, FontWeight.Medium, 0.5f)
)
