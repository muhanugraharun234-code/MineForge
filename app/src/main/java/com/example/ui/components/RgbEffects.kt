package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardBlueSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedBlueSurface
import com.example.ui.theme.RgbCyan
import com.example.ui.theme.RgbMagenta
import com.example.ui.theme.RgbSpectrumColors
import com.example.ui.theme.RgbViolet

@Composable
fun rememberRgbPhase(durationMillis: Int = 4200): Float {
    val transition = rememberInfiniteTransition(label = "rgb_phase")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgb_angle"
    )
    return angle
}

fun Modifier.rgbAnimatedBorder(
    borderWidth: Dp = 1.8.dp,
    cornerRadius: Dp = 20.dp,
    enabled: Boolean = true,
    glowAlpha: Float = 0.28f,
    durationMillis: Int = 4200
): Modifier = composed {
    if (!enabled) return@composed this
    val angle = rememberRgbPhase(durationMillis)
    this.drawWithContent {
        drawContent()
        val strokePx = borderWidth.toPx()
        val radiusPx = cornerRadius.toPx()
        val maxDim = maxOf(size.width, size.height) * 1.5f
        val center = Offset(size.width / 2f, size.height / 2f)
        val radians = Math.toRadians(angle.toDouble())
        val dx = (kotlin.math.cos(radians) * maxDim * 0.5).toFloat()
        val dy = (kotlin.math.sin(radians) * maxDim * 0.5).toFloat()

        val rgbBrush = Brush.linearGradient(
            colors = RgbSpectrumColors,
            start = center - Offset(dx, dy),
            end = center + Offset(dx, dy)
        )

        if (glowAlpha > 0f) {
            drawRoundRect(
                brush = rgbBrush,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokePx * 3.4f),
                alpha = glowAlpha
            )
        }
        drawRoundRect(
            brush = rgbBrush,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )
    }
}

fun Modifier.rgbAmbientBackdrop(): Modifier = composed {
    val angle = rememberRgbPhase(durationMillis = 9000)
    this.drawBehind {
        val rad = Math.toRadians(angle.toDouble())
        val orbitX = (kotlin.math.cos(rad) * size.width * 0.18f).toFloat()
        val orbitY = (kotlin.math.sin(rad) * size.height * 0.08f).toFloat()

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricBlue.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.2f + orbitX, size.height * 0.12f + orbitY),
                radius = size.width * 0.75f
            ),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.2f + orbitX, size.height * 0.12f + orbitY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(RgbViolet.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.85f - orbitX, size.height * 0.35f - orbitY),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.85f - orbitX, size.height * 0.35f - orbitY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(RgbCyan.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.5f + orbitY, size.height * 0.85f),
                radius = size.width * 0.7f
            ),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.5f + orbitY, size.height * 0.85f)
        )
    }
}

fun Modifier.springPressScale(pressedScale: Float = 0.97f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                }
            )
        }
}

@Composable
fun RgbProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
        label = "rgb_progress"
    )
    val phase = rememberRgbPhase(durationMillis = 2200)
    val shift = (phase / 360f) * 300f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(ElevatedBlueSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(RgbCyan, ElectricBlue, RgbViolet, RgbMagenta, RgbCyan),
                        start = Offset(shift, 0f),
                        end = Offset(shift + 500f, 0f)
                    )
                )
        )
    }
}

@Composable
fun RgbShimmerCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        CardBlueSurface,
                        ElevatedBlueSurface.copy(alpha = 0.9f),
                        ElectricBlue.copy(alpha = 0.14f),
                        CardBlueSurface
                    ),
                    start = Offset(translate, 0f),
                    end = Offset(translate + 320f, 180f)
                )
            )
    )
}
