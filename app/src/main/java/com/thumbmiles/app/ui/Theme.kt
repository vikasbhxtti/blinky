package com.thumbmiles.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.R

val Yellow = Color(0xFFFFE100)
val Ink = Color(0xFF0B0B0B)
val Signal = Color(0xFFF01E0E)

private fun lexend(weight: FontWeight) = Font(
    R.font.lexend,
    weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Wide, open letters designed to be easy to read quickly. */
val Lexend = FontFamily(
    lexend(FontWeight.Normal),
    lexend(FontWeight.Medium),
    lexend(FontWeight.SemiBold),
    lexend(FontWeight.Bold),
    lexend(FontWeight.ExtraBold),
    lexend(FontWeight.Black),
)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Yellow,
    secondary = Ink,
    secondaryContainer = Yellow,
    onSecondaryContainer = Ink,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1F1EF),
    onSurfaceVariant = Color(0xFF5E5D59),
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF1F1EF),
    outline = Color(0xFF8A8984),
    outlineVariant = Color(0xFFE6E6E3),
    error = Signal,
)

private val DarkColors = darkColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    secondary = Yellow,
    secondaryContainer = Color(0xFF4F4700),
    onSecondaryContainer = Color.White,
    background = Color(0xFF121212),
    onBackground = Color(0xFFF4F4F2),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFF4F4F2),
    surfaceVariant = Color(0xFF232323),
    onSurfaceVariant = Color(0xFFB4B3AE),
    surfaceContainerHigh = Color(0xFF232323),
    surfaceContainerHighest = Color(0xFF2E2E2E),
    outline = Color(0xFF8A8984),
    outlineVariant = Color(0xFF303030),
    error = Color(0xFFFF8A7D),
)

/** Dark blocks that stand out from the page in both light and dark mode. */
val panelColor: Color
    @Composable get() = if (isSystemInDarkTheme()) Color(0xFF2B2B2B) else Ink

private fun lexendStyle(weight: FontWeight, size: Double, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = Lexend,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

/** Lexend is a wide face, so these run a little smaller than Material's own sizes. */
private val AppTypography = Typography().copy(
    displayLarge = lexendStyle(FontWeight.Black, 64.0, 68, spacing = -2.5),
    displaySmall = lexendStyle(FontWeight.ExtraBold, 30.0, 36, spacing = -0.8),
    headlineMedium = lexendStyle(FontWeight.ExtraBold, 22.0, 28),
    headlineSmall = lexendStyle(FontWeight.Bold, 18.0, 24),
    titleLarge = lexendStyle(FontWeight.Medium, 18.0, 24),
    titleMedium = lexendStyle(FontWeight.Bold, 14.0, 20),
    bodyLarge = lexendStyle(FontWeight.Normal, 14.0, 20),
    bodyMedium = lexendStyle(FontWeight.Normal, 12.5, 18),
    bodySmall = lexendStyle(FontWeight.Normal, 11.5, 16),
    labelLarge = lexendStyle(FontWeight.SemiBold, 13.0, 18),
    labelMedium = lexendStyle(FontWeight.Medium, 11.0, 16),
)

/** [textPercent] scales text only, on top of the phone's own font size. */
@Composable
fun BlinkyTheme(textPercent: Int = 100, content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    val density = LocalDensity.current
    val scaled = remember(density, textPercent) {
        if (textPercent == 100) density else Density(density.density, density.fontScale * textPercent / 100f)
    }
    CompositionLocalProvider(LocalDensity provides scaled) {
        MaterialTheme(colorScheme = colors, typography = AppTypography) {
            CompositionLocalProvider(
                LocalTextStyle provides AppTypography.bodyLarge,
                LocalContentColor provides colors.onBackground,
                content = content,
            )
        }
    }
}
