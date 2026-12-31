package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SeedbedThemeDefaults
import kotlinx.coroutines.delay

/**
 * Full-screen launch animation shown on first launch before setup is completed:
 * - No rounded-square tile behind the icon: standalone Moss & Sand two-tone leaf only.
 * - Starts semi-translucent (24% alpha) and progressively fills upward to 100% solid.
 * - Displays the "Herbarium" title underneath using the app's own typography.
 */
@Composable
fun HerbariumLaunchOverlay(
    onRevealBehind: () -> Unit,
    onAnimationFinished: () -> Unit,
    modifier: Modifier = Modifier,
    replayKey: Int = 0
) {
    val ext = SeedbedThemeDefaults.colors
    val fillProgress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val blockerInteraction = remember { MutableInteractionSource() }

    LaunchedEffect(replayKey) {
        fillProgress.snapTo(0f)
        overlayAlpha.snapTo(1f)
        // Brief pause so the initial semi-translucent resting leaf is clearly visible
        delay(150L)
        // Progressive fill from semi-translucent (0f) -> intermediate -> complete solid (1f)
        fillProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 960,
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            )
        )
        // Hold briefly on the completed leaf, then reveal the blurred app underneath as overlay fades
        delay(160L)
        onRevealBehind()
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 420,
                easing = FastOutSlowInEasing
            )
        )
        onAnimationFinished()
    }

    val isDark = ext.isDark
    val leftBladeColor = if (isDark) Color(0xFF6B8A61) else Color(0xFF42543C)
    val rightBladeColor = if (isDark) Color(0xFF8AA97E) else Color(0xFF62785A)
    val veinAndStemColor = if (isDark) Color(0xFFD9CEB4) else Color(0xFFCBBBA0)
    val titleColor = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(ext.canvas)
            .clickable(
                interactionSource = blockerInteraction,
                indication = null,
                onClick = {}
            )
            .testTag("herbarium_launch_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HerbariumMossLeafAnimated(
                fillProgress = fillProgress.value,
                leftBladeColor = leftBladeColor,
                rightBladeColor = rightBladeColor,
                stemColor = veinAndStemColor,
                modifier = Modifier
                    .size(116.dp)
                    .testTag("herbarium_launch_leaf")
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                color = titleColor.copy(alpha = 0.35f + 0.65f * fillProgress.value),
                modifier = Modifier.testTag("herbarium_launch_title")
            )
        }
    }
}

@Composable
private fun HerbariumMossLeafAnimated(
    fillProgress: Float,
    leftBladeColor: Color,
    rightBladeColor: Color,
    stemColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        // 1. Base layer: semi-translucent resting leaf (always visible)
        drawMossAndSandLeaf(
            leftColor = leftBladeColor.copy(alpha = 0.24f),
            rightColor = rightBladeColor.copy(alpha = 0.24f),
            stemColor = stemColor.copy(alpha = 0.24f)
        )

        // 2. Active fill layer: rises smoothly from bottom to top until 100% solid
        val clamped = fillProgress.coerceIn(0f, 1f)
        if (clamped > 0.001f) {
            val clipTop = size.height * (1f - clamped)
            clipRect(
                left = 0f,
                top = clipTop,
                right = size.width,
                bottom = size.height
            ) {
                drawMossAndSandLeaf(
                    leftColor = leftBladeColor,
                    rightColor = rightBladeColor,
                    stemColor = stemColor
                )
            }
        }
    }
}

private fun DrawScope.drawMossAndSandLeaf(
    leftColor: Color,
    rightColor: Color,
    stemColor: Color
) {
    val w = size.width
    val h = size.height

    val tip = Offset(w * 0.78f, h * 0.14f)
    val base = Offset(w * 0.30f, h * 0.74f)
    val stemEnd = Offset(w * 0.21f, h * 0.85f)

    // Left / upper darker olive blade
    val leftBlade = Path().apply {
        moveTo(base.x, base.y)
        cubicTo(
            w * 0.19f, h * 0.48f,
            w * 0.42f, h * 0.23f,
            tip.x, tip.y
        )
        lineTo(base.x, base.y)
        close()
    }

    // Right / lower lighter sage-olive blade
    val rightBlade = Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(
            w * 0.80f, h * 0.49f,
            w * 0.62f, h * 0.76f,
            base.x, base.y
        )
        lineTo(tip.x, tip.y)
        close()
    }

    drawPath(path = leftBlade, color = leftColor)
    drawPath(path = rightBlade, color = rightColor)

    // Clean central vein & short botanical stem
    drawLine(
        color = stemColor,
        start = stemEnd,
        end = tip,
        strokeWidth = w * 0.036f,
        cap = StrokeCap.Round
    )
}
