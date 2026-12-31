package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.example.R
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.ui.theme.SeedbedThemeDefaults
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

@Immutable
private data class WallpaperVisualSpec(
    val mode: WallpaperMode,
    val wallpaperTone: WallpaperTone,
    val toneIntensity: Float,
    val customWallpaperPath: String?,
    val customWallpaperVersion: Long,
    val isDark: Boolean,
    val canvasColor: Color
)

@Composable
fun WallpaperBackdrop(
    mode: WallpaperMode,
    wallpaperTone: WallpaperTone,
    toneIntensity: Float,
    customWallpaperPath: String?,
    customWallpaperVersion: Long,
    modifier: Modifier = Modifier,
    enableBlurTransition: Boolean = true,
    preloadOtherPath: String? = null,
    preloadOtherVersion: Long = 0L,
    resumeBlurTrigger: Int = 0
) {
    val ext = SeedbedThemeDefaults.colors
    val context = LocalContext.current

    // Preload the opposite orientation's custom wallpaper so orientation switches animate with 0 frame delay
    LaunchedEffect(preloadOtherPath, preloadOtherVersion) {
        val path = preloadOtherPath ?: return@LaunchedEffect
        val file = File(path).takeIf { it.exists() } ?: return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(file)
            .memoryCacheKey("${file.absolutePath}_$preloadOtherVersion")
            .diskCacheKey("${file.absolutePath}_$preloadOtherVersion")
            .build()
        context.imageLoader.enqueue(request)
    }

    val targetSpec = remember(
        mode,
        wallpaperTone,
        toneIntensity,
        customWallpaperPath,
        customWallpaperVersion,
        ext.isDark,
        ext.canvas
    ) {
        WallpaperVisualSpec(
            mode = mode,
            wallpaperTone = wallpaperTone,
            toneIntensity = toneIntensity,
            customWallpaperPath = customWallpaperPath,
            customWallpaperVersion = customWallpaperVersion,
            isDark = ext.isDark,
            canvasColor = ext.canvas
        )
    }

    var activeSpec by remember { mutableStateOf(targetSpec) }
    var outgoingSpec by remember { mutableStateOf<WallpaperVisualSpec?>(null) }
    val transitionProgress = remember { Animatable(1f) }

    LaunchedEffect(targetSpec, enableBlurTransition) {
        if (targetSpec == activeSpec) return@LaunchedEffect
        if (!enableBlurTransition) {
            outgoingSpec = null
            activeSpec = targetSpec
            transitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        outgoingSpec = activeSpec
        activeSpec = targetSpec
        try {
            transitionProgress.snapTo(0f)
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 580,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        } finally {
            outgoingSpec = null
            transitionProgress.snapTo(1f)
        }
    }

    val resumeBlurProgress = remember { Animatable(1f) }
    LaunchedEffect(resumeBlurTrigger) {
        if (resumeBlurTrigger <= 0) return@LaunchedEffect
        if (activeSpec.mode != WallpaperMode.CUSTOM_PHOTO) return@LaunchedEffect
        resumeBlurProgress.snapTo(0f)
        kotlinx.coroutines.delay(110L)
        resumeBlurProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 650,
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            )
        )
    }

    val progress = transitionProgress.value.coerceIn(0f, 1f)
    val isTransitioning = outgoingSpec != null && progress < 0.999f
    val resumeProgress = resumeBlurProgress.value.coerceIn(0f, 1f)
    val isResumeBlurring = resumeProgress < 0.999f

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val outgoing = outgoingSpec
        if (outgoing != null && isTransitioning) {
            val outBlurDp = ((progress * 1.25f).coerceIn(0f, 1f) * 28f).dp
            val outScale = 1f + 0.04f * progress
            val outAlpha = 1f
            WallpaperLayer(
                spec = outgoing,
                blurRadius = outBlurDp,
                scale = outScale,
                alpha = outAlpha
            )
        }

        val transitionInBlurDp = if (isTransitioning) {
            (((1f - progress) * 1.25f).coerceIn(0f, 1f) * 28f).dp
        } else {
            0.dp
        }
        val resumeBlurDp = if (isResumeBlurring) {
            ((1f - resumeProgress) * 28f).dp
        } else {
            0.dp
        }
        val inBlurDp = maxOf(transitionInBlurDp, resumeBlurDp)
        val inScale = if (isTransitioning) 1.04f - 0.04f * progress else 1f
        val inAlpha = if (isTransitioning) progress else 1f

        WallpaperLayer(
            spec = activeSpec,
            blurRadius = inBlurDp,
            scale = inScale,
            alpha = inAlpha
        )

        // Subtle frosted veil during transition (keeps API < 31 transitions optical and smooth)
        if (isTransitioning || isResumeBlurring) {
            val veilPeak = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                0.24f
            } else {
                0.08f
            }
            val transitionMist = if (isTransitioning) (sin(progress * PI).toFloat() * veilPeak) else 0f
            val resumeMist = if (isResumeBlurring) ((1f - resumeProgress) * (if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0.28f else 0.14f)) else 0f
            val mistAlpha = maxOf(transitionMist, resumeMist).coerceIn(0f, 0.35f)
            if (mistAlpha > 0.005f) {
                val mistColor = if (activeSpec.isDark) Color(0xFF141618) else Color(0xFFF3F2EE)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(mistColor.copy(alpha = mistAlpha))
                )
            }
        }
    }
}

@Composable
private fun WallpaperLayer(
    spec: WallpaperVisualSpec,
    blurRadius: Dp,
    scale: Float,
    alpha: Float
) {
    val context = LocalContext.current

    // User-controlled tone overlay — NONE by default so photos are NEVER dimmed or washed out automatically
    val overlayColor = when (spec.wallpaperTone) {
        WallpaperTone.NONE -> Color.Transparent
        WallpaperTone.DARKEN -> Color.Black.copy(alpha = spec.toneIntensity.coerceIn(0f, 0.85f))
    }

    val blurMod = if (blurRadius > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(radius = blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    val transformMod = Modifier
        .fillMaxSize()
        .graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
        }
        .then(blurMod)

    val file = remember(spec.customWallpaperPath, spec.customWallpaperVersion) {
        spec.customWallpaperPath?.let(::File)?.takeIf { it.exists() }
    }
    Box(modifier = transformMod) {
        if (file != null) {
            val req = remember(file.absolutePath, spec.customWallpaperVersion) {
                ImageRequest.Builder(context)
                    .data(file)
                    .memoryCacheKey("${file.absolutePath}_${spec.customWallpaperVersion}")
                    .diskCacheKey("${file.absolutePath}_${spec.customWallpaperVersion}")
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = "Fondo personalizado",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val fallbackRes = if (spec.isDark) R.drawable.img_wallpaper_slate else R.drawable.img_wallpaper_paper
            val req = remember(fallbackRes) {
                ImageRequest.Builder(context)
                    .data(fallbackRes)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = "Fondo predeterminado",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        if (overlayColor != Color.Transparent) {
            Box(modifier = Modifier.fillMaxSize().background(overlayColor))
        }
    }
}
