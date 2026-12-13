package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalPokeMetaColors = staticCompositionLocalOf { LightPokeMetaColors }

object PokeMetaTheme {
    val colors: PokeMetaColors
        @Composable get() = LocalPokeMetaColors.current
}

// Smooth editorial rounded corners (replacing beveled terminal cuts)
val BentoCardShape = RoundedCornerShape(24.dp)
val BentoSubCardShape = RoundedCornerShape(16.dp)
val PillShape = RoundedCornerShape(50)
val SoftChipShape = RoundedCornerShape(12.dp)

private val LightM3ColorScheme = lightColorScheme(
    primary = LightPokeMetaColors.electricGreen,
    onPrimary = Color.White,
    primaryContainer = LightPokeMetaColors.electricGreenSoft,
    onPrimaryContainer = LightPokeMetaColors.electricGreenOnSoft,
    secondary = LightPokeMetaColors.mauve,
    onSecondary = Color.White,
    secondaryContainer = LightPokeMetaColors.mauveSoft,
    onSecondaryContainer = LightPokeMetaColors.mauveOnSoft,
    tertiary = LightPokeMetaColors.mauve,
    onTertiary = Color.White,
    background = LightPokeMetaColors.canvasBg,
    onBackground = LightPokeMetaColors.textPrimary,
    surface = LightPokeMetaColors.surfaceCard,
    onSurface = LightPokeMetaColors.textPrimary,
    surfaceVariant = LightPokeMetaColors.surfaceMuted,
    onSurfaceVariant = LightPokeMetaColors.textSecondary,
    outline = LightPokeMetaColors.hairline,
    outlineVariant = LightPokeMetaColors.hairline,
    error = LightPokeMetaColors.critical,
    onError = Color.White,
    errorContainer = LightPokeMetaColors.criticalSoft,
    onErrorContainer = LightPokeMetaColors.critical
)

private val DarkM3ColorScheme = darkColorScheme(
    primary = DarkPokeMetaColors.electricGreen,
    onPrimary = Color(0xFF062113),
    primaryContainer = DarkPokeMetaColors.electricGreenSoft,
    onPrimaryContainer = DarkPokeMetaColors.electricGreenOnSoft,
    secondary = DarkPokeMetaColors.mauve,
    onSecondary = Color(0xFF1C1233),
    secondaryContainer = DarkPokeMetaColors.mauveSoft,
    onSecondaryContainer = DarkPokeMetaColors.mauveOnSoft,
    tertiary = DarkPokeMetaColors.mauve,
    onTertiary = Color(0xFF1C1233),
    background = DarkPokeMetaColors.canvasBg,
    onBackground = DarkPokeMetaColors.textPrimary,
    surface = DarkPokeMetaColors.surfaceCard,
    onSurface = DarkPokeMetaColors.textPrimary,
    surfaceVariant = DarkPokeMetaColors.surfaceMuted,
    onSurfaceVariant = DarkPokeMetaColors.textSecondary,
    outline = DarkPokeMetaColors.hairline,
    outlineVariant = DarkPokeMetaColors.hairline,
    error = DarkPokeMetaColors.critical,
    onError = Color(0xFF2B0912),
    errorContainer = DarkPokeMetaColors.criticalSoft,
    onErrorContainer = DarkPokeMetaColors.critical
)

private val PokeMetaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = SoftChipShape,
    medium = BentoSubCardShape,
    large = BentoCardShape,
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PokeMetaAppTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPokeMetaColors else LightPokeMetaColors
    val m3Scheme = if (darkTheme) DarkM3ColorScheme else LightM3ColorScheme

    CompositionLocalProvider(LocalPokeMetaColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = PokeMetaTypography,
            shapes = PokeMetaShapes,
            content = content
        )
    }
}
