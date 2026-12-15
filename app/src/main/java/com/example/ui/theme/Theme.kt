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
import com.example.model.DisplayOptions
import androidx.compose.runtime.compositionLocalOf

val LocalDisplay = compositionLocalOf { DisplayOptions() }

val LocalPokeMetaColors = staticCompositionLocalOf { LightPokeMetaColors }

object PokeMetaTheme {
    val colors: PokeMetaColors
        @Composable get() = LocalPokeMetaColors.current
}

// Uber Base Design System crisp corner geometry
val BentoCardShape = RoundedCornerShape(24.dp)
val BentoSubCardShape = RoundedCornerShape(16.dp)
val UberButtonShape = RoundedCornerShape(16.dp)
val PillShape = RoundedCornerShape(50)
val SoftChipShape = RoundedCornerShape(8.dp)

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
    surfaceVariant = LightPokeMetaColors.surfaceSubtle,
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
    onPrimary = Color.Black,
    primaryContainer = DarkPokeMetaColors.electricGreenSoft,
    onPrimaryContainer = DarkPokeMetaColors.electricGreenOnSoft,
    secondary = DarkPokeMetaColors.mauve,
    onSecondary = Color.Black,
    secondaryContainer = DarkPokeMetaColors.mauveSoft,
    onSecondaryContainer = DarkPokeMetaColors.mauveOnSoft,
    tertiary = DarkPokeMetaColors.mauve,
    onTertiary = Color.Black,
    background = DarkPokeMetaColors.canvasBg,
    onBackground = DarkPokeMetaColors.textPrimary,
    surface = DarkPokeMetaColors.surfaceCard,
    onSurface = DarkPokeMetaColors.textPrimary,
    surfaceVariant = DarkPokeMetaColors.surfaceElevated,
    onSurfaceVariant = DarkPokeMetaColors.textSecondary,
    outline = DarkPokeMetaColors.hairline,
    outlineVariant = DarkPokeMetaColors.hairline,
    error = DarkPokeMetaColors.critical,
    onError = Color.Black,
    errorContainer = DarkPokeMetaColors.criticalSoft,
    onErrorContainer = DarkPokeMetaColors.critical
)

private val PokeMetaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = SoftChipShape,
    medium = BentoSubCardShape,
    large = BentoCardShape,
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun PokeMetaAppTheme(
    darkTheme: Boolean = false,
    options: DisplayOptions = DisplayOptions(),
    isProActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = ProThemes.resolve(darkTheme = darkTheme, themeId = options.proTheme, isProActive = isProActive)
    val m3Scheme = ProThemes.toM3ColorScheme(palette)

    CompositionLocalProvider(LocalPokeMetaColors provides palette, LocalDisplay provides options) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = PokeMetaTypography,
            shapes = PokeMetaShapes,
            content = content
        )
    }
}
