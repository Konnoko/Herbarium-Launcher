package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage

enum class ThemeMode(val label: String) {
    LIGHT("Claro"),
    DARK("Oscuro"),
    AUTO("Automático")
}

@Immutable
data class SeedbedExtendedColors(
    val canvas: Color,
    val border: Color,
    val mutedText: Color,
    val elevatedSurface: Color,
    val glassSurface: Color,
    val dropHighlight: Color,
    val isDark: Boolean
)

val LocalSeedbedColors = staticCompositionLocalOf {
    SeedbedExtendedColors(
        canvas = PaperCanvas,
        border = PaperBorder,
        mutedText = PaperInkMuted,
        elevatedSurface = PaperSurface,
        glassSurface = PaperSurface.copy(alpha = 0.86f),
        dropHighlight = PaperSage.copy(alpha = 0.16f),
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = PaperSage,
    onPrimary = Color.White,
    primaryContainer = PaperSageContainer,
    onPrimaryContainer = PaperSageOnContainer,
    secondary = PaperSlateBlue,
    onSecondary = Color.White,
    secondaryContainer = PaperSurfaceVariant,
    onSecondaryContainer = PaperInk,
    tertiary = PaperTerracotta,
    onTertiary = Color.White,
    background = PaperCanvas,
    onBackground = PaperInk,
    surface = PaperSurface,
    onSurface = PaperInk,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = PaperInkMuted,
    outline = PaperBorder,
    outlineVariant = PaperBorder.copy(alpha = 0.6f)
)

private val DarkColorScheme = darkColorScheme(
    primary = SlateSage,
    onPrimary = Color(0xFF142116),
    primaryContainer = SlateSageContainer,
    onPrimaryContainer = SlateSageOnContainer,
    secondary = SlateSlateBlue,
    onSecondary = Color(0xFF102029),
    secondaryContainer = SlateSurfaceVariant,
    onSecondaryContainer = SlateInk,
    tertiary = SlateTerracotta,
    onTertiary = Color(0xFF2B140E),
    background = SlateCanvas,
    onBackground = SlateInk,
    surface = SlateSurface,
    onSurface = SlateInk,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateInkMuted,
    outline = SlateBorder,
    outlineVariant = SlateBorder.copy(alpha = 0.65f)
)

private val SeedbedShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SeedbedTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    accentOverride: WallpaperAccentPalette? = null,
    language: AppLanguage = AppLanguage.SPANISH,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }

    val baseScheme = if (isDark) DarkColorScheme else LightColorScheme
    val colorScheme = if (accentOverride != null) {
        baseScheme.copy(
            primary = accentOverride.primary,
            onPrimary = accentOverride.onPrimary,
            primaryContainer = accentOverride.primaryContainer,
            onPrimaryContainer = accentOverride.onPrimaryContainer,
            secondary = accentOverride.secondary,
            onSecondary = accentOverride.onSecondary
        )
    } else {
        baseScheme
    }
    val extendedColors = if (isDark) {
        SeedbedExtendedColors(
            canvas = SlateCanvas,
            border = SlateBorder,
            mutedText = SlateInkMuted,
            elevatedSurface = SlateSurface,
            glassSurface = SlateSurface.copy(alpha = 0.84f),
            dropHighlight = accentOverride?.dropHighlight ?: SlateSage.copy(alpha = 0.22f),
            isDark = true
        )
    } else {
        SeedbedExtendedColors(
            canvas = PaperCanvas,
            border = PaperBorder,
            mutedText = PaperInkMuted,
            elevatedSurface = PaperSurface,
            glassSurface = PaperSurface.copy(alpha = 0.88f),
            dropHighlight = accentOverride?.dropHighlight ?: PaperSage.copy(alpha = 0.16f),
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalSeedbedColors provides extendedColors,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SeedbedTypography,
            shapes = SeedbedShapes,
            content = content
        )
    }
}

object SeedbedThemeDefaults {
    val colors: SeedbedExtendedColors
        @Composable get() = LocalSeedbedColors.current

    /**
     * High-contrast Switch colors so ON vs OFF pills are unmistakable in both Dark and Light mode.
     */
    @Composable
    fun switchColors(): SwitchColors {
        val ext = colors
        val cs = MaterialTheme.colorScheme
        return if (ext.isDark) {
            SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                checkedBorderColor = cs.primary,
                uncheckedThumbColor = Color(0xFFDADAD6),
                uncheckedTrackColor = Color(0xFF3A3A38),
                uncheckedBorderColor = Color(0xFF8C8C86)
            )
        } else {
            SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                checkedBorderColor = cs.primary,
                uncheckedThumbColor = Color(0xFF5D5C58),
                uncheckedTrackColor = Color(0xFFE3E0D8),
                uncheckedBorderColor = Color(0xFF918E86)
            )
        }
    }
}
