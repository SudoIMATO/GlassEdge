package com.example.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive

private data class WaterDrop(
    val x: Float,
    val y: Float,
    val startNanos: Long,
    val strength: Float
)

/**
 * Global Liquid Water-Drop Touch Host.
 * Observes EVERY tap across the entire app in PointerEventPass.Initial (never blocks scrolling or clicks!)
 * and spawns soft multi-ring translucent water-droplet ripples at the exact touch point.
 * Driven purely in Canvas draw phase -> zero Compose recomposition per frame.
 */
@Composable
fun LiquidDropOverlayHost(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    content: @Composable BoxScope.() -> Unit
) {
    val drops = remember { mutableStateListOf<WaterDrop>() }
    val frameTime = remember { mutableLongStateOf(0L) }
    val haptics = LocalHapticFeedback.current

    // Only tick the overlay animation while active drops exist
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos { now ->
                if (drops.isNotEmpty()) {
                    frameTime.longValue = now
                    val expiredCutoff = now - 760_000_000L // 760ms silky ripple lifetime
                    drops.removeAll { it.startNanos < expiredCutoff }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { change ->
                            if (change.changedToDownIgnoreConsumed()) {
                                val now = System.nanoTime()
                                // Cap concurrent drops to 6 for silky 120Hz performance
                                if (drops.size >= 6) drops.removeAt(0)
                                drops.add(
                                    WaterDrop(
                                        x = change.position.x,
                                        y = change.position.y,
                                        startNanos = now,
                                        strength = 1f
                                    )
                                )
                                frameTime.longValue = now
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
            }
    ) {
        content()

        // Water-drop concentric ripple overlay rendered on top without intercepting touches
        Canvas(modifier = Modifier.fillMaxSize()) {
            val now = frameTime.longValue
            if (drops.isEmpty()) return@Canvas
            val baseMaxRadius = 112.dp.toPx()

            for (i in drops.indices) {
                val drop = drops[i]
                val elapsedMs = ((now - drop.startNanos).coerceAtLeast(0L)) / 1_000_000f
                val t = (elapsedMs / 740f).coerceIn(0f, 1f)
                // Smooth easeOutCubic water expansion
                val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                val center = Offset(drop.x, drop.y)
                val outerR = 14.dp.toPx() + baseMaxRadius * eased
                val fade = (1f - t) * (1f - t)

                // Soft glowing droplet core flash
                if (t < 0.45f) {
                    val coreFade = (1f - t / 0.45f) * 0.24f
                    val coreR = 10.dp.toPx() + 36.dp.toPx() * eased
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = coreFade), Color.Transparent),
                            center = center,
                            radius = coreR
                        ),
                        center = center,
                        radius = coreR
                    )
                }

                // Primary optical glass wave ring
                drawCircle(
                    color = tint.copy(alpha = fade * 0.44f),
                    center = center,
                    radius = outerR,
                    style = Stroke(width = (2.4f - 1.5f * t).coerceAtLeast(0.7f).dp.toPx())
                )

                // Secondary trailing concentric ripple
                val t2 = ((elapsedMs - 95f) / 640f).coerceIn(0f, 1f)
                if (t2 > 0f) {
                    val eased2 = 1f - (1f - t2) * (1f - t2) * (1f - t2)
                    val fade2 = (1f - t2) * (1f - t2)
                    val innerR = 8.dp.toPx() + (baseMaxRadius * 0.68f) * eased2
                    drawCircle(
                        color = tint.copy(alpha = fade2 * 0.28f),
                        center = center,
                        radius = innerR,
                        style = Stroke(width = (1.6f - 0.9f * t2).coerceAtLeast(0.5f).dp.toPx())
                    )
                }
            }
        }
    }
}
