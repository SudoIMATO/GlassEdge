package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.core.model.GlassThemeId

// Shared Semantic Trading Colors
object SemanticColors {
    val Win = Color(0xFF10B981)
    val WinSoft = Color(0x2610B981)
    val Loss = Color(0xFFFF453A)       // iOS dark-mode vivid crimson
    val LossSoft = Color(0x26FF453A)
    val BreakEven = Color(0xFF8E95A2)
    val BreakEvenSoft = Color(0x248E95A2)
    val Warning = Color(0xFFFF9F0A)    // iOS dark-mode amber
    val WarningSoft = Color(0x24FF9F0A)
    val GradeAPlusStart = Color(0xFFE2E8F0)
    val GradeAPlusEnd = Color(0xFFFDE68A)

    // Taxonomy Badge Colors (crisp, zero heavy purple cast)
    val HtfColor = Color(0xFFE2E8F0)   // Frosted Silver
    val ConfColor = Color(0xFF38BDF8)  // Ice Cyan
    val BonusColor = Color(0xFFFBBF24) // Champagne Gold
    val LiqColor = Color(0xFF10B981)   // Emerald
}

@Immutable
data class GlassPalette(
    val id: GlassThemeId,
    val canvas: Color,
    val glassBase: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val specularHighlight: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val orb1: Color,
    val orb2: Color,
    val orb3: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

object GlassPalettes {
    // Default: True iPhone Liquid Glass Dark Mode (Pure AMOLED + crystal silver/white refraction, ZERO purple)
    val ObsidianAmoled = GlassPalette(
        id = GlassThemeId.OBSIDIAN_AMOLED,
        canvas = Color(0xFF000000),
        glassBase = Color(0x24FFFFFF),       // Ultra-translucent crystal dark fill
        glassElevated = Color(0x36FFFFFF),   // Brighter frosted lens layer
        glassBorder = Color(0x3DFFFFFF),     // Crisp optical white hairline
        specularHighlight = Color(0xFFFFFFFF),
        accentPrimary = Color(0xFFE5E9F0),   // Liquid Chrome Silver
        accentSecondary = Color(0xFF94A3B8), // Cool Titanium
        accentTertiary = Color(0xFFF8FAFC),  // Pure Frost White
        orb1 = Color(0xFF1E293B),            // Subtle slate moonlight
        orb2 = Color(0xFF0F2B24),            // Whisper of deep emerald refraction
        orb3 = Color(0xFF16202C),            // Deep steel mist
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB6BDC8),
        textMuted = Color(0xFF707885)
    )

    val MidnightPrism = GlassPalette(
        id = GlassThemeId.MIDNIGHT_PRISM,
        canvas = Color(0xFF02060B),
        glassBase = Color(0x2088C0FF),
        glassElevated = Color(0x30A5F3FC),
        glassBorder = Color(0x387DD3FC),
        specularHighlight = Color(0xFFE0F2FE),
        accentPrimary = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF7DD3FC),
        accentTertiary = Color(0xFFE0F2FE),
        orb1 = Color(0xFF0C4A6E),
        orb2 = Color(0xFF0F172A),
        orb3 = Color(0xFF115E59),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFAABBD0),
        textMuted = Color(0xFF64748B)
    )

    val EmeraldVault = GlassPalette(
        id = GlassThemeId.EMERALD_VAULT,
        canvas = Color(0xFF030706),
        glassBase = Color(0x1E10B981),
        glassElevated = Color(0x2C34D399),
        glassBorder = Color(0x366EE7B7),
        specularHighlight = Color(0xFFD1FAE5),
        accentPrimary = Color(0xFF10B981),
        accentSecondary = Color(0xFF34D399),
        accentTertiary = Color(0xFFA7F3D0),
        orb1 = Color(0xFF064E3B),
        orb2 = Color(0xFF0F2A27),
        orb3 = Color(0xFF1E293B),
        textPrimary = Color(0xFFF0FDF4),
        textSecondary = Color(0xFF9FB8B0),
        textMuted = Color(0xFF5D766D)
    )

    val GraphiteSmoked = GlassPalette(
        id = GlassThemeId.GRAPHITE_SMOKED,
        canvas = Color(0xFF08090B),
        glassBase = Color(0x26FFFFFF),
        glassElevated = Color(0x38FFFFFF),
        glassBorder = Color(0x42FFFFFF),
        specularHighlight = Color(0xFFFFFFFF),
        accentPrimary = Color(0xFFF1F5F9),
        accentSecondary = Color(0xFFCBD5E1),
        accentTertiary = Color(0xFFFFFFFF),
        orb1 = Color(0xFF27272A),
        orb2 = Color(0xFF18181B),
        orb3 = Color(0xFF334155),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB3B9C5),
        textMuted = Color(0xFF6E7582)
    )

    fun forId(id: GlassThemeId): GlassPalette = when (id) {
        GlassThemeId.OBSIDIAN_AMOLED -> ObsidianAmoled
        GlassThemeId.MIDNIGHT_PRISM -> MidnightPrism
        GlassThemeId.EMERALD_VAULT -> EmeraldVault
        GlassThemeId.GRAPHITE_SMOKED -> GraphiteSmoked
    }
}

val LocalGlassPalette = staticCompositionLocalOf { GlassPalettes.ObsidianAmoled }
