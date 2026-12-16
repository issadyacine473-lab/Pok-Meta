package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.PokemonType

@Immutable
data class PokeMetaColors(
    val isDark: Boolean,
    val canvasBg: Color,
    val canvasBgSecondary: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val surfaceMuted: Color,
    val surfaceSubtle: Color,
    val hairline: Color,
    val borderGlow: Color,
    // PokéMeta Signature Emerald (Uber Eats clarity)
    val electricGreen: Color,
    val electricGreenDeep: Color,
    val electricGreenVivid: Color,
    val electricGreenSoft: Color,
    val electricGreenOnSoft: Color,
    // Violet from the PokéMeta shield
    val mauve: Color,
    val mauveDeep: Color,
    val mauveVivid: Color,
    val mauveSoft: Color,
    val mauveOnSoft: Color,
    val aiSurfaceStart: Color,
    val aiSurfaceMid: Color,
    val aiSurfaceEnd: Color,
    val aiBorder: Color,
    // High-contrast Uber Base Typography & Monochrome Primary CTA
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val buttonPrimaryBg: Color,
    val buttonPrimaryFg: Color,
    // Semantic Indicators
    val critical: Color,
    val criticalSoft: Color,
    val legal: Color,
    val legalSoft: Color
) {
    // Advisory states follow the brand. Critical problems keep their own signal.
    val watch: Color get() = mauve
    val watchSoft: Color get() = mauveSoft
    // Signature metallic gold for PokéMeta Pro emblem and badges
    val proGold: Color get() = if (isDark) Color(0xFFF5C451) else Color(0xFFC99210)
    val proGoldSoft: Color get() = if (isDark) Color(0xFF2B2312) else Color(0xFFFCF4DF)
    val proGoldOnSoft: Color get() = if (isDark) Color(0xFFFFDE8A) else Color(0xFF855D00)
}

// Uber / Uber Eats Base Light Mode: Pure White Canvas + #F6F6F6 Flat Surfaces + Pitch Black Ink & CTA + Crisp Emerald
val LightPokeMetaColors = PokeMetaColors(
    isDark = false,
    canvasBg = Color(0xFFF6F6F8),
    canvasBgSecondary = Color(0xFFF6F6F6),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF6F6F6),
    surfaceMuted = Color(0xFFEEEEEE),
    surfaceSubtle = Color(0xFFF3F3F3),
    hairline = Color(0xFFE9E9ED),
    borderGlow = Color(0xFFE0E0E0),
    electricGreen = Color(0xFF007D59),
    electricGreenDeep = Color(0xFF007D59),
    electricGreenVivid = Color(0xFF22D59A),
    electricGreenSoft = Color(0xFFE6F7EF),
    electricGreenOnSoft = Color(0xFF03543F),
    mauve = Color(0xFF703891),
    mauveDeep = Color(0xFF502568),
    mauveVivid = Color(0xFF9454B9),
    mauveSoft = Color(0xFFF2EDF7),
    mauveOnSoft = Color(0xFF5F2A7D),
    aiSurfaceStart = Color(0xFF101010),
    aiSurfaceMid = Color(0xFF111111),
    aiSurfaceEnd = Color(0xFF1A1526),
    aiBorder = Color(0xFF262626),
    textPrimary = Color(0xFF101010),
    textSecondary = Color(0xFF606268),
    textMuted = Color(0xFF656570),
    buttonPrimaryBg = Color(0xFF101010),
    buttonPrimaryFg = Color(0xFFFFFFFF),
    critical = Color(0xFFB92443),
    criticalSoft = Color(0xFFFCEEF2),
    legal = Color(0xFF007D59),
    legalSoft = Color(0xFFE6F7EF)
)

// Uber / Uber Eats Base Dark Mode: True OLED Black + #141414 Cards + Crisp White Ink & CTA + Emerald
val DarkPokeMetaColors = PokeMetaColors(
    isDark = true,
    canvasBg = Color(0xFF0E0E10),
    canvasBgSecondary = Color(0xFF0E0E0E),
    surfaceCard = Color(0xFF1C1C1E),
    surfaceElevated = Color(0xFF1C1C1C),
    surfaceMuted = Color(0xFF262626),
    surfaceSubtle = Color(0xFF1C1C1C),
    hairline = Color(0xFF303035),
    borderGlow = Color(0xFF333333),
    electricGreen = Color(0xFF22D59A),
    electricGreenDeep = Color(0xFF059669),
    electricGreenVivid = Color(0xFF10E07D),
    electricGreenSoft = Color(0xFF0A2A1C),
    electricGreenOnSoft = Color(0xFF6EE7B7),
    mauve = Color(0xFFD4A2F7),
    mauveDeep = Color(0xFF703891),
    mauveVivid = Color(0xFFD0A3E9),
    mauveSoft = Color(0xFF2C2036),
    mauveOnSoft = Color(0xFFE9CFFB),
    aiSurfaceStart = Color(0xFF141414),
    aiSurfaceMid = Color(0xFF1A1426),
    aiSurfaceEnd = Color(0xFF24173E),
    aiBorder = Color(0xFF303035),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFADADB5),
    textMuted = Color(0xFF9A9AA2),
    buttonPrimaryBg = Color(0xFFFFFFFF),
    buttonPrimaryFg = Color(0xFF101010),
    critical = Color(0xFFFF93A6),
    criticalSoft = Color(0xFF381821),
    legal = Color(0xFF22D59A),
    legalSoft = Color(0xFF0A2A1C)
)

// Official Saturated Pokémon Elemental Type Palette
val TypeNormal = Color(0xFF919AA2)
val TypeFire = Color(0xFFFF6B2B)
val TypeWater = Color(0xFF2980F3)
val TypeElectric = Color(0xFFF2B705)
val TypeGrass = Color(0xFF28B857)
val TypeIce = Color(0xFF36C2CF)
val TypeFighting = Color(0xFFDC3545)
val TypePoison = Color(0xFFA040D6)
val TypeGround = Color(0xFFD68232)
val TypeFlying = Color(0xFF6B8AE8)
val TypePsychic = Color(0xFFF54B84)
val TypeBug = Color(0xFF84BD1B)
val TypeRock = Color(0xFFC09E42)
val TypeGhost = Color(0xFF6948C4)
val TypeDragon = Color(0xFF4757EB)
val TypeDark = Color(0xFF52475E)
val TypeSteel = Color(0xFF5D89A3)
val TypeFairy = Color(0xFFEC62B1)

// Keep type badges canonical while using cool tones for large cover surfaces.
internal val PokemonType.coverColor: Color
    get() = when (this) {
        PokemonType.FIRE -> Color(0xFF9F61AE)
        PokemonType.ELECTRIC -> Color(0xFF74BA9A)
        PokemonType.GROUND -> Color(0xFF8B799F)
        PokemonType.ROCK -> Color(0xFF73A5A0)
        else -> color
    }

fun elementalCardGradient(
    primary: PokemonType,
    secondary: PokemonType? = null,
    isDark: Boolean = false
): List<Color> {
    val c1 = primary.coverColor
    val c2 = secondary?.coverColor ?: shiftElementalAccent(primary)
    return if (isDark) {
        listOf(c1.darken(0.55f), c2.darken(0.72f))
    } else {
        listOf(c1.lighten(0.86f), c2.lighten(0.90f))
    }
}

internal fun shiftElementalAccent(type: PokemonType): Color = when (type) {
    PokemonType.FIRE -> Color(0xFF703891)
    PokemonType.WATER -> Color(0xFF1452C9)
    PokemonType.GRASS -> Color(0xFF0B9E58)
    PokemonType.ELECTRIC -> Color(0xFF007D59)
    PokemonType.ICE -> Color(0xFF2A8CF0)
    PokemonType.FIGHTING -> Color(0xFFB51B3A)
    PokemonType.POISON -> Color(0xFF6D22B8)
    PokemonType.GROUND -> Color(0xFF58376C)
    PokemonType.FLYING -> Color(0xFF4762D9)
    PokemonType.PSYCHIC -> Color(0xFFD92B7C)
    PokemonType.BUG -> Color(0xFF4E9E1F)
    PokemonType.ROCK -> Color(0xFF36605D)
    PokemonType.GHOST -> Color(0xFF432794)
    PokemonType.DRAGON -> Color(0xFF7B3DF5)
    PokemonType.DARK -> Color(0xFF2B2438)
    PokemonType.STEEL -> Color(0xFF3A607A)
    PokemonType.FAIRY -> Color(0xFFD43F9E)
    PokemonType.NORMAL -> Color(0xFF6A7080)
}

fun Color.darken(factor: Float): Color {
    val keep = (1f - factor).coerceIn(0f, 1f)
    return Color(
        red = (red * keep).coerceIn(0f, 1f),
        green = (green * keep).coerceIn(0f, 1f),
        blue = (blue * keep).coerceIn(0f, 1f),
        alpha = alpha
    )
}

fun Color.lighten(factor: Float): Color {
    val f = factor.coerceIn(0f, 1f)
    return Color(
        red = (red + (1f - red) * f).coerceIn(0f, 1f),
        green = (green + (1f - green) * f).coerceIn(0f, 1f),
        blue = (blue + (1f - blue) * f).coerceIn(0f, 1f),
        alpha = alpha
    )
}

fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}
