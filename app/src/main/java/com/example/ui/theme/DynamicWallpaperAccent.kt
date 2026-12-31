package com.example.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.service.WallpaperHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Calibrated Notion-style accent overrides derived from the active wallpaper.
 * Preserves Seedbed's Warm Paper / Warm Slate canvas and surface tokens.
 */
@Immutable
data class WallpaperAccentPalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val dropHighlight: Color
)

private fun hslToComposeColor(h: Float, s: Float, l: Float): Color =
    Color(ColorUtils.HSLToColor(floatArrayOf(h.mod(360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

private fun pickContrastingInk(bg: Color, hue: Float, isDarkSurface: Boolean): Color {
    val lum = ColorUtils.calculateLuminance(bg.toArgb())
    return if (lum > 0.42) {
        hslToComposeColor(hue, if (isDarkSurface) 0.28f else 0.34f, 0.12f)
    } else {
        Color.White
    }
}

fun deriveNotionAccentPalette(seedColor: Color, isDark: Boolean): WallpaperAccentPalette {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedColor.toArgb(), hsl)
    val hue = hsl[0]
    val rawSat = hsl[1]

    // Monochrome/neutral wallpaper -> calm stone/slate accent rather than forcing green
    val isNeutral = rawSat < 0.08f
    val primary: Color
    val primaryContainer: Color
    val onPrimaryContainer: Color
    val secondary: Color

    if (isNeutral) {
        if (isDark) {
            primary = hslToComposeColor(hue, 0.06f, 0.76f)
            primaryContainer = hslToComposeColor(hue, 0.06f, 0.23f)
            onPrimaryContainer = hslToComposeColor(hue, 0.06f, 0.89f)
            secondary = hslToComposeColor(hue, 0.04f, 0.64f)
        } else {
            primary = hslToComposeColor(hue, 0.08f, 0.34f)
            primaryContainer = hslToComposeColor(hue, 0.08f, 0.90f)
            onPrimaryContainer = hslToComposeColor(hue, 0.10f, 0.20f)
            secondary = hslToComposeColor(hue, 0.06f, 0.46f)
        }
    } else if (isDark) {
        val accentSat = rawSat.coerceIn(0.28f, 0.48f)
        val accentLight = 0.71f
        primary = hslToComposeColor(hue, accentSat, accentLight)
        primaryContainer = hslToComposeColor(hue, (accentSat * 0.56f).coerceIn(0.12f, 0.28f), 0.21f)
        onPrimaryContainer = hslToComposeColor(hue, (accentSat * 0.72f).coerceIn(0.14f, 0.36f), 0.87f)
        secondary = hslToComposeColor((hue + 24f).mod(360f), (accentSat * 0.82f).coerceIn(0.18f, 0.40f), 0.66f)
    } else {
        val accentSat = rawSat.coerceIn(0.28f, 0.50f)
        val accentLight = 0.39f
        primary = hslToComposeColor(hue, accentSat, accentLight)
        primaryContainer = hslToComposeColor(hue, (accentSat * 0.58f).coerceIn(0.10f, 0.28f), 0.90f)
        onPrimaryContainer = hslToComposeColor(hue, (accentSat * 0.82f).coerceIn(0.16f, 0.38f), 0.20f)
        secondary = hslToComposeColor((hue + 24f).mod(360f), (accentSat * 0.76f).coerceIn(0.16f, 0.38f), 0.44f)
    }

    return WallpaperAccentPalette(
        primary = primary,
        onPrimary = pickContrastingInk(primary, hue, isDark),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = pickContrastingInk(secondary, (hue + 24f).mod(360f), isDark),
        dropHighlight = primary.copy(alpha = if (isDark) 0.22f else 0.16f)
    )
}

private suspend fun readSystemWallpaperColorsSeed(context: Context): Color? = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return@withContext null
    val wc = runCatching {
        WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
    }.getOrNull() ?: return@withContext null
    val candidates = listOfNotNull(wc.primaryColor, wc.secondaryColor, wc.tertiaryColor)
    val hsl = FloatArray(3)
    val bestVivid = candidates.firstOrNull { col ->
        ColorUtils.colorToHSL(col.toArgb(), hsl)
        hsl[1] >= 0.10f && hsl[2] in 0.10f..0.92f
    }
    Color((bestVivid ?: wc.primaryColor).toArgb())
}

/**
 * Resolves a live accent palette synced to the active wallpaper for the current orientation.
 * Returns null when dynamic accent is disabled or when using the default botanical/solid themes.
 */
@Composable
fun rememberWallpaperAccentPalette(
    settings: SeedbedSettings,
    isLandscape: Boolean,
    isDark: Boolean
): WallpaperAccentPalette? {
    if (!settings.dynamicWallpaperAccent) return null

    val context = LocalContext.current
    val mode = settings.effectiveWallpaperMode(isLandscape)
    val customPath = settings.effectiveCustomWallpaperPath(isLandscape)
    val customVersion = settings.effectiveCustomWallpaperVersion(isLandscape)

    var systemColorsVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(context, customPath) {
        if (customPath.isNullOrBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val wm = WallpaperManager.getInstance(context)
            val listener = WallpaperManager.OnColorsChangedListener { _, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    WallpaperHelper.invalidateSystemWallpaperCaches()
                    systemColorsVersion++
                }
            }
            val handler = Handler(Looper.getMainLooper())
            runCatching { wm.addOnColorsChangedListener(listener, handler) }
            onDispose {
                runCatching { wm.removeOnColorsChangedListener(listener) }
            }
        } else {
            onDispose {}
        }
    }

    val customSeedArgb by produceState<Int?>(
        initialValue = null,
        key1 = mode,
        key2 = customPath,
        key3 = customVersion
    ) {
        value = if (!customPath.isNullOrBlank()) {
            WallpaperHelper.extractDominantAccentArgb(customPath)
        } else {
            null
        }
    }

    val systemSeedColor by produceState<Color?>(
        initialValue = null,
        key1 = customPath,
        key2 = isDark,
        key3 = systemColorsVersion
    ) {
        if (!customPath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = readSystemWallpaperColorsSeed(context)
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
                }.getOrNull()
            } else null
    }

    val seedColor: Color? = customSeedArgb?.let { Color(it) } ?: systemSeedColor

    return remember(seedColor, isDark) {
        seedColor?.let { deriveNotionAccentPalette(it, isDark) }
    }
}
