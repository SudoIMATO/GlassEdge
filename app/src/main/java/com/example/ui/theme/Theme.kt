package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.GlassThemeId

val GlassEdgeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GlassEdgeTheme(
    themeId: GlassThemeId = GlassThemeId.OBSIDIAN_AMOLED,
    content: @Composable () -> Unit
) {
    val target = GlassPalettes.forId(themeId)
    val spec = tween<Color>(durationMillis = 420)

    val canvas by animateColorAsState(target.canvas, spec, label = "canvas")
    val glassBase by animateColorAsState(target.glassBase, spec, label = "glassBase")
    val glassElevated by animateColorAsState(target.glassElevated, spec, label = "glassElevated")
    val accentPrimary by animateColorAsState(target.accentPrimary, spec, label = "accentPrimary")
    val accentSecondary by animateColorAsState(target.accentSecondary, spec, label = "accentSecondary")
    val orb1 by animateColorAsState(target.orb1, spec, label = "orb1")
    val orb2 by animateColorAsState(target.orb2, spec, label = "orb2")
    val orb3 by animateColorAsState(target.orb3, spec, label = "orb3")

    val animatedPalette = target.copy(
        canvas = canvas,
        glassBase = glassBase,
        glassElevated = glassElevated,
        accentPrimary = accentPrimary,
        accentSecondary = accentSecondary,
        orb1 = orb1,
        orb2 = orb2,
        orb3 = orb3
    )

    val isBrightAccent = animatedPalette.id == GlassThemeId.OBSIDIAN_AMOLED ||
        animatedPalette.id == GlassThemeId.GRAPHITE_SMOKED

    val m3Scheme = darkColorScheme(
        primary = animatedPalette.accentPrimary,
        onPrimary = if (isBrightAccent) Color(0xFF0A0C10) else Color.White,
        secondary = animatedPalette.accentSecondary,
        onSecondary = Color(0xFF0A0C10),
        tertiary = SemanticColors.Win,
        background = animatedPalette.canvas,
        onBackground = animatedPalette.textPrimary,
        surface = Color(0xFF0E1014),
        onSurface = animatedPalette.textPrimary,
        surfaceVariant = Color(0xFF171A20),
        onSurfaceVariant = animatedPalette.textSecondary,
        outline = animatedPalette.glassBorder,
        error = SemanticColors.Loss,
        onError = Color.White
    )

    CompositionLocalProvider(LocalGlassPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = GlassEdgeTypography,
            shapes = GlassEdgeShapes,
            content = content
        )
    }
}
