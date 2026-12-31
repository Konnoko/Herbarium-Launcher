package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.service.WallpaperHelper
import com.example.ui.theme.SeedbedThemeDefaults
import com.example.ui.theme.SlateInk

@Immutable
data class SurfaceInkPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val disabled: Color,
    val textShadow: Shadow?,
    val playBg: Color,
    val playIcon: Color,
    val playBorder: Color,
    val sideBg: Color,
    val sideBorder: Color,
    val trackBg: Color,
    val trackFill: Color,
    val artBorder: Color,
    val slotBg: Color,
    val slotBorder: Color,
    val isLightInk: Boolean
)

/**
 * Computes crisp, legible text/icon/control ink colors for translucent or opaque surfaces
 * (music widgets, dock labels, etc.) based on BOTH the card's own opacity/fill AND the
 * underlying wallpaper + tone overlay.
 */
@Composable
fun rememberSurfaceInkPalette(
    settings: SeedbedSettings,
    surfaceColor: Color,
    hasFrost: Boolean,
    overrideWallpaperLum: Float? = null,
    isLandscape: Boolean = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
): SurfaceInkPalette {
    val ext = SeedbedThemeDefaults.colors
    val context = LocalContext.current

    val effectiveMode = settings.effectiveWallpaperMode(isLandscape)
    val effectiveTone = settings.effectiveWallpaperTone(isLandscape)
    val effectiveDim = settings.effectiveSystemWallpaperDim(isLandscape)
    val effectivePath = settings.effectiveCustomWallpaperPath(isLandscape)
    val effectiveVersion = settings.effectiveCustomWallpaperVersion(isLandscape)

    val isPhotoWallpaper = true

    val sampledPhotoLum by produceState<Float?>(
        initialValue = null,
        effectiveMode,
        effectivePath,
        effectiveVersion,
        overrideWallpaperLum
    ) {
        value = when {
            overrideWallpaperLum != null -> overrideWallpaperLum
            !effectivePath.isNullOrBlank() ->
                WallpaperHelper.computeCustomWallpaperLuminance(effectivePath)
            else -> WallpaperHelper.getSystemWallpaperLuminance(context)
        }
    }

    val fallbackLum = if (ext.isDark) 0.25f else 0.78f
    val baseWallpaperLum = overrideWallpaperLum ?: (sampledPhotoLum ?: fallbackLum)

    val toneAlpha = effectiveDim.coerceIn(0f, 0.85f)
    val tonedWallpaperLum = when (effectiveTone) {
        WallpaperTone.NONE -> baseWallpaperLum
        WallpaperTone.DARKEN -> baseWallpaperLum * (1f - toneAlpha)
    }

    val effectiveSurfaceAlpha = (
        surfaceColor.alpha + if (hasFrost) 0.10f * settings.dockOpacity.coerceIn(0f, 1f) else 0f
    ).coerceIn(0f, 1f)
    val surfaceLum = surfaceColor.luminance()
    val finalBackdropLum = surfaceLum * effectiveSurfaceAlpha + tonedWallpaperLum * (1f - effectiveSurfaceAlpha)

    val useLightInk = when {
        effectiveSurfaceAlpha >= 0.66f -> finalBackdropLum < 0.54f
        isPhotoWallpaper && overrideWallpaperLum == null -> finalBackdropLum < 0.56f
        else -> finalBackdropLum < 0.54f
    }

    return remember(useLightInk, effectiveSurfaceAlpha, ext.isDark) {
        if (useLightInk) {
            if (effectiveSurfaceAlpha >= 0.66f) {
                SurfaceInkPalette(
                    primary = SlateInk,
                    secondary = Color(0xFFBEBDB8),
                    tertiary = Color(0xFFA8A7A1),
                    disabled = SlateInk.copy(alpha = 0.34f),
                    textShadow = null,
                    playBg = SlateInk,
                    playIcon = Color(0xFF1D1D1C),
                    playBorder = Color.Transparent,
                    sideBg = Color.White.copy(alpha = 0.08f),
                    sideBorder = Color.White.copy(alpha = 0.22f),
                    trackBg = Color.White.copy(alpha = 0.20f),
                    trackFill = SlateInk.copy(alpha = 0.90f),
                    artBorder = Color.White.copy(alpha = 0.20f),
                    slotBg = Color.White.copy(alpha = 0.10f),
                    slotBorder = Color.White.copy(alpha = 0.20f),
                    isLightInk = true
                )
            } else {
                SurfaceInkPalette(
                    primary = Color.White,
                    secondary = Color.White.copy(alpha = 0.92f),
                    tertiary = Color.White.copy(alpha = 0.85f),
                    disabled = Color.White.copy(alpha = 0.42f),
                    textShadow = Shadow(
                        color = Color.Black.copy(alpha = if (effectiveSurfaceAlpha < 0.35f) 0.78f else 0.58f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = if (effectiveSurfaceAlpha < 0.35f) 6f else 4f
                    ),
                    playBg = Color.White.copy(alpha = 0.24f),
                    playIcon = Color.White,
                    playBorder = Color.White.copy(alpha = 0.48f),
                    sideBg = Color.White.copy(alpha = 0.14f),
                    sideBorder = Color.White.copy(alpha = 0.30f),
                    trackBg = Color.White.copy(alpha = 0.30f),
                    trackFill = Color.White.copy(alpha = 0.96f),
                    artBorder = Color.White.copy(alpha = 0.32f),
                    slotBg = Color.White.copy(alpha = 0.16f),
                    slotBorder = Color.White.copy(alpha = 0.30f),
                    isLightInk = true
                )
            }
        } else {
            val darkInk = if (effectiveSurfaceAlpha < 0.66f) Color(0xFF141618) else Color(0xFF232629)
            val secondaryInk = if (effectiveSurfaceAlpha < 0.66f) Color(0xFF232629) else Color(0xFF52514E)
            val tertiaryInk = if (effectiveSurfaceAlpha < 0.66f) Color(0xFF2F3236) else Color(0xFF63625D)
            SurfaceInkPalette(
                primary = darkInk,
                secondary = secondaryInk,
                tertiary = tertiaryInk,
                disabled = darkInk.copy(alpha = 0.38f),
                textShadow = if (effectiveSurfaceAlpha < 0.66f) {
                    Shadow(
                        color = Color.White.copy(alpha = 0.88f),
                        offset = Offset(0f, 0.8f),
                        blurRadius = if (effectiveSurfaceAlpha < 0.35f) 6f else 4f
                    )
                } else null,
                playBg = darkInk,
                playIcon = Color.White,
                playBorder = Color.Transparent,
                sideBg = darkInk.copy(alpha = 0.08f),
                sideBorder = darkInk.copy(alpha = 0.24f),
                trackBg = darkInk.copy(alpha = 0.20f),
                trackFill = darkInk.copy(alpha = 0.90f),
                artBorder = darkInk.copy(alpha = 0.18f),
                slotBg = darkInk.copy(alpha = 0.08f),
                slotBorder = darkInk.copy(alpha = 0.18f),
                isLightInk = false
            )
        }
    }
}
