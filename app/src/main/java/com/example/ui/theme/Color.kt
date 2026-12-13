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
    // Signature Emerald Identity
    val electricGreen: Color,
    val electricGreenDeep: Color,
    val electricGreenVivid: Color,
    val electricGreenSoft: Color,
    val electricGreenOnSoft: Color,
    // Futuristic Violet AI Identity
    val mauve: Color,
    val mauveDeep: Color,
    val mauveVivid: Color,
    val mauveSoft: Color,
    val mauveOnSoft: Color,
    val aiSurfaceStart: Color,
    val aiSurfaceMid: Color,
    val aiSurfaceEnd: Color,
    val aiBorder: Color,
    // High-contrast Typography
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    // Semantic Indicators
    val critical: Color,
    val criticalSoft: Color,
    val watch: Color,
    val watchSoft: Color,
    val legal: Color,
    val legalSoft: Color
)

// PokéMeta Pro — Rich Light Mode: Cool Stadium Pearl-Mist + Deep Emerald + Cosmic Violet AI
val LightPokeMetaColors = PokeMetaColors(
    isDark = false,
    canvasBg = Color(0xFFEAF1F0),
    canvasBgSecondary = Color(0xFFE1EAEB),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF6FAFA),
    surfaceMuted = Color(0xFFDCE7E5),
    surfaceSubtle = Color(0xFFF0F6F5),
    hairline = Color(0x200B1F1A),
    borderGlow = Color(0x4500B86B),
    electricGreen = Color(0xFF00A862),
    electricGreenDeep = Color(0xFF047857),
    electricGreenVivid = Color(0xFF00E082),
    electricGreenSoft = Color(0xFFD1FAE5),
    electricGreenOnSoft = Color(0xFF065F46),
    mauve = Color(0xFF7C3AED),
    mauveDeep = Color(0xFF4C1D95),
    mauveVivid = Color(0xFFA855F7),
    mauveSoft = Color(0xFFEDE9FE),
    mauveOnSoft = Color(0xFF5B21B6),
    aiSurfaceStart = Color(0xFF1A0B3B),
    aiSurfaceMid = Color(0xFF351478),
    aiSurfaceEnd = Color(0xFF5B21B6),
    aiBorder = Color(0x80A855F7),
    textPrimary = Color(0xFF0C1519),
    textSecondary = Color(0xFF3F5059),
    textMuted = Color(0xFF6B7F88),
    critical = Color(0xFFE11D48),
    criticalSoft = Color(0xFFFFE4E9),
    watch = Color(0xFFD97706),
    watchSoft = Color(0xFFFEF3C7),
    legal = Color(0xFF059669),
    legalSoft = Color(0xFFD1FAE5)
)

// PokéMeta Pro — Immersive Esports Dark Mode: Deep Obsidian-Teal + Luminous Emerald + Neon Violet AI
val DarkPokeMetaColors = PokeMetaColors(
    isDark = true,
    canvasBg = Color(0xFF090E13),
    canvasBgSecondary = Color(0xFF0E161E),
    surfaceCard = Color(0xFF121C25),
    surfaceElevated = Color(0xFF182531),
    surfaceMuted = Color(0xFF1E2D3B),
    surfaceSubtle = Color(0xFF16222D),
    hairline = Color(0x28E2F5EE),
    borderGlow = Color(0x5500F08E),
    electricGreen = Color(0xFF00DF82),
    electricGreenDeep = Color(0xFF059669),
    electricGreenVivid = Color(0xFF2BFFAA),
    electricGreenSoft = Color(0xFF0B3224),
    electricGreenOnSoft = Color(0xFF6EE7B7),
    mauve = Color(0xFF9B6BFF),
    mauveDeep = Color(0xFF6D28D9),
    mauveVivid = Color(0xFFC084FC),
    mauveSoft = Color(0xFF28184A),
    mauveOnSoft = Color(0xFFE9D5FF),
    aiSurfaceStart = Color(0xFF14092E),
    aiSurfaceMid = Color(0xFF28105C),
    aiSurfaceEnd = Color(0xFF4C1D95),
    aiBorder = Color(0x99C084FC),
    textPrimary = Color(0xFFF3F8F7),
    textSecondary = Color(0xFFA7BCC4),
    textMuted = Color(0xFF6F8791),
    critical = Color(0xFFFF5C7C),
    criticalSoft = Color(0xFF3E1220),
    watch = Color(0xFFFBBF24),
    watchSoft = Color(0xFF3A280B),
    legal = Color(0xFF10B981),
    legalSoft = Color(0xFF0B3224)
)

// Rich, Saturated Official Pokémon Elemental Type Palette
val TypeNormal = Color(0xFF9498A0)
val TypeFire = Color(0xFFFF6B2B)
val TypeWater = Color(0xFF2980F3)
val TypeElectric = Color(0xFFF5B700)
val TypeGrass = Color(0xFF2BC45E)
val TypeIce = Color(0xFF38C9D4)
val TypeFighting = Color(0xFFE03549)
val TypePoison = Color(0xFFA842DB)
val TypeGround = Color(0xFFD98736)
val TypeFlying = Color(0xFF6F8DF8)
val TypePsychic = Color(0xFFFF4F8B)
val TypeBug = Color(0xFF8CC41E)
val TypeRock = Color(0xFFC4A246)
val TypeGhost = Color(0xFF6D4CC9)
val TypeDragon = Color(0xFF4C5CF5)
val TypeDark = Color(0xFF564B63)
val TypeSteel = Color(0xFF608EA8)
val TypeFairy = Color(0xFFF565B8)

/**
 * Returns a rich, cohesive elemental gradient pair (start, end) for Pokémon showcase cards,
 * matching official modern Pokémon visual identity without losing legibility.
 */
fun elementalCardGradient(
    primary: PokemonType,
    secondary: PokemonType? = null,
    isDark: Boolean = false
): List<Color> {
    val c1 = primary.color
    val c2 = secondary?.color ?: shiftElementalAccent(primary)
    return if (isDark) {
        listOf(
            c1.darken(0.45f),
            c2.darken(0.62f),
            Color(0xFF121C25)
        )
    } else {
        listOf(
            c1,
            lerpColor(c1, c2, 0.55f),
            c2.darken(0.18f)
        )
    }
}

private fun shiftElementalAccent(type: PokemonType): Color = when (type) {
    PokemonType.FIRE -> Color(0xFFFF9E2C)
    PokemonType.WATER -> Color(0xFF1452C9)
    PokemonType.GRASS -> Color(0xFF0B9E58)
    PokemonType.ELECTRIC -> Color(0xFFFF8F00)
    PokemonType.ICE -> Color(0xFF2A8CF0)
    PokemonType.FIGHTING -> Color(0xFFB51B3A)
    PokemonType.POISON -> Color(0xFF6D22B8)
    PokemonType.GROUND -> Color(0xFFA85B24)
    PokemonType.FLYING -> Color(0xFF4762D9)
    PokemonType.PSYCHIC -> Color(0xFFD92B7C)
    PokemonType.BUG -> Color(0xFF4E9E1F)
    PokemonType.ROCK -> Color(0xFF8F6B29)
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
