package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoFixOff
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.service.SeedbedAccessibilityService
import com.example.service.WallpaperHelper
import com.example.ui.components.ClockDateAndDigitsContent
import com.example.ui.components.computeClockFontSizeSp
import com.example.ui.components.computeDateFontSizeSp
import com.example.ui.components.outerDockShadow
import com.example.ui.components.rememberSurfaceInkPalette
import com.example.ui.components.resolveClockFontFamily
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.NotionTagColors
import com.example.ui.theme.SeedbedThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val CLOCK_REF_FILE_NAME = "seedbed_clock_ref_photo.jpg"
private const val CLOCK_REF_LANDSCAPE_FILE_NAME = "herbarium_clock_ref_photo_landscape.jpg"
private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 12f

private enum class MaskTool {
    ERASE,
    RESTORE
}

private enum class MaskOptionsTab(val labelEs: String, val labelEn: String) {
    BRUSH("Pincel", "Brush"),
    VIEW("Vista", "View")
}

private data class MaskStroke(
    val points: List<Offset>, // Normalized [0..1] x [0..1] inside widget rect
    val radiusNorm: Float,    // Fraction of mask height
    val softness: Float,      // [0..1]
    val isErase: Boolean
)

/**
 * Full-screen transparent overlay placed directly over the genuine live desktop inside MainActivity.
 * Reveals the real system wallpaper & home layout in real time with zero storage permissions needed,
 * supports 2-finger pinch-to-zoom & pan, 1-finger feathered erasing/restoring, and keeps all brush
 * controls neatly tucked inside a Notion-style settings bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ClockMaskEditorOverlay(
    settings: SeedbedSettings,
    isLandscape: Boolean,
    widgetBoundsInRoot: Rect,
    rootSizePx: IntSize,
    zoom: Float,
    pan: Offset,
    onZoomPanChanged: (Float, Offset) -> Unit,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit,
    onOpenClockSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ext = SeedbedThemeDefaults.colors

    var overlaySizePx by remember { mutableStateOf(rootSizePx) }
    val effectiveRootW = overlaySizePx.width.coerceAtLeast(1).toFloat()
    val effectiveRootH = overlaySizePx.height.coerceAtLeast(1).toFloat()

    // Use the exact measured desktop rect of the clock widget (with sensible fallback)
    val widgetRect = remember(widgetBoundsInRoot, effectiveRootW, effectiveRootH) {
        if (!widgetBoundsInRoot.isEmpty && widgetBoundsInRoot.width > 20f && widgetBoundsInRoot.height > 20f) {
            widgetBoundsInRoot
        } else {
            val w = effectiveRootW * 0.88f
            val h = (w * 0.48f).coerceAtMost(effectiveRootH * 0.34f)
            val l = (effectiveRootW - w) * 0.5f
            val t = (effectiveRootH - h) * 0.34f
            Rect(l, t, l + w, t + h)
        }
    }

    val usesLandscapeClock = settings.usesLandscapeClock(isLandscape)
    val clockCfg = remember(settings, isLandscape) {
        settings.effectiveClockConfig(isLandscape)
    }

    val aspectRatio = remember(widgetRect) {
        (widgetRect.width / widgetRect.height.coerceAtLeast(1f)).coerceIn(1.0f, 3.8f)
    }

    val maskWidth = 1024
    val maskHeight = remember(aspectRatio) {
        (maskWidth / aspectRatio).roundToInt().coerceIn(256, 1024)
    }

    var activeTool by remember { mutableStateOf(MaskTool.ERASE) }
    var brushRadiusNorm by remember { mutableFloatStateOf(0.08f) }
    var brushSoftness by remember { mutableFloatStateOf(0.35f) }
    var editorDigitOpacity by remember { mutableFloatStateOf(1f) }
    var brushOffsetDraftDp by remember { mutableFloatStateOf(settings.clockBrushOffsetDp) }
    var isDraggingBrushOffset by remember { mutableStateOf(false) }
    LaunchedEffect(settings.clockBrushOffsetDp) {
        if (!isDraggingBrushOffset) brushOffsetDraftDp = settings.clockBrushOffsetDp
    }
    var stabilizerDraft by remember { mutableStateOf(settings.clockBrushStabilizer) }
    LaunchedEffect(settings.clockBrushStabilizer) {
        stabilizerDraft = settings.clockBrushStabilizer
    }
    var clockOpacityDraft by remember { mutableFloatStateOf(clockCfg.opacity) }
    var isDraggingClockOpacity by remember { mutableStateOf(false) }
    LaunchedEffect(clockCfg.opacity) {
        if (!isDraggingClockOpacity) clockOpacityDraft = clockCfg.opacity
    }
    var showMaskOverlay by remember { mutableStateOf(false) }
    var showAllDigitsMap by remember { mutableStateOf(false) }
    var previewSampleTime by remember { mutableStateOf<String?>(null) }
    var showBeforeOriginal by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showIntroDialog by remember { mutableStateOf(!settings.hideClockMaskIntro) }
    var dontShowIntroAgain by remember { mutableStateOf(false) }
    var optionsTab by remember { mutableStateOf(MaskOptionsTab.BRUSH) }
    var showZoomNeedsPhotoHint by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    var cursorInWidgetPx by remember { mutableStateOf<Offset?>(null) }
    var fingerInWidgetPx by remember { mutableStateOf<Offset?>(null) }
    var lastTipInWidgetPx by remember { mutableStateOf<Offset?>(null) }
    var refPhotoVersion by remember { mutableLongStateOf(0L) }

    val refPhotoFile = remember(context, usesLandscapeClock) {
        File(
            context.filesDir,
            if (usesLandscapeClock) CLOCK_REF_LANDSCAPE_FILE_NAME else CLOCK_REF_FILE_NAME
        )
    }
    var hasRefPhoto by remember(refPhotoFile) { mutableStateOf(refPhotoFile.exists()) }

    val effectiveWallpaperMode = settings.effectiveWallpaperMode(isLandscape)
    val effectiveWallpaperTone = settings.effectiveWallpaperTone(isLandscape)
    val effectiveWallpaperDim = settings.effectiveSystemWallpaperDim(isLandscape)
    val effectiveCustomPath = settings.effectiveCustomWallpaperPath(isLandscape)
    val effectiveCustomVersion = settings.effectiveCustomWallpaperVersion(isLandscape)

    val toneOverlayArgb = remember(effectiveWallpaperTone, effectiveWallpaperDim) {
        val alpha = effectiveWallpaperDim.coerceIn(0f, 0.85f)
        when (effectiveWallpaperTone) {
            WallpaperTone.NONE -> null
            WallpaperTone.DARKEN -> Color.Black.copy(alpha = alpha).toArgb()
        }
    }

    val standaloneClockFile = remember(clockCfg.cutoutPhotoPath, clockCfg.cutoutPhotoVersion) {
        clockCfg.cutoutPhotoPath?.let(::File)?.takeIf { it.exists() }
    }

    // One-shot clean desktop capture via Herbarium's AccessibilityService (Android 11+) for pixel-exact 1:1 zoom
    val supportsAccessibilityCapture = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAccessibilityReady by remember {
        mutableStateOf(supportsAccessibilityCapture && SeedbedAccessibilityService.isConnected())
    }
    var capturedDesktopBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var captureTrigger by remember {
        mutableIntStateOf(0)
    }
    var isCapturingScreen by remember { mutableStateOf(captureTrigger > 0) }
    var pendingAutoCaptureOnResume by remember { mutableStateOf(false) }

    fun requestDesktopCapture() {
        if (!supportsAccessibilityCapture) return
        if (SeedbedAccessibilityService.isConnected() || SeedbedAccessibilityService.isEnabled(context)) {
            showOptionsSheet = false
            onZoomPanChanged(1f, Offset.Zero)
            isCapturingScreen = true
            captureTrigger++
        } else {
            pendingAutoCaptureOnResume = true
            showOptionsSheet = false
            SeedbedAccessibilityService.openAccessibilitySettings(context)
        }
    }

    DisposableEffect(lifecycleOwner, supportsAccessibilityCapture) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && supportsAccessibilityCapture) {
                val readyNow = SeedbedAccessibilityService.isConnected() ||
                    SeedbedAccessibilityService.isEnabled(context)
                isAccessibilityReady = readyNow
                if (pendingAutoCaptureOnResume && readyNow) {
                    pendingAutoCaptureOnResume = false
                    showOptionsSheet = false
                    onZoomPanChanged(1f, Offset.Zero)
                    isCapturingScreen = true
                    captureTrigger++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(captureTrigger) {
        if (captureTrigger <= 0) return@LaunchedEffect
        isCapturingScreen = true
        // Wait for any closing bottom sheet + hidden clock widget to settle on screen
        delay(if (captureTrigger == 1) 340L else 280L)
        withFrameNanos { }
        withFrameNanos { }
        // Give Android a moment to bind AccessibilityService right after returning from Settings
        var retries = 0
        while (!SeedbedAccessibilityService.isConnected() &&
            SeedbedAccessibilityService.isEnabled(context) &&
            retries < 6
        ) {
            delay(150L)
            retries++
        }
        isAccessibilityReady = supportsAccessibilityCapture && SeedbedAccessibilityService.isConnected()
        val rawBmp = if (isAccessibilityReady) {
            SeedbedAccessibilityService.captureCleanScreenBitmap(context)
        } else {
            null
        }
        if (rawBmp != null) {
            capturedDesktopBitmap = rawBmp.asImageBitmap()
            showZoomNeedsPhotoHint = false
        }
        isCapturingScreen = false
    }

    // Load FULL-SCREEN wallpaper bitmap so zooming expands BOTH the entire wallpaper & clock edge-to-edge!
    val fullSystemWallpaperBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        standaloneClockFile,
        effectiveWallpaperMode,
        effectiveCustomPath,
        effectiveCustomVersion,
        toneOverlayArgb,
        ext.isDark,
        refPhotoVersion,
        hasRefPhoto
    ) {
        if (!hasRefPhoto) {
            // MainActivity zooms WallpaperBackdrop directly!
            value = null
            return@produceState
        }
        val savedRef = if (hasRefPhoto) refPhotoFile.takeIf { it.exists() } else null
        val chosenCutout = savedRef ?: standaloneClockFile
        val bmp = withContext(Dispatchers.Default) {
            WallpaperHelper.loadFullClockEditorWallpaper(
                context = context,
                cutoutPhotoFile = chosenCutout,
                wallpaperMode = effectiveWallpaperMode,
                customWallpaperPath = effectiveCustomPath,
                toneOverlayArgb = if (chosenCutout != null) null else toneOverlayArgb,
                allowSystemWallpaperFallback = true
            )
        }
        value = bmp?.asImageBitmap()
    }

    val refPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val resolver = context.contentResolver
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        var sample = 1
                        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) {
                            sample *= 2
                        }
                        val opts = BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                        val bmp = resolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, opts)
                        } ?: return@runCatching false
                        FileOutputStream(refPhotoFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                        }
                        bmp.recycle()
                        true
                    }.getOrDefault(false)
                }
                if (saved) {
                    capturedDesktopBitmap = null
                    hasRefPhoto = true
                    refPhotoVersion = System.currentTimeMillis()
                }
            }
        }
    }

    // Working mask bitmap (ARGB_8888: transparent = clock visible, opaque = clock hidden behind wallpaper)
    var baseMask by remember { mutableStateOf<Bitmap?>(null) }
    val workingBitmap = remember(maskWidth, maskHeight) {
        Bitmap.createBitmap(maskWidth, maskHeight, Bitmap.Config.ARGB_8888)
    }
    var maskRevision by remember { mutableIntStateOf(0) }
    val committedStrokes = remember { mutableStateListOf<MaskStroke>() }
    var clearUndoSnapshot by remember { mutableStateOf<Pair<Bitmap?, List<MaskStroke>>?>(null) }
    var loadedMaskKey by remember { mutableStateOf<String?>(null) }

    val maskSourceKey = "${usesLandscapeClock}_${clockCfg.depthMaskPath}_${clockCfg.depthMaskVersion}_${maskWidth}x$maskHeight"
    LaunchedEffect(maskSourceKey) {
        if (loadedMaskKey != maskSourceKey) {
            loadedMaskKey = maskSourceKey
            baseMask = null
            committedStrokes.clear()
            clearUndoSnapshot = null
            val existing = WallpaperHelper.loadClockMask(clockCfg.depthMaskPath)
            val initialMask = existing ?: if (clockCfg.depthEnabled &&
                clockCfg.depthMaskPath.isNullOrBlank() &&
                effectiveRootW > 20f &&
                effectiveRootH > 20f
            ) {
                val sourceVer = if (standaloneClockFile != null) clockCfg.cutoutPhotoVersion else effectiveCustomVersion
                WallpaperHelper.computeAutoClockDepthMask(
                    context = context,
                    cutoutPhotoFile = standaloneClockFile,
                    wallpaperMode = effectiveWallpaperMode,
                    customWallpaperPath = effectiveCustomPath,
                    sourceVersion = sourceVer,
                    widgetLeftFrac = (widgetRect.left / effectiveRootW).coerceIn(0f, 1f),
                    widgetTopFrac = (widgetRect.top / effectiveRootH).coerceIn(0f, 1f),
                    widgetRightFrac = (widgetRect.right / effectiveRootW).coerceIn(0f, 1f),
                    widgetBottomFrac = (widgetRect.bottom / effectiveRootH).coerceIn(0f, 1f)
                )
            } else {
                null
            }
            val c = Canvas(workingBitmap)
            c.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            if (initialMask != null) {
                val scaled = Bitmap.createScaledBitmap(initialMask, maskWidth, maskHeight, true)
                if (existing != null && scaled != existing) existing.recycle()
                baseMask = scaled
                c.drawBitmap(scaled, 0f, 0f, null)
            }
            maskRevision++
        }
    }

    fun rebuildWorkingBitmap() {
        val c = Canvas(workingBitmap)
        c.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        baseMask?.let { c.drawBitmap(it, 0f, 0f, null) }
        committedStrokes.forEach { stroke ->
            drawMaskStroke(c, stroke, maskWidth, maskHeight)
        }
        maskRevision++
    }

    fun clearAllStrokes() {
        if (baseMask != null || committedStrokes.isNotEmpty()) {
            clearUndoSnapshot = baseMask to committedStrokes.toList()
            baseMask = null
            committedStrokes.clear()
            rebuildWorkingBitmap()
        }
    }

    fun resetZoom() {
        onZoomPanChanged(1f, Offset.Zero)
    }

    BackHandler(enabled = showOptionsSheet) {
        showOptionsSheet = false
    }
    BackHandler(enabled = !showOptionsSheet) {
        onDismiss()
    }

    val effectiveOverlayWallpaper = capturedDesktopBitmap ?: fullSystemWallpaperBitmap
    val hasCapturedBackdrop = capturedDesktopBitmap != null

    val canZoomBackgroundTogether = true

    LaunchedEffect(canZoomBackgroundTogether) {
        if (canZoomBackgroundTogether) {
            showZoomNeedsPhotoHint = false
        } else if (zoom > 1.001f || pan != Offset.Zero) {
            onZoomPanChanged(1f, Offset.Zero)
        }
    }

    // Fresh references for pointerInput so zooming/drawing never restarts the gesture coroutine mid-stroke
    val latestTool by rememberUpdatedState(activeTool)
    val latestBrushRadius by rememberUpdatedState(brushRadiusNorm)
    val latestBrushSoftness by rememberUpdatedState(brushSoftness)
    val latestBrushOffsetDp by rememberUpdatedState(brushOffsetDraftDp)
    val latestStabilizer by rememberUpdatedState(stabilizerDraft)
    val latestWidgetRect by rememberUpdatedState(widgetRect)
    val latestZoom by rememberUpdatedState(zoom)
    val latestPan by rememberUpdatedState(pan)
    val latestCanZoom by rememberUpdatedState(canZoomBackgroundTogether)
    val latestOnZoomPanChanged by rememberUpdatedState(onZoomPanChanged)

    // Exact inverse transform from root screen coordinates -> unzoomed widget local coordinates
    fun screenToWidgetLocal(screenPos: Offset, rect: Rect, curZoom: Float, curPan: Offset): Offset {
        val cx = rect.center.x
        val cy = rect.center.y
        val lx = cx + (screenPos.x - cx - curPan.x) / curZoom
        val ly = cy + (screenPos.y - cy - curPan.y) / curZoom
        return Offset(lx - rect.left, ly - rect.top)
    }

    fun widgetLocalToScreen(localPos: Offset, rect: Rect, curZoom: Float, curPan: Offset): Offset {
        val cx = rect.center.x
        val cy = rect.center.y
        val absX = rect.left + localPos.x
        val absY = rect.top + localPos.y
        return Offset(
            x = cx + (absX - cx) * curZoom + curPan.x,
            y = cy + (absY - cy) * curZoom + curPan.y
        )
    }

    fun clampPan(rawPan: Offset, curZoom: Float, rect: Rect): Offset {
        if (curZoom <= 1.01f) return Offset.Zero
        val maxX = rect.width * curZoom * 0.55f + effectiveRootW * 0.15f
        val maxY = rect.height * curZoom * 0.55f + effectiveRootH * 0.22f
        return Offset(
            x = rawPan.x.coerceIn(-maxX, maxX),
            y = rawPan.y.coerceIn(-maxY, maxY)
        )
    }

    val nowMs = remember { System.currentTimeMillis() }
    val appLang = LocalAppLanguage.current
    val locale = remember(appLang) { if (appLang == AppLanguage.ENGLISH) Locale.ENGLISH else Locale.forLanguageTag("es-ES") }
    val datePattern = if (appLang == AppLanguage.ENGLISH) "EEE, MMM d" else "EEE, d MMM"
    val timePattern = if (clockCfg.use24Hour) "HH:mm" else "hh:mm"
    val formattedTime = remember(nowMs / 60_000L, timePattern, locale) {
        SimpleDateFormat(timePattern, locale).format(Date(nowMs))
    }
    val displayedTime = previewSampleTime ?: formattedTime
    val formattedDate = remember(nowMs / 60_000L, locale, datePattern) {
        SimpleDateFormat(datePattern, locale).format(Date(nowMs)).uppercase(locale)
    }

    val inkPalette = rememberSurfaceInkPalette(
        settings = settings,
        surfaceColor = if (standaloneClockFile != null) Color.Black.copy(alpha = 0.25f) else Color.Transparent,
        hasFrost = false,
        isLandscape = isLandscape
    )

    val digitColor = when (clockCfg.colorPreset) {
        "ADAPTIVE" -> inkPalette.primary
        "ACCENT" -> Color.White.copy(alpha = 0.35f).compositeOver(MaterialTheme.colorScheme.primary)
        else -> Color(0xFFFDFCFA)
    }
    val fontFamily = resolveClockFontFamily(clockCfg.fontStyle)
    val liveMaskImage = remember(maskRevision, workingBitmap) {
        workingBitmap.asImageBitmap()
    }

    // Seedbed Notion palette tokens for floating controls and canvas accents
    val colorScheme = MaterialTheme.colorScheme
    val pillShape = RoundedCornerShape(999.dp)
    val pillSurfaceColor = ext.elevatedSurface.copy(alpha = 0.96f)
    val pillShadowColor = if (ext.isDark) Color.Black.copy(alpha = 0.48f) else Color(0xFF1F1E1A).copy(alpha = 0.22f)
    val eraseAccentColor = colorScheme.tertiary
    val restoreAccentColor = colorScheme.primary

    // Render the captured desktop screenshot pixel-exact at all zooms (or the fallback image when zooming/ref photo picked)
    val showFullScreenWallpaperInOverlay = hasCapturedBackdrop || hasRefPhoto

    // Keep the overlay invisible while AccessibilityService takes a clean screenshot of the desktop without the clock or editor pills
    if (isCapturingScreen) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    val cornerPx = with(density) { 16.dp.toPx() }
    val widgetWidthDp = with(density) { widgetRect.width.toDp() }
    val widgetHeightDp = with(density) { widgetRect.height.toDp() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(80f)
            .onSizeChanged { if (it.width > 0 && it.height > 0) overlaySizePx = it }
            .testTag("clock_mask_live_overlay")
    ) {
        // 1. Interactive background stage ONLY (kept behind top bar, inspector sliders, and bottom pill so UI controls drag freely)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(maskWidth, maskHeight) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        var curZoom = latestZoom
                        var curPan = latestPan
                        var isMultiTouch = false
                        var strokePoints: MutableList<Offset>? = null
                        var lastNorm: Offset? = null
                        var hasDrawnInThisGesture = false
                        val downScreenPos = firstDown.position
                        val touchSlopPx = minOf(viewConfiguration.touchSlop, with(density) { 6.dp.toPx() })
                        var hasSlid = false

                        val rect = latestWidgetRect
                        val offsetScreenPx = with(density) { latestBrushOffsetDp.dp.toPx() }
                        val startFingerLocal = screenToWidgetLocal(firstDown.position, rect, curZoom, curPan)
                        val startTipLocal = screenToWidgetLocal(
                            Offset(firstDown.position.x, firstDown.position.y - offsetScreenPx),
                            rect,
                            curZoom,
                            curPan
                        )
                        val startedNearWidget =
                            (startTipLocal.x in -36f..(rect.width + 36f) && startTipLocal.y in -36f..(rect.height + 36f)) ||
                            (startFingerLocal.x in -36f..(rect.width + 36f) && startFingerLocal.y in -36f..(rect.height + 36f))

                        if (startedNearWidget) {
                            // Preview exact brush location on initial press without altering the mask yet
                            val startNorm = Offset(
                                (startTipLocal.x / rect.width.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                (startTipLocal.y / rect.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            )
                            val startClampedTipPx = Offset(
                                startNorm.x * rect.width,
                                startNorm.y * rect.height
                            )
                            cursorInWidgetPx = startClampedTipPx
                            lastTipInWidgetPx = startClampedTipPx
                            fingerInWidgetPx = if (offsetScreenPx > 2f) startFingerLocal else null
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break

                            if (pressed.size >= 2) {
                                if (!isMultiTouch) {
                                    isMultiTouch = true
                                    strokePoints = null
                                    lastNorm = null
                                    cursorInWidgetPx = null
                                    fingerInWidgetPx = null
                                    if (hasDrawnInThisGesture) {
                                        // Roll back any tiny stroke from the first finger before the second finger touched down
                                        hasDrawnInThisGesture = false
                                        rebuildWorkingBitmap()
                                    }
                                }
                                if (!latestCanZoom) {
                                    // Never desync the clock & icons from an unreadable OS wallpaper frozen at 1x
                                    showZoomNeedsPhotoHint = true
                                    if (curZoom > 1.001f || curPan != Offset.Zero) {
                                        curZoom = 1f
                                        curPan = Offset.Zero
                                        latestOnZoomPanChanged(1f, Offset.Zero)
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else {
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = true)
                                    val prevZoom = curZoom
                                    val nextZoom = (curZoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                                    val actualRatio = nextZoom / prevZoom
                                    // Adjust pan so zoom stays centered around the user's fingers
                                    val pivotX = rect.center.x
                                    val pivotY = rect.center.y
                                    val adjustedPan = Offset(
                                        x = curPan.x + panChange.x + (centroid.x - pivotX - curPan.x) * (1f - actualRatio),
                                        y = curPan.y + panChange.y + (centroid.y - pivotY - curPan.y) * (1f - actualRatio)
                                    )
                                    curZoom = nextZoom
                                    curPan = clampPan(adjustedPan, nextZoom, rect)
                                    latestOnZoomPanChanged(curZoom, curPan)
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } else if (!isMultiTouch && startedNearWidget) {
                                val change = pressed.first()
                                change.consume()
                                val curOffsetPx = with(density) { latestBrushOffsetDp.dp.toPx() }
                                val fingerLocal = screenToWidgetLocal(change.position, rect, curZoom, curPan)
                                val tipLocal = screenToWidgetLocal(
                                    Offset(change.position.x, change.position.y - curOffsetPx),
                                    rect,
                                    curZoom,
                                    curPan
                                )
                                val rawNorm = Offset(
                                    (tipLocal.x / rect.width.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                    (tipLocal.y / rect.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                )
                                val prevSnapshot = lastNorm
                                val curNorm = if (hasSlid && strokePoints != null && latestStabilizer && prevSnapshot != null) {
                                    Offset(
                                        x = prevSnapshot.x + (rawNorm.x - prevSnapshot.x) * 0.50f,
                                        y = prevSnapshot.y + (rawNorm.y - prevSnapshot.y) * 0.50f
                                    )
                                } else {
                                    rawNorm
                                }
                                val clampedTipPx = Offset(
                                    curNorm.x * rect.width,
                                    curNorm.y * rect.height
                                )
                                cursorInWidgetPx = clampedTipPx
                                lastTipInWidgetPx = clampedTipPx
                                fingerInWidgetPx = if (curOffsetPx > 2f) fingerLocal else null

                                if (!hasSlid && (change.position - downScreenPos).getDistance() >= touchSlopPx) {
                                    hasSlid = true
                                }

                                if (hasSlid) {
                                    if (showBeforeOriginal) showBeforeOriginal = false
                                    val c = Canvas(workingBitmap)
                                    if (strokePoints == null) {
                                        strokePoints = mutableListOf(curNorm)
                                        drawMaskDot(
                                            canvas = c,
                                            cx = curNorm.x * maskWidth,
                                            cy = curNorm.y * maskHeight,
                                            radiusPx = latestBrushRadius * maskHeight,
                                            softness = latestBrushSoftness,
                                            isErase = latestTool == MaskTool.ERASE
                                        )
                                    } else {
                                        val prev = lastNorm ?: curNorm
                                        strokePoints.add(curNorm)
                                        drawMaskSegment(
                                            canvas = c,
                                            fromX = prev.x * maskWidth,
                                            fromY = prev.y * maskHeight,
                                            toX = curNorm.x * maskWidth,
                                            toY = curNorm.y * maskHeight,
                                            radiusPx = latestBrushRadius * maskHeight,
                                            softness = latestBrushSoftness,
                                            isErase = latestTool == MaskTool.ERASE
                                        )
                                    }
                                    lastNorm = curNorm
                                    hasDrawnInThisGesture = true
                                    maskRevision++
                                }
                            } else {
                                // Consume stray touches outside the widget so desktop icons beneath don't fire
                                pressed.forEach { it.consume() }
                            }
                        }

                        cursorInWidgetPx = null
                        fingerInWidgetPx = null
                        val pts = strokePoints
                        if (!isMultiTouch && hasDrawnInThisGesture && !pts.isNullOrEmpty()) {
                            clearUndoSnapshot = null
                            committedStrokes.add(
                                MaskStroke(
                                    points = pts.toList(),
                                    radiusNorm = latestBrushRadius,
                                    softness = latestBrushSoftness,
                                    isErase = latestTool == MaskTool.ERASE
                                )
                            )
                        }
                    }
                }
        ) {
        // Zoomable full-screen stage (shares the exact TransformOrigin, scale, & pan as MainActivity's WallpaperBackdrop + HomeScreen!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(
                        pivotFractionX = (widgetRect.center.x / effectiveRootW).coerceIn(0f, 1f),
                        pivotFractionY = (widgetRect.center.y / effectiveRootH).coerceIn(0f, 1f)
                    )
                    scaleX = zoom
                    scaleY = zoom
                    translationX = pan.x
                    translationY = pan.y
                }
        ) {
            // For SYSTEM_WALLPAPER, render the captured clean desktop screenshot (or picked photo) edge-to-edge so everything zooms 1:1 with the clock!
            val fullBmp = effectiveOverlayWallpaper
            if (showFullScreenWallpaperInOverlay && fullBmp != null) {
                Image(
                    bitmap = fullBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Soft cutout scrim framing the clock area without covering the background inside the clock
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.24f))
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(widgetRect.left, widgetRect.top),
                    size = Size(widgetRect.width, widgetRect.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
            }

            // Editable live clock widget at its EXACT desktop coordinates
            BoxWithConstraints(
                modifier = Modifier
                    .offset {
                        IntOffset(widgetRect.left.roundToInt(), widgetRect.top.roundToInt())
                    }
                    .size(width = widgetWidthDp, height = widgetHeightDp)
                    .border(
                        width = (1.25f / zoom.coerceAtLeast(1f)).dp,
                        color = if (showBeforeOriginal) {
                            restoreAccentColor.copy(alpha = 0.90f)
                        } else {
                            Color.White.copy(alpha = 0.58f)
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .testTag("clock_mask_canvas")
            ) {
                // Live Clock numerals & date with live DstOut eraser mask (bypassed when previewing "Antes"!)
                val availH = maxHeight.value
                val availW = maxWidth.value
                val hasDate = clockCfg.showDate && availH >= 74f
                val fontSizeSp = remember(availH, availW, hasDate, clockCfg.fontStyle) {
                    computeClockFontSizeSp(availH, availW, hasDate, clockCfg.fontStyle)
                }
                val dateFontSizeSp = remember(availH) {
                    computeDateFontSizeSp(availH)
                }
                val digitShadow = Shadow(
                    color = Color.Black.copy(alpha = 0.28f),
                    offset = Offset(0f, 3f),
                    blurRadius = 16f
                )

                val permanentAlpha = clockOpacityDraft.coerceIn(0.15f, 1f)
                val previewAlpha = if (showBeforeOriginal) {
                    permanentAlpha
                } else {
                    (permanentAlpha * editorDigitOpacity.coerceIn(0.15f, 1f)).coerceIn(0.08f, 1f)
                }
                val maskLayerModifier = if (!showBeforeOriginal) {
                    Modifier
                        .graphicsLayer(
                            alpha = previewAlpha,
                            compositingStrategy = CompositingStrategy.Offscreen
                        )
                        .drawWithContent {
                            drawContent()
                            drawImage(
                                image = liveMaskImage,
                                dstSize = IntSize(
                                    size.width.roundToInt().coerceAtLeast(1),
                                    size.height.roundToInt().coerceAtLeast(1)
                                ),
                                blendMode = BlendMode.DstOut
                            )
                        }
                } else if (permanentAlpha < 0.999f) {
                    Modifier.graphicsLayer(
                        alpha = permanentAlpha,
                        compositingStrategy = CompositingStrategy.Offscreen
                    )
                } else {
                    Modifier
                }

                val digitsMapTint = Color.White.copy(alpha = 0.28f)
                    .compositeOver(NotionTagColors.Sand)
                    .copy(alpha = 0.62f)

                ClockDateAndDigitsContent(
                    formattedTime = displayedTime,
                    formattedDate = formattedDate,
                    hasDate = hasDate,
                    clockFontStyle = clockCfg.fontStyle,
                    digitColor = digitColor,
                    clockShowColon = clockCfg.showColon,
                    showAllDigitsMap = showAllDigitsMap && !showBeforeOriginal,
                    allDigitsMapColor = digitsMapTint,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(maskLayerModifier)
                )

                // Optional warm terracotta tint highlighting erased zones (hidden while comparing "Antes")
                if (showMaskOverlay && !showBeforeOriginal) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawImage(
                            image = liveMaskImage,
                            dstSize = IntSize(
                                size.width.roundToInt().coerceAtLeast(1),
                                size.height.roundToInt().coerceAtLeast(1)
                            ),
                            alpha = 0.36f,
                            colorFilter = ColorFilter.tint(
                                color = eraseAccentColor,
                                blendMode = BlendMode.SrcIn
                            )
                        )
                    }
                }

                // Live brush ring cursor: follows offset tip while drawing, OR anchors to what the user is actually looking at in the viewport!
                val previewCenter: Offset? = cursorInWidgetPx ?: if (showOptionsSheet && optionsTab == MaskOptionsTab.BRUSH) {
                    val lastTip = lastTipInWidgetPx
                    val lastTipScreen = lastTip?.let { widgetLocalToScreen(it, widgetRect, zoom, pan) }
                    val isLastTipVisible = lastTipScreen != null &&
                        lastTipScreen.x in (effectiveRootW * 0.08f)..(effectiveRootW * 0.92f) &&
                        lastTipScreen.y in (effectiveRootH * 0.10f)..(effectiveRootH * 0.56f)
                    if (isLastTipVisible) {
                        lastTip
                    } else if (zoom > 1.03f) {
                        val viewFocus = screenToWidgetLocal(
                            Offset(effectiveRootW * 0.5f, effectiveRootH * 0.36f),
                            widgetRect,
                            zoom,
                            pan
                        )
                        Offset(
                            viewFocus.x.coerceIn(0f, widgetRect.width),
                            viewFocus.y.coerceIn(0f, widgetRect.height)
                        )
                    } else {
                        Offset(widgetRect.width * 0.5f, widgetRect.height * 0.52f)
                    }
                } else null
                previewCenter?.let { cursor ->
                    val brushTint = if (activeTool == MaskTool.ERASE) eraseAccentColor else restoreAccentColor
                    val invZoom = 1f / zoom.coerceAtLeast(1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = brushRadiusNorm * size.height
                        val fingerPt = if (cursorInWidgetPx != null) fingerInWidgetPx else null
                        if (fingerPt != null) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.72f),
                                start = fingerPt,
                                end = cursor,
                                strokeWidth = 1.35.dp.toPx() * invZoom,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(4.dp.toPx() * invZoom, 3.dp.toPx() * invZoom),
                                    0f
                                )
                            )
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.55f),
                                radius = 5.5.dp.toPx() * invZoom,
                                center = fingerPt
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.92f),
                                radius = 3.5.dp.toPx() * invZoom,
                                center = fingerPt
                            )
                        }
                        if (cursorInWidgetPx == null && brushSoftness > 0.05f) {
                            drawCircle(
                                color = brushTint.copy(alpha = 0.14f),
                                radius = r,
                                center = cursor
                            )
                            drawCircle(
                                color = brushTint.copy(alpha = 0.36f),
                                radius = r * (1f - brushSoftness * 0.65f).coerceIn(0.15f, 0.92f),
                                center = cursor,
                                style = Stroke(width = 1.25.dp.toPx() * invZoom)
                            )
                        }
                        drawCircle(
                            color = brushTint.copy(alpha = 0.94f),
                            radius = r,
                            center = cursor,
                            style = Stroke(width = 2.dp.toPx() * invZoom)
                        )
                    }
                }
            }
        }
        }

        // 3. Notion-themed floating TOP pill bar
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp, start = 14.dp, end = 14.dp)
                .outerDockShadow(
                    elevation = 8.dp,
                    cornerRadius = 999.dp,
                    opacity = 0.95f,
                    color = pillShadowColor
                )
                .clip(pillShape)
                .background(pillSurfaceColor)
                .border(1.dp, ext.border, pillShape)
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("clock_mask_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = tr("Cerrar", "Close"),
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }

                val canUndo = committedStrokes.isNotEmpty() || clearUndoSnapshot != null
                IconButton(
                    onClick = {
                        if (committedStrokes.isNotEmpty()) {
                            committedStrokes.removeAt(committedStrokes.lastIndex)
                            rebuildWorkingBitmap()
                        } else if (clearUndoSnapshot != null) {
                            val snap = clearUndoSnapshot!!
                            baseMask = snap.first
                            committedStrokes.addAll(snap.second)
                            clearUndoSnapshot = null
                            rebuildWorkingBitmap()
                        }
                    },
                    enabled = canUndo,
                    modifier = Modifier.testTag("clock_mask_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = tr("Deshacer", "Undo"),
                        tint = if (canUndo) {
                            colorScheme.onSurface
                        } else {
                            ext.mutedText.copy(alpha = 0.40f)
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }

                val hasAnyStrokesToClear = baseMask != null || committedStrokes.isNotEmpty()
                IconButton(
                    onClick = { clearAllStrokes() },
                    enabled = hasAnyStrokesToClear,
                    modifier = Modifier.testTag("clock_mask_top_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = tr("Borrar trazado para empezar de cero", "Clear mask and start over"),
                        tint = if (hasAnyStrokesToClear) {
                            colorScheme.onSurface
                        } else {
                            ext.mutedText.copy(alpha = 0.40f)
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = { showOptionsSheet = !showOptionsSheet },
                    modifier = Modifier.testTag("clock_mask_top_settings_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (showOptionsSheet) colorScheme.primaryContainer else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = tr("Ajustes", "Settings"),
                            tint = if (showOptionsSheet) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = zoom > 1.03f,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    TextButton(
                        onClick = { resetZoom() },
                        modifier = Modifier.testTag("clock_mask_reset_zoom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomOutMap,
                            contentDescription = tr("Restablecer zoom", "Reset zoom"),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f×", zoom),
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.primary
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isSaving) return@Button
                        isSaving = true
                        scope.launch {
                            val hasAnyMask = baseMask != null || committedStrokes.isNotEmpty()
                            if (hasAnyMask) {
                                val copy = workingBitmap.copy(Bitmap.Config.ARGB_8888, false)
                                val savedPath = WallpaperHelper.saveClockMask(
                                    context = context,
                                    bitmap = copy,
                                    isLandscapeMask = usesLandscapeClock
                                )
                                copy.recycle()
                                if (savedPath != null) {
                                    val nowTs = System.currentTimeMillis()
                                    onUpdateSettings { s ->
                                        s.withClockConfig(isLandscape) { cfg ->
                                            cfg.copy(
                                                depthEnabled = true,
                                                depthMaskPath = savedPath,
                                                depthMaskVersion = nowTs
                                            )
                                        }
                                    }
                                }
                            } else {
                                WallpaperHelper.clearClockMask(
                                    context = context,
                                    isLandscapeMask = usesLandscapeClock
                                )
                                val nowTs = System.currentTimeMillis()
                                onUpdateSettings { s ->
                                    s.withClockConfig(isLandscape) { cfg ->
                                        cfg.copy(
                                            depthMaskPath = null,
                                            depthMaskVersion = nowTs
                                        )
                                    }
                                }
                            }
                            isSaving = false
                            onDismiss()
                        }
                    },
                    enabled = !isSaving,
                    shape = pillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .padding(start = 2.dp, end = 4.dp)
                        .testTag("clock_mask_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary
                        )
                    } else {
                        Text(tr("Guardar", "Save"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 4. Notion-themed floating BOTTOM quick-tool pill (all extra eraser options open in a settings-style sheet!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                showBeforeOriginal -> {
                    Box(
                        modifier = Modifier
                            .outerDockShadow(
                                elevation = 4.dp,
                                cornerRadius = 999.dp,
                                opacity = 0.85f,
                                color = pillShadowColor
                            )
                            .clip(pillShape)
                            .background(colorScheme.primaryContainer.copy(alpha = 0.96f))
                            .border(1.dp, colorScheme.primary.copy(alpha = 0.35f), pillShape)
                    ) {
                        Text(
                            text = tr("Antes · sin recortar", "Before · unmasked"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                showZoomNeedsPhotoHint && !canZoomBackgroundTogether -> {
                    Box(
                        modifier = Modifier
                            .outerDockShadow(
                                elevation = 6.dp,
                                cornerRadius = 999.dp,
                                opacity = 0.92f,
                                color = pillShadowColor
                            )
                            .clip(pillShape)
                            .background(pillSurfaceColor)
                            .border(1.dp, ext.border, pillShape)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (supportsAccessibilityCapture) {
                                    tr("Captura el escritorio para hacer zoom exacto", "Capture desktop for exact zoom")
                                } else {
                                    tr("Para hacer zoom con el fondo, elige la imagen", "Choose the image to zoom with the background")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(pillShape)
                                    .background(colorScheme.primaryContainer)
                                    .clickable {
                                        if (supportsAccessibilityCapture) {
                                            requestDesktopCapture()
                                        } else {
                                            refPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("clock_mask_hint_capture_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        supportsAccessibilityCapture && isAccessibilityReady -> tr("Capturar", "Capture")
                                        supportsAccessibilityCapture -> tr("Activar", "Enable")
                                        else -> tr("Elegir", "Choose")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                zoom <= 1.03f -> {
                    Box(
                        modifier = Modifier
                            .outerDockShadow(
                                elevation = 4.dp,
                                cornerRadius = 999.dp,
                                opacity = 0.80f,
                                color = pillShadowColor
                            )
                            .clip(pillShape)
                            .background(ext.elevatedSurface.copy(alpha = 0.88f))
                            .border(0.75.dp, ext.border.copy(alpha = 0.85f), pillShape)
                    ) {
                        Text(
                            text = when {
                                canZoomBackgroundTogether && brushOffsetDraftDp >= 2f ->
                                    tr(
                                        "Toca para situar · desliza para trazar (${brushOffsetDraftDp.roundToInt()} dp arriba) · 2 dedos: zoom",
                                        "Tap to aim · drag to draw (${brushOffsetDraftDp.roundToInt()} dp above) · 2 fingers: zoom"
                                    )
                                canZoomBackgroundTogether ->
                                    tr(
                                        "Toca para situar · desliza para trazar · 2 dedos: zoom y mover",
                                        "Tap to aim · drag to draw · 2 fingers: zoom & pan"
                                    )
                                supportsAccessibilityCapture ->
                                    tr(
                                        "Toca para situar · desliza para trazar · Captura en Vista para zoom",
                                        "Tap to aim · drag to draw · Capture in View to zoom"
                                    )
                                else ->
                                    tr(
                                        "Toca para situar · desliza para trazar · Elige imagen en Vista para zoom",
                                        "Tap to aim · drag to draw · Pick image in View to zoom"
                                    )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Compact, non-dimming floating Notion inspector panel anchored right above the bottom quick-tool pill
            AnimatedVisibility(
                visible = showOptionsSheet,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ext.elevatedSurface.copy(alpha = 0.96f),
                    contentColor = colorScheme.onSurface,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .border(1.dp, ext.border, RoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("clock_mask_floating_inspector")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PrimaryTabRow(
                                selectedTabIndex = optionsTab.ordinal,
                                containerColor = Color.Transparent,
                                divider = {},
                                modifier = Modifier.weight(1f)
                            ) {
                                MaskOptionsTab.entries.forEach { tab ->
                                    Tab(
                                        selected = optionsTab == tab,
                                        onClick = { optionsTab = tab },
                                        text = { Text(tr(tab.labelEs, tab.labelEn), maxLines = 1) },
                                        modifier = Modifier.testTag("clock_mask_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showOptionsSheet = false },
                                modifier = Modifier.testTag("clock_mask_inspector_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = tr("Cerrar opciones", "Close options"),
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 264.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (optionsTab) {
                                MaskOptionsTab.BRUSH -> {
                                    // Brush size (supports ultra-fine micro brush down to 0.4% for 12x zoom)
                                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(tr("Tamaño de la goma", "Brush size"), style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                String.format(
                                                    Locale.US,
                                                    if (brushRadiusNorm < 0.05f) "%.1f%%" else "%.0f%%",
                                                    brushRadiusNorm * 100f
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        Slider(
                                            value = brushRadiusNorm,
                                            onValueChange = { brushRadiusNorm = it },
                                            valueRange = 0.004f..0.34f,
                                            modifier = Modifier.testTag("clock_mask_brush_size_slider")
                                        )
                                    }

                                    // Softness
                                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(tr("Suavidad del borde", "Edge softness"), style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                "${(brushSoftness * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        Slider(
                                            value = brushSoftness,
                                            onValueChange = { brushSoftness = it },
                                            valueRange = 0f..1f,
                                            modifier = Modifier.testTag("clock_mask_brush_softness_slider")
                                        )
                                    }

                                    // Forward finger offset so the user's fingertip never covers the edge being erased
                                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                tr("Pincel adelantado al dedo", "Brush offset above finger"),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                if (brushOffsetDraftDp < 2f) tr("Directo", "Direct") else "${brushOffsetDraftDp.roundToInt()} dp",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        Slider(
                                            value = brushOffsetDraftDp,
                                            onValueChange = { v ->
                                                isDraggingBrushOffset = true
                                                brushOffsetDraftDp = v
                                                onUpdateSettings { it.copy(clockBrushOffsetDp = v) }
                                            },
                                            onValueChangeFinished = { isDraggingBrushOffset = false },
                                            valueRange = 0f..72f,
                                            modifier = Modifier.testTag("clock_mask_brush_offset_slider")
                                        )
                                    }

                                    // Temporary editor digit opacity so users can trace wallpaper edges right through the numerals
                                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                tr("Opacidad de los números (durante borrado)", "Digit opacity (while editing)"),
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                                            )
                                            Text(
                                                "${(editorDigitOpacity * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        Slider(
                                            value = editorDigitOpacity,
                                            onValueChange = { editorDigitOpacity = it },
                                            valueRange = 0.15f..1f,
                                            modifier = Modifier.testTag("clock_mask_digit_opacity_slider")
                                        )
                                    }

                                    HorizontalDivider(color = ext.border.copy(alpha = 0.65f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Gesture,
                                                contentDescription = null,
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(tr("Estabilizador de trazo", "Stroke stabilizer"), style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Switch(
                                            checked = stabilizerDraft,
                                            onCheckedChange = { enabled ->
                                                stabilizerDraft = enabled
                                                onUpdateSettings { it.copy(clockBrushStabilizer = enabled) }
                                            },
                                            colors = SeedbedThemeDefaults.switchColors(),
                                            modifier = Modifier.testTag("clock_mask_stabilizer_toggle")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (showMaskOverlay) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                                contentDescription = null,
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(tr("Resaltar zona borrada", "Highlight masked area"), style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Switch(
                                            checked = showMaskOverlay,
                                            onCheckedChange = { showMaskOverlay = it },
                                            colors = SeedbedThemeDefaults.switchColors(),
                                            modifier = Modifier.testTag("clock_mask_overlay_toggle")
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { clearAllStrokes() },
                                        enabled = baseMask != null || committedStrokes.isNotEmpty(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("clock_mask_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("Borrar trazado y empezar de cero", "Clear mask and start over"), maxLines = 1)
                                    }
                                }

                                MaskOptionsTab.VIEW -> {
                                    if (settings.independentHomeLayouts) {
                                        Text(
                                            text = if (usesLandscapeClock) {
                                                tr("Recorte independiente · Escritorio horizontal", "Independent mask · Landscape home")
                                            } else {
                                                tr("Recorte independiente · Escritorio vertical", "Independent mask · Portrait home")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colorScheme.primary
                                        )
                                    }

                                    // Permanent clock opacity (persists when saved and visible on desktop at all times)
                                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Opacity,
                                                    contentDescription = null,
                                                    tint = ext.mutedText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(tr("Transparencia de la hora", "Clock opacity"), style = MaterialTheme.typography.labelLarge)
                                                    Text(
                                                        tr("Se aplica siempre en el escritorio", "Always applied on the home screen"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ext.mutedText
                                                    )
                                                }
                                            }
                                            Text(
                                                "${(clockOpacityDraft * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        Slider(
                                            value = clockOpacityDraft,
                                            onValueChange = { v ->
                                                isDraggingClockOpacity = true
                                                clockOpacityDraft = v
                                                onUpdateSettings { s ->
                                                    s.withClockConfig(isLandscape) { it.copy(opacity = v) }
                                                }
                                            },
                                            onValueChangeFinished = {
                                                isDraggingClockOpacity = false
                                            },
                                            valueRange = 0.15f..1f,
                                            modifier = Modifier.testTag("clock_mask_permanent_opacity_slider")
                                        )
                                    }

                                    HorizontalDivider(color = ext.border.copy(alpha = 0.65f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Layers,
                                                contentDescription = null,
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(tr("Números 0–9 en otro color", "Color-code digits 0–9"), style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    tr("Muestra los dígitos futuros para borrarlos sin huecos", "Preview future digits to mask without gaps"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.mutedText
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = showAllDigitsMap,
                                            onCheckedChange = { showAllDigitsMap = it },
                                            colors = SeedbedThemeDefaults.switchColors(),
                                            modifier = Modifier.testTag("clock_mask_digits_map_switch")
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            tr("Probar hora futura", "Preview sample time"),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                null to tr("Actual", "Now"),
                                                "11:11" to "11:11",
                                                "20:58" to "20:58",
                                                "08:08" to "08:08"
                                            ).forEach { (sample, label) ->
                                                FilterChip(
                                                    selected = previewSampleTime == sample,
                                                    onClick = { previewSampleTime = sample },
                                                    label = {
                                                        Text(
                                                            label,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("clock_mask_sample_${sample ?: "now"}")
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(tr("Mostrar dos puntos (:)", "Show colon (:)"), style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    tr("Oculta los ':' sin mover los números", "Hide ':' without shifting digits"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.mutedText
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = clockCfg.showColon,
                                            onCheckedChange = { show ->
                                                onUpdateSettings { s ->
                                                    s.withClockConfig(isLandscape) { it.copy(showColon = show) }
                                                }
                                            },
                                            colors = SeedbedThemeDefaults.switchColors(),
                                            modifier = Modifier.testTag("clock_mask_show_colon_toggle")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AccessTime,
                                                contentDescription = null,
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(tr("Formato 24 horas", "24-hour format"), style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    tr("Alternar entre 24 h y 12 h (a.m./p.m.)", "Toggle between 24h and 12h (AM/PM)"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.mutedText
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = clockCfg.use24Hour,
                                            onCheckedChange = { use24 ->
                                                onUpdateSettings { s ->
                                                    s.withClockConfig(isLandscape) { it.copy(use24Hour = use24) }
                                                }
                                            },
                                            colors = SeedbedThemeDefaults.switchColors(),
                                            modifier = Modifier.testTag("clock_mask_use_24h_toggle")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = null,
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(tr("Mostrar fecha", "Show date"), style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Switch(
                                            checked = clockCfg.showDate,
                                            onCheckedChange = { show ->
                                                onUpdateSettings { s ->
                                                    s.withClockConfig(isLandscape) { it.copy(showDate = show) }
                                                }
                                            },
                                            colors = SeedbedThemeDefaults.switchColors(),
                                            modifier = Modifier.testTag("clock_mask_show_date_toggle")
                                        )
                                    }

                                    if (false) {
                                        HorizontalDivider(color = ext.border.copy(alpha = 0.65f))
                                        if (!canZoomBackgroundTogether) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (supportsAccessibilityCapture) {
                                                    OutlinedButton(
                                                        onClick = { requestDesktopCapture() },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("clock_mask_capture_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Screenshot,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = if (isAccessibilityReady) tr("Capturar", "Capture") else tr("Activar captura", "Enable capture"),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        refPickerLauncher.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("clock_mask_pick_ref_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Image,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(tr("Elegir imagen", "Choose image"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        } else if (hasCapturedBackdrop || hasRefPhoto) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (supportsAccessibilityCapture) {
                                                    OutlinedButton(
                                                        onClick = { requestDesktopCapture() },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("clock_mask_recapture_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Screenshot,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = if (hasCapturedBackdrop) tr("Recapturar", "Recapture") else tr("Capturar", "Capture"),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (hasRefPhoto && !hasCapturedBackdrop) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            refPickerLauncher.launch(
                                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                            )
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("clock_mask_pick_ref_button")
                                                    ) {
                                                        Text(tr("Cambiar foto", "Change photo"), maxLines = 1)
                                                    }
                                                }
                                                TextButton(
                                                    onClick = {
                                                        capturedDesktopBitmap = null
                                                        if (hasRefPhoto) {
                                                            runCatching { refPhotoFile.delete() }
                                                            hasRefPhoto = false
                                                            refPhotoVersion = System.currentTimeMillis()
                                                        }
                                                        resetZoom()
                                                    }
                                                ) {
                                                    Text(tr("Quitar", "Remove"))
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            showOptionsSheet = false
                                            onOpenClockSettings()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("clock_mask_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("Fuente, color y toques", "Font, color & taps"), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .outerDockShadow(
                        elevation = 8.dp,
                        cornerRadius = 999.dp,
                        opacity = 0.95f,
                        color = pillShadowColor
                    )
                    .clip(pillShape)
                    .background(pillSurfaceColor)
                    .border(1.dp, ext.border, pillShape)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val eraseSelected = activeTool == MaskTool.ERASE && !showBeforeOriginal
                    val restoreSelected = activeTool == MaskTool.RESTORE && !showBeforeOriginal

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(pillShape)
                            .background(if (eraseSelected) colorScheme.primaryContainer else Color.Transparent)
                            .combinedClickable(
                                onClick = {
                                    activeTool = MaskTool.ERASE
                                    showBeforeOriginal = false
                                },
                                onDoubleClick = {
                                    activeTool = MaskTool.ERASE
                                    showBeforeOriginal = false
                                    if (showOptionsSheet) {
                                        showOptionsSheet = false
                                    } else {
                                        optionsTab = MaskOptionsTab.BRUSH
                                        showOptionsSheet = true
                                    }
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("clock_mask_erase_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoFixOff,
                            contentDescription = null,
                            tint = if (eraseSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Borrar", "Erase"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (eraseSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (eraseSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(pillShape)
                            .background(if (restoreSelected) colorScheme.primaryContainer else Color.Transparent)
                            .combinedClickable(
                                onClick = {
                                    activeTool = MaskTool.RESTORE
                                    showBeforeOriginal = false
                                },
                                onDoubleClick = {
                                    activeTool = MaskTool.RESTORE
                                    showBeforeOriginal = false
                                    if (showOptionsSheet) {
                                        showOptionsSheet = false
                                    } else {
                                        optionsTab = MaskOptionsTab.BRUSH
                                        showOptionsSheet = true
                                    }
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("clock_mask_restore_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Brush,
                            contentDescription = null,
                            tint = if (restoreSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Restaurar", "Restore"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (restoreSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (restoreSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(1.dp)
                            .height(22.dp)
                            .background(ext.border.copy(alpha = 0.85f))
                    )

                    IconButton(
                        onClick = { showAllDigitsMap = !showAllDigitsMap },
                        modifier = Modifier.testTag("clock_mask_digits_map_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (showAllDigitsMap && !showBeforeOriginal) colorScheme.primaryContainer else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = if (showAllDigitsMap) tr("Ocultar números 0–9", "Hide digits 0–9") else tr("Ver todos los números 0–9", "Show all digits 0–9"),
                                tint = if (showAllDigitsMap && !showBeforeOriginal) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showBeforeOriginal = !showBeforeOriginal },
                        modifier = Modifier.testTag("clock_mask_compare_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (showBeforeOriginal) colorScheme.primaryContainer else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Compare,
                                contentDescription = if (showBeforeOriginal) tr("Ver después", "Show after") else tr("Ver antes", "Show before"),
                                tint = if (showBeforeOriginal) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showIntroDialog) {
        AlertDialog(
            onDismissRequest = {
                if (dontShowIntroAgain) {
                    onUpdateSettings { it.copy(hideClockMaskIntro = true) }
                }
                showIntroDialog = false
            },
            containerColor = ext.elevatedSurface,
            title = {
                Text(
                    text = tr("Cómo usar el modo borrado", "How to use eraser mode"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            "Oculta partes del reloj detrás de tu fondo para crear el efecto de profundidad:",
                            "Hide parts of the clock behind your wallpaper to create the depth effect:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                    ClockIntroTipRow(
                        icon = Icons.Outlined.AutoFixOff,
                        title = tr("Toca para situar, desliza para trazar", "Tap to aim, drag to draw"),
                        body = tr(
                            "Al tocar ves dónde queda el pincel adelantado al dedo; solo borra o restaura al deslizar.",
                            "Tapping shows the offset brush tip; it only erases or restores once you drag."
                        )
                    )
                    ClockIntroTipRow(
                        icon = Icons.Outlined.Brush,
                        title = tr("Borrar y restaurar", "Erase & restore"),
                        body = tr(
                            "Cambia entre Borrar y Restaurar abajo; haz doble toque en cualquiera para abrir los ajustes del pincel.",
                            "Switch between Erase and Restore below; double-tap either one to open brush settings."
                        )
                    )
                    ClockIntroTipRow(
                        icon = Icons.Outlined.Layers,
                        title = tr("Mapa 0–9 en colores", "Color-coded 0–9 map"),
                        body = tr(
                            "Actívalo para ver todos los números futuros y borrar sin dejar huecos.",
                            "Enable it to preview all future digits so you don't leave unmasked gaps."
                        )
                    )
                    ClockIntroTipRow(
                        icon = Icons.Outlined.ZoomOutMap,
                        title = tr("Zoom con 2 dedos", "2-finger zoom"),
                        body = tr(
                            "Pellizca para acercar hasta 12× y pulsa el icono de comparar para ver el antes y después.",
                            "Pinch to zoom up to 12× and use Compare to check before and after."
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { dontShowIntroAgain = !dontShowIntroAgain }
                            .padding(vertical = 4.dp)
                            .testTag("clock_mask_intro_dont_show_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = dontShowIntroAgain,
                            onCheckedChange = { dontShowIntroAgain = it },
                            modifier = Modifier.testTag("clock_mask_intro_dont_show_checkbox")
                        )
                        Text(
                            text = tr("No volver a mostrar de nuevo", "Don't show again"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (dontShowIntroAgain) {
                            onUpdateSettings { it.copy(hideClockMaskIntro = true) }
                        }
                        showIntroDialog = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("clock_mask_intro_confirm_button")
                ) {
                    Text(tr("Entendido", "Got it"))
                }
            },
            modifier = Modifier.testTag("clock_mask_intro_dialog")
        )
    }
}

@Composable
private fun ClockIntroTipRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    val ext = SeedbedThemeDefaults.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
        }
    }
}

private fun drawMaskStroke(
    canvas: Canvas,
    stroke: MaskStroke,
    width: Int,
    height: Int
) {
    if (stroke.points.isEmpty()) return
    val radiusPx = stroke.radiusNorm * height
    if (stroke.points.size == 1) {
        val pt = stroke.points.first()
        drawMaskDot(canvas, pt.x * width, pt.y * height, radiusPx, stroke.softness, stroke.isErase)
        return
    }
    for (i in 0 until stroke.points.lastIndex) {
        val a = stroke.points[i]
        val b = stroke.points[i + 1]
        drawMaskSegment(
            canvas = canvas,
            fromX = a.x * width,
            fromY = a.y * height,
            toX = b.x * width,
            toY = b.y * height,
            radiusPx = radiusPx,
            softness = stroke.softness,
            isErase = stroke.isErase
        )
    }
}

private fun drawMaskSegment(
    canvas: Canvas,
    fromX: Float,
    fromY: Float,
    toX: Float,
    toY: Float,
    radiusPx: Float,
    softness: Float,
    isErase: Boolean
) {
    val dist = hypot(toX - fromX, toY - fromY)
    val step = (radiusPx * 0.22f).coerceAtLeast(1.2f)
    val steps = ceil(dist / step).toInt().coerceAtLeast(1)
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val x = fromX + (toX - fromX) * t
        val y = fromY + (toY - fromY) * t
        drawMaskDot(canvas, x, y, radiusPx, softness, isErase)
    }
}

private fun drawMaskDot(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radiusPx: Float,
    softness: Float,
    isErase: Boolean
) {
    val r = radiusPx.coerceAtLeast(0.85f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (isErase) {
        if (softness <= 0.05f) {
            paint.color = android.graphics.Color.WHITE
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        } else {
            val innerStop = (1f - softness * 0.85f).coerceIn(0.05f, 0.95f)
            paint.shader = RadialGradient(
                cx,
                cy,
                r,
                intArrayOf(
                    android.graphics.Color.WHITE,
                    android.graphics.Color.WHITE,
                    android.graphics.Color.TRANSPARENT
                ),
                floatArrayOf(0f, innerStop, 1f),
                Shader.TileMode.CLAMP
            )
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        }
    } else {
        if (softness <= 0.05f) {
            paint.color = android.graphics.Color.TRANSPARENT
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        } else {
            val innerStop = (1f - softness * 0.85f).coerceIn(0.05f, 0.95f)
            paint.shader = RadialGradient(
                cx,
                cy,
                r,
                intArrayOf(
                    android.graphics.Color.WHITE,
                    android.graphics.Color.WHITE,
                    android.graphics.Color.TRANSPARENT
                ),
                floatArrayOf(0f, innerStop, 1f),
                Shader.TileMode.CLAMP
            )
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        }
    }
    canvas.drawCircle(cx, cy, r, paint)
}

/**
 * Dedicated full-screen preview window showing the actual desktop wallpaper behind the Clock Widget,
 * running automatic foreground segmentation with adjustable sensitivity and 1-tap apply.
 */
@Composable
fun DepthClockAutoPreviewDialog(
    settings: SeedbedSettings,
    isLandscape: Boolean,
    widgetBoundsInRoot: Rect,
    rootSizePx: IntSize,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit,
    onOpenManualEditor: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = SeedbedThemeDefaults.colors
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val usesLandscapeClock = settings.usesLandscapeClock(isLandscape)
    val clockCfg = remember(settings, isLandscape) { settings.effectiveClockConfig(isLandscape) }

    val effectiveMode = settings.effectiveWallpaperMode(isLandscape)
    val effectiveTone = settings.effectiveWallpaperTone(isLandscape)
    val effectiveDim = settings.effectiveSystemWallpaperDim(isLandscape)
    val effectiveCustomPath = settings.effectiveCustomWallpaperPath(isLandscape)
    val effectiveCustomVersion = settings.effectiveCustomWallpaperVersion(isLandscape)

    val toneOverlayArgb = remember(effectiveTone, effectiveDim) {
        val alpha = effectiveDim.coerceIn(0f, 0.85f)
        when (effectiveTone) {
            WallpaperTone.NONE -> null
            WallpaperTone.DARKEN -> Color.Black.copy(alpha = alpha).toArgb()
        }
    }

    var sensitivity by remember { mutableFloatStateOf(0.55f) }
    var showOriginalBefore by remember { mutableStateOf(false) }
    var isApplying by remember { mutableStateOf(false) }
    var pickedRefPath by remember { mutableStateOf<String?>(null) }
    var pickedRefVersion by remember { mutableLongStateOf(0L) }
    var capturedScreenBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    BackHandler(enabled = !isApplying) { onDismiss() }

    val refPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = WallpaperHelper.savePickedWallpaper(
                    context = context,
                    uri = uri,
                    isLandscape = isLandscape
                )
                if (saved != null) {
                    val v = System.currentTimeMillis()
                    pickedRefPath = saved
                    pickedRefVersion = v
                    onUpdateSettings { s ->
                        if (isLandscape && s.separateLandscapeWallpaper) {
                            s.copy(
                                landscapeWallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                                landscapeCustomWallpaperPath = saved,
                                landscapeCustomWallpaperVersion = v
                            )
                        } else {
                            s.copy(
                                wallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                                customWallpaperPath = saved,
                                customWallpaperVersion = v
                            )
                        }
                    }
                }
            }
        }
    }

    val desktopBitmap by produceState<Bitmap?>(
        initialValue = null,
        effectiveMode,
        effectiveCustomPath,
        effectiveCustomVersion,
        toneOverlayArgb,
        pickedRefPath,
        pickedRefVersion
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val activePath = pickedRefPath ?: effectiveCustomPath
            val activeMode = if (pickedRefPath != null) WallpaperMode.CUSTOM_PHOTO else effectiveMode
            WallpaperHelper.loadFullClockEditorWallpaper(
                context = context,
                cutoutPhotoFile = null,
                wallpaperMode = activeMode,
                customWallpaperPath = activePath,
                toneOverlayArgb = toneOverlayArgb,
                allowSystemWallpaperFallback = true
            )
        }
    }

    val sourcePreviewBitmap = capturedScreenBitmap ?: desktopBitmap

    val rootW = rootSizePx.width.toFloat().coerceAtLeast(1f)
    val rootH = rootSizePx.height.toFloat().coerceAtLeast(1f)
    val hasValidBounds = !widgetBoundsInRoot.isEmpty && rootSizePx.width > 0 && rootSizePx.height > 0
    val leftFrac = if (hasValidBounds) (widgetBoundsInRoot.left / rootW).coerceIn(0f, 0.9f) else 0.08f
    val topFrac = if (hasValidBounds) (widgetBoundsInRoot.top / rootH).coerceIn(0f, 0.9f) else 0.14f
    val rightFrac = if (hasValidBounds) (widgetBoundsInRoot.right / rootW).coerceIn(leftFrac + 0.08f, 1f) else 0.92f
    val bottomFrac = if (hasValidBounds) (widgetBoundsInRoot.bottom / rootH).coerceIn(topFrac + 0.08f, 1f) else 0.42f

    val previewMaskBitmap by produceState<Bitmap?>(
        initialValue = null,
        sourcePreviewBitmap,
        sensitivity,
        leftFrac,
        topFrac,
        rightFrac,
        bottomFrac
    ) {
        val src = sourcePreviewBitmap
        if (src == null) {
            value = null
            return@produceState
        }
        value = WallpaperHelper.computeAutoClockDepthMaskFromBitmap(
            sourceBitmap = src,
            recycleSource = false,
            isStandaloneCrop = false,
            widgetLeftFrac = leftFrac,
            widgetTopFrac = topFrac,
            widgetRightFrac = rightFrac,
            widgetBottomFrac = bottomFrac,
            sensitivity = sensitivity,
            permissiveForPreview = true
        )
    }

    val previewImageBitmap = remember(sourcePreviewBitmap) { sourcePreviewBitmap?.asImageBitmap() }
    val previewMaskImage = remember(previewMaskBitmap) { previewMaskBitmap?.asImageBitmap() }

    val formattedTime = remember {
        val pattern = if (clockCfg.use24Hour) "HH:mm" else "hh:mm"
        java.text.SimpleDateFormat(pattern, Locale.getDefault()).format(java.util.Date())
    }
    val formattedDate = remember {
        java.text.SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(java.util.Date()).uppercase(Locale.getDefault())
    }

    val inkPalette = rememberSurfaceInkPalette(
        settings = settings,
        surfaceColor = Color.Transparent,
        hasFrost = false,
        isLandscape = isLandscape
    )
    val digitColor = when (clockCfg.colorPreset) {
        "ADAPTIVE" -> inkPalette.primary
        "ACCENT" -> Color.White.copy(alpha = 0.35f).compositeOver(colorScheme.primary)
        else -> Color(0xFFFDFCFA)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(85f)
            .background(if (ext.isDark) Color(0xFF0E1012) else Color(0xFFECEAE4))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("clock_auto_preview_dialog")
    ) {
        // Real desktop wallpaper backdrop + Clock overlay inside scaled screen preview
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ext.elevatedSurface.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .border(1.dp, ext.border, RoundedCornerShape(999.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isApplying,
                        modifier = Modifier.testTag("clock_auto_preview_close")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = tr("Cerrar", "Close"),
                            tint = colorScheme.onSurface
                        )
                    }
                    Text(
                        text = tr("Profundidad con escritorio", "Desktop depth preview"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenManualEditor()
                        },
                        modifier = Modifier.testTag("clock_auto_preview_manual_btn")
                    ) {
                        Text(tr("Goma", "Eraser"))
                    }
                }
            }

            // Desktop canvas preview showing the user's real wallpaper & live cutout
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val screenAspect = (rootW / rootH).coerceIn(0.42f, 2.2f)
                val frameW: androidx.compose.ui.unit.Dp
                val frameH: androidx.compose.ui.unit.Dp
                if (maxWidth / maxHeight.coerceAtLeast(1.dp) > screenAspect) {
                    frameH = maxHeight
                    frameW = maxHeight * screenAspect
                } else {
                    frameW = maxWidth
                    frameH = maxWidth / screenAspect
                }

                Box(
                    modifier = Modifier
                        .size(frameW, frameH)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF1A1E22))
                        .border(1.5.dp, ext.border, RoundedCornerShape(26.dp))
                ) {
                    if (previewImageBitmap != null) {
                        Image(
                            bitmap = previewImageBitmap,
                            contentDescription = tr("Fondo de escritorio", "Desktop wallpaper"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        0f to Color(0xFF5D7688),
                                        1f to Color(0xFF233038)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Text(
                                    text = tr(
                                        "No se pudo leer el fondo animado del sistema directamente.",
                                        "System live wallpaper cannot be read directly."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        OutlinedButton(
                                            onClick = {
                                                if (SeedbedAccessibilityService.isConnected()) {
                                                    isCapturing = true
                                                    scope.launch {
                                                        val cap = SeedbedAccessibilityService.captureCleanScreenBitmap(context)
                                                        if (cap != null) capturedScreenBitmap = cap
                                                        isCapturing = false
                                                    }
                                                } else {
                                                    SeedbedAccessibilityService.openAccessibilitySettings(context)
                                                }
                                            }
                                        ) {
                                            Text(tr("Capturar", "Capture"), color = Color.White)
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            refPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    ) {
                                        Text(tr("Elegir fondo", "Pick wallpaper"))
                                    }
                                }
                            }
                        }
                    }

                    // Position Clock cleanly at widget bounds inside desktop preview
                    val clockOffsetX = frameW * leftFrac
                    val clockOffsetY = frameH * topFrac
                    val clockW = frameW * (rightFrac - leftFrac)
                    val clockH = frameH * (bottomFrac - topFrac)

                    val activeMask = if (!showOriginalBefore) previewMaskImage else null
                    val maskModifier = if (activeMask != null) {
                        Modifier
                            .graphicsLayer(
                                alpha = clockCfg.opacity.coerceIn(0.15f, 1f),
                                compositingStrategy = CompositingStrategy.Offscreen
                            )
                            .drawWithContent {
                                drawContent()
                                drawImage(
                                    image = activeMask,
                                    dstSize = IntSize(
                                        size.width.roundToInt().coerceAtLeast(1),
                                        size.height.roundToInt().coerceAtLeast(1)
                                    ),
                                    blendMode = BlendMode.DstOut,
                                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                                )
                            }
                    } else {
                        Modifier.graphicsLayer(alpha = clockCfg.opacity.coerceIn(0.15f, 1f))
                    }

                    ClockDateAndDigitsContent(
                        formattedTime = formattedTime,
                        formattedDate = formattedDate,
                        hasDate = clockCfg.showDate,
                        clockFontStyle = clockCfg.fontStyle,
                        digitColor = digitColor,
                        clockShowColon = clockCfg.showColon,
                        modifier = Modifier
                            .offset(x = clockOffsetX, y = clockOffsetY)
                            .size(clockW, clockH)
                            .then(maskModifier)
                    )
                }
            }

            // Bottom control card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ext.elevatedSurface.copy(alpha = 0.96f),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .border(1.dp, ext.border, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    sourcePreviewBitmap == null -> tr("Elige o captura un fondo", "Pick or capture a wallpaper")
                                    previewMaskImage != null -> tr("Recorte automático detectado", "Auto depth cutout detected")
                                    else -> tr("Sube la sensibilidad o edita con goma", "Increase sensitivity or use eraser")
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "Se aplicará directamente sobre el escritorio sin superponer imágenes.",
                                    "Applied directly over your desktop without pasting an extra image on top."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                        FilterChip(
                            selected = showOriginalBefore,
                            onClick = { showOriginalBefore = !showOriginalBefore },
                            label = { Text(tr("Antes", "Before")) },
                            modifier = Modifier.testTag("clock_auto_preview_before_chip")
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr("Sensibilidad del sujeto", "Subject sensitivity"), style = MaterialTheme.typography.labelLarge)
                            Text("${(sensitivity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                        Slider(
                            value = sensitivity,
                            onValueChange = { sensitivity = it },
                            valueRange = 0.1f..0.95f,
                            modifier = Modifier.testTag("clock_auto_preview_sensitivity_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                refPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Cambiar fondo", "Change wallpaper"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                val mask = previewMaskBitmap ?: return@Button
                                if (isApplying) return@Button
                                isApplying = true
                                scope.launch {
                                    val aspect = ((rightFrac - leftFrac) * rootW / ((bottomFrac - topFrac) * rootH).coerceAtLeast(1f))
                                        .coerceIn(0.6f, 4f)
                                    val targetW = 1024
                                    val targetH = (targetW / aspect).roundToInt().coerceIn(256, 1024)
                                    val scaled = Bitmap.createScaledBitmap(mask, targetW, targetH, true)
                                    val savedPath = WallpaperHelper.saveClockMask(
                                        context = context,
                                        bitmap = scaled,
                                        isLandscapeMask = usesLandscapeClock
                                    )
                                    if (scaled != mask) scaled.recycle()
                                    if (savedPath != null) {
                                        val nowTs = System.currentTimeMillis()
                                        onUpdateSettings { s ->
                                            s.withClockConfig(isLandscape) { cfg ->
                                                cfg.copy(
                                                    depthEnabled = true,
                                                    cutoutPhotoPath = null,
                                                    cutoutPhotoVersion = nowTs,
                                                    depthMaskPath = savedPath,
                                                    depthMaskVersion = nowTs
                                                )
                                            }
                                        }
                                    }
                                    isApplying = false
                                    onDismiss()
                                }
                            },
                            enabled = previewMaskBitmap != null && !isApplying && !isCapturing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("clock_auto_preview_apply_button")
                        ) {
                            if (isApplying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.onPrimary
                                )
                            } else {
                                Text(tr("Aplicar automáticamente", "Apply automatically"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
