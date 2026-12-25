package com.example.ui.glass

import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.core.model.MotionMode
import kotlinx.coroutines.isActive

/**
 * Single shared ambient animation clock driving all continuous liquid glass effects
 * across every screen from ONE coroutine frame loop.
 *
 * Values are read ONLY in draw/graphicsLayer/shader phase -> zero per-frame Compose recomposition!
 */
@Stable
class LiquidClockState(
    val timeSeconds: State<Float>,
    val motionMode: MotionMode,
    val blurIntensity: Float,
    val specularIntensity: Float,
    val orbSpeed: Float,
    val systemAnimatorsEnabled: Boolean
) {
    val isFullLiquid: Boolean
        get() = systemAnimatorsEnabled && motionMode == MotionMode.FULL_LIQUID

    val isBalancedOrFull: Boolean
        get() = systemAnimatorsEnabled && motionMode != MotionMode.BATTERY_SAVER
}

val LocalLiquidClock = staticCompositionLocalOf<LiquidClockState> {
    error("LocalLiquidClock not provided")
}

@Composable
fun ProvideLiquidClock(
    motionMode: MotionMode,
    blurIntensity: Float,
    specularIntensity: Float,
    orbSpeed: Float,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val systemScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }
    val animatorsEnabled = systemScale > 0.01f
    val timeState = remember { mutableFloatStateOf(0f) }

    // Single shared frame clock that auto-pauses when app moves to background
    LaunchedEffect(lifecycleOwner, motionMode, orbSpeed, animatorsEnabled) {
        if (!animatorsEnabled || motionMode == MotionMode.BATTERY_SAVER) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastNanos = 0L
            while (isActive) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                        timeState.floatValue += deltaSec * orbSpeed
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    val clockState = remember(motionMode, blurIntensity, specularIntensity, orbSpeed, animatorsEnabled) {
        LiquidClockState(
            timeSeconds = timeState,
            motionMode = motionMode,
            blurIntensity = blurIntensity,
            specularIntensity = specularIntensity,
            orbSpeed = orbSpeed,
            systemAnimatorsEnabled = animatorsEnabled
        )
    }

    CompositionLocalProvider(LocalLiquidClock provides clockState, content = content)
}
