package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Silky animated liquid-glass launch reveal that plays expanding water-drop rings around the
 * GlassEdge emblem, then cleanly fades/scales out and removes itself from composition.
 */
@Composable
fun LiquidSplashOverlay(
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing)
        )
        delay(80)
        coroutineScope {
            launch {
                exitScale.animateTo(1.14f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
            }
            launch {
                exitAlpha.animateTo(0f, animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing))
            }
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(320.dp)) {
            val p = progress.value
            for (i in 0..2) {
                val ringP = ((p * 1.4f - i * 0.22f)).coerceIn(0f, 1f)
                if (ringP > 0f) {
                    val radius = (44.dp.toPx()) + (size.minDimension * 0.44f) * ringP
                    val alpha = (1f - ringP) * 0.48f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = radius,
                        style = Stroke(width = (2.2f - 1.4f * ringP).coerceAtLeast(0.6f).dp.toPx())
                    )
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.16f * (1f - p * 0.4f)), Color.Transparent),
                    radius = size.minDimension * 0.38f
                ),
                radius = size.minDimension * 0.38f
            )
        }

        val logoScale = 0.76f + 0.24f * FastOutSlowInEasing.transform(progress.value)
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                }
                .alpha(progress.value.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(28.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.glassedge_logo),
                contentDescription = stringResource(R.string.cd_app_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
