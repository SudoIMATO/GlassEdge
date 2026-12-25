package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.core.model.GlassThemeId

// Shared Semantic Trading Colors
object SemanticColors {
    val Win = Color(0xFF10B981)
    val WinSoft = Color(0x2810B981)
    val Loss = Color(0xFFEF4444)
    val LossSoft = Color(0x28EF4444)
    val BreakEven = Color(0xFF64748B)
    val BreakEvenSoft = Color(0x2864748B)
    val Warning = Color(0xFFF59E0B)
    val WarningSoft = Color(0x28F59E0B)
    val GradeAPlusStart = Color(0xFFA78BFA)
    val GradeAPlusEnd = Color(0xFFFDE68A)

    // Taxonomy Badge Colors
    val HtfColor = Color(0xFF8B5CF6)
    val ConfColor = Color(0xFF22D3EE)
    val BonusColor = Color(0xFFF59E0B)
    val LiqColor = Color(0xFF10B981)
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
    val ObsidianAmoled = GlassPalette(
        id = GlassThemeId.OBSIDIAN_AMOLED,
        canvas = Color(0xFF000000),
        glassBase = Color(0xCC0A0A10),
        glassElevated = Color(0xDE111119),
        glassBorder = Color(0x26C4B5FD),
        specularHighlight = Color(0xFFDDD6FE),
        accentPrimary = Color(0xFF8B5CF6),
        accentSecondary = Color(0xFFA78BFA),
        accentTertiary = Color(0xFFC4B5FD),
        orb1 = Color(0xFF4C1D95),
        orb2 = Color(0xFF1E1B4B),
        orb3 = Color(0xFF064E3B),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFB4B8CC),
        textMuted = Color(0xFF6B7280)
    )

    val MidnightPrism = GlassPalette(
        id = GlassThemeId.MIDNIGHT_PRISM,
        canvas = Color(0xFF05070E),
        glassBase = Color(0xCC0A1020),
        glassElevated = Color(0xDE111A30),
        glassBorder = Color(0x2822D3EE),
        specularHighlight = Color(0xFFA5F3FC),
        accentPrimary = Color(0xFF22D3EE),
        accentSecondary = Color(0xFF818CF8),
        accentTertiary = Color(0xFF67E8F9),
        orb1 = Color(0xFF164E63),
        orb2 = Color(0xFF312E81),
        orb3 = Color(0xFF0C4A6E),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFAEBAD0),
        textMuted = Color(0xFF64748B)
    )

    val EmeraldVault = GlassPalette(
        id = GlassThemeId.EMERALD_VAULT,
        canvas = Color(0xFF060A09),
        glassBase = Color(0xCC091412),
        glassElevated = Color(0xDE0E1E1A),
        glassBorder = Color(0x2634D399),
        specularHighlight = Color(0xFFA7F3D0),
        accentPrimary = Color(0xFF10B981),
        accentSecondary = Color(0xFF34D399),
        accentTertiary = Color(0xFF6EE7B7),
        orb1 = Color(0xFF065F46),
        orb2 = Color(0xFF115E59),
        orb3 = Color(0xFF1E293B),
        textPrimary = Color(0xFFF0FDF4),
        textSecondary = Color(0xFF9FB8B0),
        textMuted = Color(0xFF5D766D)
    )

    val GraphiteSmoked = GlassPalette(
        id = GlassThemeId.GRAPHITE_SMOKED,
        canvas = Color(0xFF0C0D12),
        glassBase = Color(0xCC14161E),
        glassElevated = Color(0xDE1D202A),
        glassBorder = Color(0x29FFFFFF),
        specularHighlight = Color(0xFFF1F5F9),
        accentPrimary = Color(0xFFCBD5E1),
        accentSecondary = Color(0xFF94A3B8),
        accentTertiary = Color(0xFFE2E8F0),
        orb1 = Color(0xFF334155),
        orb2 = Color(0xFF1F2937),
        orb3 = Color(0xFF3F3F46),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFAEB6C4),
        textMuted = Color(0xFF6B7280)
    )

    fun forId(id: GlassThemeId): GlassPalette = when (id) {
        GlassThemeId.OBSIDIAN_AMOLED -> ObsidianAmoled
        GlassThemeId.MIDNIGHT_PRISM -> MidnightPrism
        GlassThemeId.EMERALD_VAULT -> EmeraldVault
        GlassThemeId.GRAPHITE_SMOKED -> GraphiteSmoked
    }
}

val LocalGlassPalette = staticCompositionLocalOf { GlassPalettes.ObsidianAmoled }
