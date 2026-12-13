package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class PokeMetaColors(
    val isDark: Boolean,
    val canvasBg: Color,
    val surfaceCard: Color,
    val surfaceMuted: Color,
    val surfaceSubtle: Color,
    val hairline: Color,
    val electricGreen: Color,
    val electricGreenVivid: Color,
    val electricGreenSoft: Color,
    val electricGreenOnSoft: Color,
    val mauve: Color,
    val mauveSoft: Color,
    val mauveOnSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val critical: Color,
    val criticalSoft: Color,
    val watch: Color,
    val watchSoft: Color,
    val legal: Color,
    val legalSoft: Color
)

// PokéMeta — Light Mode Default: Warm Editorial Beige + Electric Green + Mauve
val LightPokeMetaColors = PokeMetaColors(
    isDark = false,
    canvasBg = Color(0xFFF5F0E6),
    surfaceCard = Color(0xFFFFFDF8),
    surfaceMuted = Color(0xFFEAE2D3),
    surfaceSubtle = Color(0xFFF0E9DC),
    hairline = Color(0x1E1A1824),
    electricGreen = Color(0xFF00B85C),
    electricGreenVivid = Color(0xFF00E676),
    electricGreenSoft = Color(0xFFDDF7E9),
    electricGreenOnSoft = Color(0xFF065F36),
    mauve = Color(0xFF8B5CF6),
    mauveSoft = Color(0xFFEEE8FE),
    mauveOnSoft = Color(0xFF5B21B6),
    textPrimary = Color(0xFF17161D),
    textSecondary = Color(0xFF544F61),
    textMuted = Color(0xFF8C8598),
    critical = Color(0xFFE11D48),
    criticalSoft = Color(0xFFFFE5EC),
    watch = Color(0xFFD97706),
    watchSoft = Color(0xFFFEF2D8),
    legal = Color(0xFF059669),
    legalSoft = Color(0xFFE0F8EC)
)

// PokéMeta — Soft Dark Mode: Matte Slate-Plum + Electric Green + Mauve + Warm Beige Ink
val DarkPokeMetaColors = PokeMetaColors(
    isDark = true,
    canvasBg = Color(0xFF15141A),
    surfaceCard = Color(0xFF1F1D27),
    surfaceMuted = Color(0xFF2B2836),
    surfaceSubtle = Color(0xFF24212E),
    hairline = Color(0x22F5F0E6),
    electricGreen = Color(0xFF19F082),
    electricGreenVivid = Color(0xFF19F082),
    electricGreenSoft = Color(0xFF133627),
    electricGreenOnSoft = Color(0xFF7AF5B4),
    mauve = Color(0xFFA78BFA),
    mauveSoft = Color(0xFF2C2245),
    mauveOnSoft = Color(0xFFDCCEFF),
    textPrimary = Color(0xFFF5F0E6),
    textSecondary = Color(0xFFB5AEC2),
    textMuted = Color(0xFF807990),
    critical = Color(0xFFFB7185),
    criticalSoft = Color(0xFF3A1825),
    watch = Color(0xFFFBBF24),
    watchSoft = Color(0xFF382912),
    legal = Color(0xFF34D399),
    legalSoft = Color(0xFF143527)
)

// Pokémon Elemental Type Palette (clean editorial saturation for light & soft dark)
val TypeNormal = Color(0xFF9E9D76)
val TypeFire = Color(0xFFEA7A3C)
val TypeWater = Color(0xFF4F8CEB)
val TypeElectric = Color(0xFFE5B81B)
val TypeGrass = Color(0xFF5FB84E)
val TypeIce = Color(0xFF6BC9C6)
val TypeFighting = Color(0xFFD3423C)
val TypePoison = Color(0xFFA652B8)
val TypeGround = Color(0xFFD9A85B)
val TypeFlying = Color(0xFF8D83E8)
val TypePsychic = Color(0xFFEC5B8A)
val TypeBug = Color(0xFF97B322)
val TypeRock = Color(0xFFB89E4A)
val TypeGhost = Color(0xFF7C64B8)
val TypeDragon = Color(0xFF6B5CE7)
val TypeDark = Color(0xFF6E5A4F)
val TypeSteel = Color(0xFF8E9BB0)
val TypeFairy = Color(0xFFE37FB1)
