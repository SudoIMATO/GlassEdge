package com.example.ui.glass

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Custom AGSL RuntimeShader (API 33+) producing subtle liquid glass caustic refraction & sheen.
 */
object LiquidShaders {
    const val LIQUID_CAUSTIC_AGSL = """
        uniform float2 uResolution;
        uniform float uTime;
        uniform float uIntensity;
        uniform half4 uTint;

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / max(uResolution, float2(1.0));
            float wave1 = sin(uv.x * 5.0 + uTime * 0.7) * cos(uv.y * 3.5 - uTime * 0.5);
            float wave2 = sin((uv.x + uv.y) * 6.5 - uTime * 0.9);
            float caustic = smoothstep(0.15, 0.95, 0.5 + 0.25 * wave1 + 0.25 * wave2);
            float rim = pow(max(0.0, 1.0 - abs(uv.y - 0.08) * 5.5), 2.0) * 0.35;
            float alpha = (caustic * 0.09 + rim * 0.14) * uIntensity;
            return half4(uTint.rgb * alpha, alpha);
        }
    """

    fun createCausticShader(): Any? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_CAUSTIC_AGSL) }.getOrNull()
        } else null
    }
}

/**
 * Applies hardware-accelerated RenderEffect blur (API 31+) strictly for hero/floating chrome.
 * Safely degrades to no-op on API < 31.
 */
fun Modifier.chromeBlur(radiusPx: Float): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || radiusPx <= 0.5f) return this
    return this.graphicsLayer {
        renderEffect = AndroidRenderEffect
            .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    }
}
