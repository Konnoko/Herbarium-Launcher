package com.example.ui.components

import android.appwidget.AppWidgetHostView
import android.graphics.Outline
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.preferences.DockStylePreset
import com.example.data.preferences.SeedbedSettings
import com.example.service.SeedbedWidgetHostManager
import com.example.ui.i18n.tr
import com.example.ui.theme.SeedbedThemeDefaults

@Composable
fun SystemWidgetView(
    appWidgetId: Int,
    widgetHostManager: SeedbedWidgetHostManager,
    settings: SeedbedSettings = SeedbedSettings(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = SeedbedThemeDefaults.colors
    val syncWithDock = settings.applyDockStyleToWidgets
    val cornerRadiusDp = if (syncWithDock) settings.dockCornerRadius.dp else 22.dp
    val cornerRadiusPx = with(LocalDensity.current) { cornerRadiusDp.toPx() }
    val shape = RoundedCornerShape(cornerRadiusDp)

    val baseOpacity = settings.dockOpacity.coerceIn(0f, 1f)
    val borderWidthDp = if (syncWithDock) settings.dockBorderWidth.dp else 0.dp
    val borderColor = ext.border.copy(alpha = baseOpacity)
    val shadowColor = if (ext.isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF1F1E1A).copy(alpha = 0.28f)
    val effectiveShadowElevation = when {
        !syncWithDock -> 0.dp
        settings.dockStyle == DockStylePreset.MINIMAL_OUTLINE -> 0.dp
        baseOpacity <= 0.02f -> 0.dp
        else -> settings.dockElevation.dp
    }

    val hostView: AppWidgetHostView? = remember(appWidgetId) {
        widgetHostManager.createHostView(context, appWidgetId)?.apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // Remove Android's default outer widget margin so no dark frame surrounds external widgets
            setPadding(0, 0, 0, 0)
            clipToPadding = false
            clipChildren = true
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .outerDockShadow(
                elevation = effectiveShadowElevation,
                cornerRadius = cornerRadiusDp,
                opacity = baseOpacity,
                color = shadowColor
            )
            .clip(shape)
            .testTag("system_widget_$appWidgetId"),
        contentAlignment = Alignment.Center
    ) {
        if (hostView != null) {
            AndroidView(
                factory = {
                    hostView.apply {
                        outlineProvider = object : ViewOutlineProvider() {
                            override fun getOutline(view: View, outline: Outline) {
                                outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
                            }
                        }
                        clipToOutline = true
                    }
                },
                update = { view ->
                    view.setPadding(0, 0, 0, 0)
                    view.outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(v: View, outline: Outline) {
                            outline.setRoundRect(0, 0, v.width, v.height, cornerRadiusPx)
                        }
                    }
                    view.clipToOutline = true
                    view.invalidateOutline()
                },
                modifier = Modifier.fillMaxSize()
            )
            if (borderWidthDp > 0.dp && borderColor.alpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(borderWidthDp, borderColor, shape)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ext.elevatedSurface.copy(alpha = 0.72f))
                    .border(
                        width = if (borderWidthDp > 0.dp) borderWidthDp else 0.75.dp,
                        color = if (syncWithDock) borderColor else ext.border.copy(alpha = 0.65f),
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = tr("Widget no disponible", "Widget unavailable"),
                        tint = ext.mutedText,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = tr("Widget del sistema", "System widget"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            }
        }
    }
}
