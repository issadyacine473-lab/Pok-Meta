package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeId
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * 7 Original PokéMeta Pro Themes + Print Edition palette for A4 PDF Reports.
 * Every theme preserves the PokéMeta strategic terminal visual DNA with WCAG AA/AAA text contrast.
 */
object ProThemes {

    val EmeraldPro = PokeMetaColors(
        isDark = true,
        canvasBg = Color(0xFF070C0A),
        canvasBgSecondary = Color(0xFF0B1310),
        surfaceCard = Color(0xFF111B17),
        surfaceElevated = Color(0xFF16241F),
        surfaceMuted = Color(0xFF1C2D26),
        surfaceSubtle = Color(0xFF121E19),
        hairline = Color(0xFF233830),
        borderGlow = Color(0xFF2B4B3F),
        electricGreen = Color(0xFF1CE09A),
        electricGreenDeep = Color(0xFF059669),
        electricGreenVivid = Color(0xFF34F5B1),
        electricGreenSoft = Color(0xFF0A2A1E),
        electricGreenOnSoft = Color(0xFF86F7CE),
        mauve = Color(0xFFC4A0F8),
        mauveDeep = Color(0xFF6B3AA0),
        mauveVivid = Color(0xFFD7BAFF),
        mauveSoft = Color(0xFF221A31),
        mauveOnSoft = Color(0xFFE5D2FF),
        aiSurfaceStart = Color(0xFF0C1612),
        aiSurfaceMid = Color(0xFF10211B),
        aiSurfaceEnd = Color(0xFF172D25),
        aiBorder = Color(0xFF244337),
        textPrimary = Color(0xFFF3FAF7),
        textSecondary = Color(0xFFA9BEB5),
        textMuted = Color(0xFF89A197),
        buttonPrimaryBg = Color(0xFF1CE09A),
        buttonPrimaryFg = Color(0xFF051A12),
        critical = Color(0xFFFF8CA1),
        criticalSoft = Color(0xFF36161E),
        legal = Color(0xFF1CE09A),
        legalSoft = Color(0xFF0A2A1E)
    )

    val Obsidian = PokeMetaColors(
        isDark = true,
        canvasBg = Color(0xFF060607),
        canvasBgSecondary = Color(0xFF0C0C0E),
        surfaceCard = Color(0xFF141417),
        surfaceElevated = Color(0xFF1C1C20),
        surfaceMuted = Color(0xFF25252A),
        surfaceSubtle = Color(0xFF17171B),
        hairline = Color(0xFF2E2E35),
        borderGlow = Color(0xFF3F3F47),
        electricGreen = Color(0xFFE4E8EE),
        electricGreenDeep = Color(0xFF9CA3AF),
        electricGreenVivid = Color(0xFFFFFFFF),
        electricGreenSoft = Color(0xFF222429),
        electricGreenOnSoft = Color(0xFFF3F4F6),
        mauve = Color(0xFF9DE5C8),
        mauveDeep = Color(0xFF10B981),
        mauveVivid = Color(0xFFBDF2DD),
        mauveSoft = Color(0xFF142620),
        mauveOnSoft = Color(0xFFC6F6E2),
        aiSurfaceStart = Color(0xFF0F0F12),
        aiSurfaceMid = Color(0xFF16161B),
        aiSurfaceEnd = Color(0xFF1F2027),
        aiBorder = Color(0xFF32333B),
        textPrimary = Color(0xFFFAFAFC),
        textSecondary = Color(0xFFB4B6C0),
        textMuted = Color(0xFF9396A2),
        buttonPrimaryBg = Color(0xFFFFFFFF),
        buttonPrimaryFg = Color(0xFF09090B),
        critical = Color(0xFFFF8FA3),
        criticalSoft = Color(0xFF38161E),
        legal = Color(0xFF34D399),
        legalSoft = Color(0xFF0B291E)
    )

    val Sapphire = PokeMetaColors(
        isDark = true,
        canvasBg = Color(0xFF070C17),
        canvasBgSecondary = Color(0xFF0B1222),
        surfaceCard = Color(0xFF111B2E),
        surfaceElevated = Color(0xFF17243D),
        surfaceMuted = Color(0xFF1E2F4F),
        surfaceSubtle = Color(0xFF142036),
        hairline = Color(0xFF243759),
        borderGlow = Color(0xFF324D7A),
        electricGreen = Color(0xFF4DA3FF),
        electricGreenDeep = Color(0xFF2563EB),
        electricGreenVivid = Color(0xFF7CC0FF),
        electricGreenSoft = Color(0xFF0F2544),
        electricGreenOnSoft = Color(0xFFB5DAFF),
        mauve = Color(0xFF5EEAD4),
        mauveDeep = Color(0xFF0D9488),
        mauveVivid = Color(0xFF99F6E4),
        mauveSoft = Color(0xFF0E2B2E),
        mauveOnSoft = Color(0xFFA7F3EE),
        aiSurfaceStart = Color(0xFF0D1628),
        aiSurfaceMid = Color(0xFF13203B),
        aiSurfaceEnd = Color(0xFF1A2D52),
        aiBorder = Color(0xFF2A4270),
        textPrimary = Color(0xFFF2F7FF),
        textSecondary = Color(0xFFA7B8D4),
        textMuted = Color(0xFF889DBE),
        buttonPrimaryBg = Color(0xFF4DA3FF),
        buttonPrimaryFg = Color(0xFF041428),
        critical = Color(0xFFFF8EA5),
        criticalSoft = Color(0xFF391622),
        legal = Color(0xFF38E2B0),
        legalSoft = Color(0xFF0B2B25)
    )

    val Crimson = PokeMetaColors(
        isDark = true,
        canvasBg = Color(0xFF11080B),
        canvasBgSecondary = Color(0xFF180C10),
        surfaceCard = Color(0xFF201216),
        surfaceElevated = Color(0xFF2A181E),
        surfaceMuted = Color(0xFF361F27),
        surfaceSubtle = Color(0xFF241419),
        hairline = Color(0xFF442630),
        borderGlow = Color(0xFF5E3442),
        electricGreen = Color(0xFFFF5E7E),
        electricGreenDeep = Color(0xFFE11D48),
        electricGreenVivid = Color(0xFFFF849D),
        electricGreenSoft = Color(0xFF3A121D),
        electricGreenOnSoft = Color(0xFFFFB7C6),
        mauve = Color(0xFFFBBF24),
        mauveDeep = Color(0xFFD97706),
        mauveVivid = Color(0xFFFDE68A),
        mauveSoft = Color(0xFF35240B),
        mauveOnSoft = Color(0xFFFDE68A),
        aiSurfaceStart = Color(0xFF1C0E13),
        aiSurfaceMid = Color(0xFF28131B),
        aiSurfaceEnd = Color(0xFF361924),
        aiBorder = Color(0xFF522A37),
        textPrimary = Color(0xFFFFF5F7),
        textSecondary = Color(0xFFD3B0B9),
        textMuted = Color(0xFFB38E98),
        buttonPrimaryBg = Color(0xFFFF5E7E),
        buttonPrimaryFg = Color(0xFF1F060C),
        critical = Color(0xFFFF9090),
        criticalSoft = Color(0xFF421515),
        legal = Color(0xFF34D399),
        legalSoft = Color(0xFF0E2B20)
    )

    val Amethyst = PokeMetaColors(
        isDark = true,
        canvasBg = Color(0xFF0C0814),
        canvasBgSecondary = Color(0xFF120C1E),
        surfaceCard = Color(0xFF191229),
        surfaceElevated = Color(0xFF221836),
        surfaceMuted = Color(0xFF2C2045),
        surfaceSubtle = Color(0xFF1D152E),
        hairline = Color(0xFF392B57),
        borderGlow = Color(0xFF4F3C78),
        electricGreen = Color(0xFFC88CFF),
        electricGreenDeep = Color(0xFF9333EA),
        electricGreenVivid = Color(0xFFDDB5FF),
        electricGreenSoft = Color(0xFF2A1845),
        electricGreenOnSoft = Color(0xFFEBD6FF),
        mauve = Color(0xFF38E2B0),
        mauveDeep = Color(0xFF059669),
        mauveVivid = Color(0xFF6EE7B7),
        mauveSoft = Color(0xFF0F2B24),
        mauveOnSoft = Color(0xFFA7F3D0),
        aiSurfaceStart = Color(0xFF150E24),
        aiSurfaceMid = Color(0xFF1F1435),
        aiSurfaceEnd = Color(0xFF2D1B4D),
        aiBorder = Color(0xFF47336D),
        textPrimary = Color(0xFFF8F5FF),
        textSecondary = Color(0xFFC0B3D8),
        textMuted = Color(0xFF9F91BC),
        buttonPrimaryBg = Color(0xFFC88CFF),
        buttonPrimaryFg = Color(0xFF170826),
        critical = Color(0xFFFF90A8),
        criticalSoft = Color(0xFF3B1623),
        legal = Color(0xFF38E2B0),
        legalSoft = Color(0xFF0F2B24)
    )

    val Titanium = PokeMetaColors(
        isDark = true,
        canvasBg = Color(0xFF0E1114),
        canvasBgSecondary = Color(0xFF13171B),
        surfaceCard = Color(0xFF1A2026),
        surfaceElevated = Color(0xFF222A32),
        surfaceMuted = Color(0xFF2B353F),
        surfaceSubtle = Color(0xFF1D242B),
        hairline = Color(0xFF36424F),
        borderGlow = Color(0xFF4A5A6B),
        electricGreen = Color(0xFF38DEC9),
        electricGreenDeep = Color(0xFF0D9488),
        electricGreenVivid = Color(0xFF6FF0E0),
        electricGreenSoft = Color(0xFF102D2B),
        electricGreenOnSoft = Color(0xFFA8F7ED),
        mauve = Color(0xFFB4C5D6),
        mauveDeep = Color(0xFF64748B),
        mauveVivid = Color(0xFFD6E2EE),
        mauveSoft = Color(0xFF232C36),
        mauveOnSoft = Color(0xFFE2EBF4),
        aiSurfaceStart = Color(0xFF141A20),
        aiSurfaceMid = Color(0xFF1B232B),
        aiSurfaceEnd = Color(0xFF24303B),
        aiBorder = Color(0xFF3B4A58),
        textPrimary = Color(0xFFF4F7FA),
        textSecondary = Color(0xFFAEBCC9),
        textMuted = Color(0xFF8F9FAD),
        buttonPrimaryBg = Color(0xFF38DEC9),
        buttonPrimaryFg = Color(0xFF051C19),
        critical = Color(0xFFFF91A4),
        criticalSoft = Color(0xFF3A1820),
        legal = Color(0xFF38DEC9),
        legalSoft = Color(0xFF102D2B)
    )

    val Solar = PokeMetaColors(
        isDark = true,
        canvasBg = Color(0xFF110E08),
        canvasBgSecondary = Color(0xFF18130B),
        surfaceCard = Color(0xFF211B10),
        surfaceElevated = Color(0xFF2B2315),
        surfaceMuted = Color(0xFF362C1A),
        surfaceSubtle = Color(0xFF241E12),
        hairline = Color(0xFF473A22),
        borderGlow = Color(0xFF63502E),
        electricGreen = Color(0xFFF6B73C),
        electricGreenDeep = Color(0xFFD97706),
        electricGreenVivid = Color(0xFFFCD36B),
        electricGreenSoft = Color(0xFF36260B),
        electricGreenOnSoft = Color(0xFFFDE49C),
        mauve = Color(0xFF4ADEA8),
        mauveDeep = Color(0xFF059669),
        mauveVivid = Color(0xFF86EFCE),
        mauveSoft = Color(0xFF102B20),
        mauveOnSoft = Color(0xFFB2F5DD),
        aiSurfaceStart = Color(0xFF1B150B),
        aiSurfaceMid = Color(0xFF261E10),
        aiSurfaceEnd = Color(0xFF342814),
        aiBorder = Color(0xFF544324),
        textPrimary = Color(0xFFFFFAF0),
        textSecondary = Color(0xFFD4C5A8),
        textMuted = Color(0xFFB4A383),
        buttonPrimaryBg = Color(0xFFF6B73C),
        buttonPrimaryFg = Color(0xFF1F1503),
        critical = Color(0xFFFF8F9E),
        criticalSoft = Color(0xFF3B171E),
        legal = Color(0xFF4ADEA8),
        legalSoft = Color(0xFF102B20)
    )

    /** High-contrast crisp light edition optimized for A4 PDF printing. */
    val PrintEdition = LightPokeMetaColors.copy(
        canvasBg = Color(0xFFFFFFFF),
        canvasBgSecondary = Color(0xFFF7F8FA),
        surfaceCard = Color(0xFFF9FAFB),
        surfaceElevated = Color(0xFFF2F4F7),
        hairline = Color(0xFFD7DCE2),
        textPrimary = Color(0xFF0D1117),
        textSecondary = Color(0xFF3C4450),
        textMuted = Color(0xFF57606A),
        electricGreen = Color(0xFF006B4C),
        electricGreenDeep = Color(0xFF00553C),
        electricGreenSoft = Color(0xFFE7F6EF),
        electricGreenOnSoft = Color(0xFF024B36)
    )

    fun resolve(darkTheme: Boolean, themeId: AppThemeId, isProActive: Boolean): PokeMetaColors {
        if (!isProActive || themeId == AppThemeId.DEFAULT) {
            return if (darkTheme) DarkPokeMetaColors else LightPokeMetaColors
        }
        return forThemeId(themeId)
    }

    fun forThemeId(themeId: AppThemeId): PokeMetaColors = when (themeId) {
        AppThemeId.DEFAULT -> DarkPokeMetaColors
        AppThemeId.EMERALD_PRO -> EmeraldPro
        AppThemeId.OBSIDIAN -> Obsidian
        AppThemeId.SAPPHIRE -> Sapphire
        AppThemeId.CRIMSON -> Crimson
        AppThemeId.AMETHYST -> Amethyst
        AppThemeId.TITANIUM -> Titanium
        AppThemeId.SOLAR -> Solar
    }

    fun toM3ColorScheme(c: PokeMetaColors): ColorScheme = if (c.isDark) {
        darkColorScheme(
            primary = c.electricGreen,
            onPrimary = c.buttonPrimaryFg,
            primaryContainer = c.electricGreenSoft,
            onPrimaryContainer = c.electricGreenOnSoft,
            secondary = c.mauve,
            onSecondary = c.canvasBg,
            secondaryContainer = c.mauveSoft,
            onSecondaryContainer = c.mauveOnSoft,
            tertiary = c.mauve,
            onTertiary = c.canvasBg,
            background = c.canvasBg,
            onBackground = c.textPrimary,
            surface = c.surfaceCard,
            onSurface = c.textPrimary,
            surfaceVariant = c.surfaceElevated,
            onSurfaceVariant = c.textSecondary,
            outline = c.hairline,
            outlineVariant = c.hairline,
            error = c.critical,
            onError = c.canvasBg,
            errorContainer = c.criticalSoft,
            onErrorContainer = c.critical
        )
    } else {
        lightColorScheme(
            primary = c.electricGreen,
            onPrimary = Color.White,
            primaryContainer = c.electricGreenSoft,
            onPrimaryContainer = c.electricGreenOnSoft,
            secondary = c.mauve,
            onSecondary = Color.White,
            secondaryContainer = c.mauveSoft,
            onSecondaryContainer = c.mauveOnSoft,
            tertiary = c.mauve,
            onTertiary = Color.White,
            background = c.canvasBg,
            onBackground = c.textPrimary,
            surface = c.surfaceCard,
            onSurface = c.textPrimary,
            surfaceVariant = c.surfaceSubtle,
            onSurfaceVariant = c.textSecondary,
            outline = c.hairline,
            outlineVariant = c.hairline,
            error = c.critical,
            onError = Color.White,
            errorContainer = c.criticalSoft,
            onErrorContainer = c.critical
        )
    }

    /** WCAG 2.1 contrast ratio helper (1.0 .. 21.0) used to enforce AA/AAA accessibility. */
    fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double =
            if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
