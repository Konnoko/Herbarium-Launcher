package com.example.service

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil

data class SystemWidgetCatalogItem(
    val providerInfo: AppWidgetProviderInfo,
    val appLabel: String,
    val widgetLabel: String,
    val spanX: Int,
    val spanY: Int,
    val previewDrawable: Drawable?,
    val appIcon: Drawable?
) {
    val providerKey: String get() = providerInfo.provider.flattenToString()
}

class SeedbedWidgetHostManager(private val context: Context) {
    companion object {
        const val HOST_ID = 1042
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, HOST_ID)

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun tryBindWidget(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.provider)
        }.getOrDefault(false)
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun createHostView(context: Context, appWidgetId: Int): AppWidgetHostView? {
        val info = getAppWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }

    suspend fun loadAvailableWidgets(): List<SystemWidgetCatalogItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val density = context.resources.displayMetrics.density
        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())

        providers
            .filter { it.provider.packageName != context.packageName }
            .map { info ->
                val pkg = info.provider.packageName
                val appLabel = runCatching {
                    @Suppress("DEPRECATION")
                    val ai = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(ai).toString()
                }.getOrDefault(pkg)
                val widgetLabel = runCatching { info.loadLabel(pm) }.getOrDefault(appLabel)
                val minWdp = (info.minWidth / density).coerceAtLeast(40f)
                val minHdp = (info.minHeight / density).coerceAtLeast(40f)
                val spanX = ceil((minWdp + 30f) / 74f).toInt().coerceIn(1, 4)
                val spanY = ceil((minHdp + 30f) / 74f).toInt().coerceIn(1, 4)
                val preview = runCatching {
                    info.loadPreviewImage(context, DisplayMetrics.DENSITY_MEDIUM)
                }.getOrNull()
                val icon = runCatching {
                    info.loadIcon(context, DisplayMetrics.DENSITY_MEDIUM)
                }.getOrNull()
                SystemWidgetCatalogItem(
                    providerInfo = info,
                    appLabel = appLabel,
                    widgetLabel = widgetLabel,
                    spanX = spanX,
                    spanY = spanY,
                    previewDrawable = preview,
                    appIcon = icon
                )
            }
            .sortedWith(compareBy({ it.appLabel.lowercase() }, { it.widgetLabel.lowercase() }))
    }
}

data class WidgetMinSpan(
    val minSpanX: Int,
    val minSpanY: Int,
    val canResizeHorizontal: Boolean = true,
    val canResizeVertical: Boolean = true
)

fun computeWidgetMinSpan(
    itemType: String,
    appWidgetId: Int?,
    currentSpanX: Int,
    currentSpanY: Int,
    maxCols: Int,
    maxRows: Int,
    widgetHostManager: SeedbedWidgetHostManager?,
    density: Float
): WidgetMinSpan {
    val safeCols = maxCols.coerceAtLeast(1)
    val safeRows = maxRows.coerceAtLeast(1)
    val curX = currentSpanX.coerceIn(1, safeCols)
    val curY = currentSpanY.coerceIn(1, safeRows)

    if (com.example.data.db.ItemType.isBuiltInWidget(itemType)) {
        val (minX, minY) = when (itemType) {
            com.example.data.db.ItemType.WIDGET_MUSIC_SHELF -> 2 to 2
            com.example.data.db.ItemType.WIDGET_MUSIC_WIDE,
            com.example.data.db.ItemType.WIDGET_MUSIC_SLIM,
            com.example.data.db.ItemType.WIDGET_MUSIC_CONTROLS -> 2 to 1
            else -> 1 to 1 // COVER, SQUARE, INFO, TRANSPARENT, BLUETOOTH, CLOCK_DEPTH adapt cleanly down to 1x1
        }
        return WidgetMinSpan(
            minSpanX = minX.coerceIn(1, safeCols),
            minSpanY = minY.coerceIn(1, safeRows),
            canResizeHorizontal = true,
            canResizeVertical = true
        )
    }

    if (itemType == com.example.data.db.ItemType.WIDGET_SYSTEM && appWidgetId != null && widgetHostManager != null) {
        val info = widgetHostManager.getAppWidgetInfo(appWidgetId)
        if (info != null) {
            val canH = (info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0
            val canV = (info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL) != 0
            val safeDensity = density.coerceAtLeast(0.5f)
            val rawMinX = if (info.minResizeWidth > 0) {
                val dp = info.minResizeWidth / safeDensity
                ceil((dp + 30f) / 74f).toInt().coerceIn(1, safeCols)
            } else 1
            val rawMinY = if (info.minResizeHeight > 0) {
                val dp = info.minResizeHeight / safeDensity
                ceil((dp + 30f) / 74f).toInt().coerceIn(1, safeRows)
            } else 1

            return WidgetMinSpan(
                minSpanX = if (canH) minOf(rawMinX, curX).coerceIn(1, safeCols) else curX,
                minSpanY = if (canV) minOf(rawMinY, curY).coerceIn(1, safeRows) else curY,
                canResizeHorizontal = canH,
                canResizeVertical = canV
            )
        }
    }

    return WidgetMinSpan(minSpanX = 1, minSpanY = 1)
}

