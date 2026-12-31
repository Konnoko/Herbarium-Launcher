package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.service.WallpaperHelper
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.SeedbedThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal val OswaldClockFontFamily = FontFamily(
    Font(R.font.oswald, FontWeight.Bold)
)

internal fun resolveClockFontFamily(fontStyle: String): FontFamily = when (fontStyle) {
    "MODERN" -> InterFontFamily
    "EDITORIAL" -> NewsreaderFontFamily
    else -> OswaldClockFontFamily
}

internal fun computeClockFontSizeSp(
    availH: Float,
    availW: Float,
    hasDate: Boolean,
    fontStyle: String
) = run {
    val heightDriven = if (hasDate) availH * 0.78f else availH * 0.90f
    val widthFactor = when (fontStyle) {
        "OSWALD" -> 0.41f
        "EDITORIAL" -> 0.30f
        else -> 0.28f
    }
    val widthDriven = availW * widthFactor
    minOf(heightDriven, widthDriven).coerceIn(28f, 196f).sp
}

internal fun computeDateFontSizeSp(availH: Float) =
    (availH * 0.082f).coerceIn(10f, 14f).sp

@Composable
internal fun rememberClockTypeface(fontStyle: String): android.graphics.Typeface {
    val context = LocalContext.current
    return remember(context, fontStyle) {
        val resId = when (fontStyle) {
            "MODERN" -> R.font.inter
            "EDITORIAL" -> R.font.newsreader
            else -> R.font.oswald
        }
        val base = ResourcesCompat.getFont(context, resId) ?: android.graphics.Typeface.DEFAULT
        android.graphics.Typeface.create(base, android.graphics.Typeface.BOLD)
    }
}

@Composable
internal fun rememberClockDateTypeface(): android.graphics.Typeface {
    val context = LocalContext.current
    return remember(context) {
        val base = ResourcesCompat.getFont(context, R.font.inter) ?: android.graphics.Typeface.DEFAULT
        android.graphics.Typeface.create(base, android.graphics.Typeface.BOLD)
    }
}

/**
 * Renders the clock date and giant digits using exact glyph ink bounds (Paint.getTextBounds)
 * so tall-ascender fonts like Oswald NEVER clip at the top/bottom edges or chop off drop shadows.
 * Shared verbatim by both DepthClockWidget and ClockMaskEditorOverlay so saved cutout masks align 1:1.
 */
@Composable
internal fun ClockDateAndDigitsContent(
    formattedTime: String,
    formattedDate: String,
    hasDate: Boolean,
    clockFontStyle: String,
    digitColor: Color,
    clockShowColon: Boolean = true,
    showAllDigitsMap: Boolean = false,
    allDigitsMapColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
    timeModifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val digitTypeface = rememberClockTypeface(clockFontStyle)
    val dateTypeface = rememberClockDateTypeface()

    val digitPaint = remember(digitTypeface, clockFontStyle) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = digitTypeface
            textAlign = android.graphics.Paint.Align.CENTER
            letterSpacing = if (clockFontStyle == "OSWALD") -0.014f else -0.024f
        }
    }
    val datePaint = remember(dateTypeface) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = dateTypeface
            textAlign = android.graphics.Paint.Align.CENTER
            letterSpacing = 0.14f
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availHDp = maxHeight.value
        val dateFontSizePx = with(density) { computeDateFontSizeSp(availHDp).toPx() }
        val padHPx = with(density) { 6.dp.toPx() }
        val topPadPx = with(density) { 6.dp.toPx() }
        // Generous bottom clearance so curved digit overshoots (0,3,5,6,8,9) AND downward drop shadow never clip
        val bottomClearancePx = with(density) { 10.dp.toPx() }
        val dateGapPx = with(density) { 8.dp.toPx() }
        val shadowBlurPx = 14f
        val shadowOffsetYPx = 3f
        val digitColorArgb = digitColor.toArgb()
        val mapColorArgb = allDigitsMapColor.copy(alpha = 1f).toArgb()
        val dateColorArgb = digitColor.copy(alpha = 0.92f).toArgb()
        val digitShadowArgb = Color.Black.copy(alpha = 0.28f).toArgb()
        val dateShadowArgb = Color.Black.copy(alpha = 0.42f).toArgb()
        val maxTextSizePx = with(density) { 196.sp.toPx() }
        val minTextSizePx = with(density) { 26.sp.toPx() }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(timeModifier)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@Canvas

            val dateBounds = android.graphics.Rect()
            val dateInkH = if (hasDate) {
                datePaint.textSize = dateFontSizePx
                datePaint.getTextBounds(formattedDate, 0, formattedDate.length, dateBounds)
                dateBounds.height().toFloat().coerceAtLeast(dateFontSizePx * 0.72f)
            } else {
                0f
            }

            val topReservePx = if (hasDate) {
                topPadPx + dateInkH + dateGapPx
            } else {
                topPadPx
            }

            val usableW = (w - padHPx * 2f).coerceAtLeast(1f)
            val usableH = (h - topReservePx - bottomClearancePx).coerceAtLeast(1f)

            // Measure ink bounds across ALL digits and lock each digit to a fixed tabular slot width
            // so digits NEVER shift sideways when changing (e.g. 11:11 -> 20:58) and the 0-9 map aligns 1:1.
            val refDigits = "0123456789"
            val hasColonSplit = formattedTime.contains(":")
            val hoursPart = if (hasColonSplit) formattedTime.substringBefore(":") else ""
            val minutesPart = if (hasColonSplit) formattedTime.substringAfter(":") else ""

            digitPaint.textSize = 100f
            val unitBounds = android.graphics.Rect()
            digitPaint.getTextBounds(refDigits, 0, refDigits.length, unitBounds)
            val unitInkH = unitBounds.height().toFloat().coerceAtLeast(1f)
            val unitMaxDigitW = (0..9).maxOf { digitPaint.measureText(it.toString()) }.coerceAtLeast(1f)
            val unitW = if (hasColonSplit) {
                (hoursPart.length * unitMaxDigitW +
                    digitPaint.measureText(":") +
                    minutesPart.length * unitMaxDigitW).coerceAtLeast(1f)
            } else {
                digitPaint.measureText(formattedTime).coerceAtLeast(1f)
            }

            val scaleByH = (usableH * 0.88f) / unitInkH
            val scaleByW = usableW / unitW
            val textSizePx = (100f * minOf(scaleByH, scaleByW)).coerceIn(minTextSizePx, maxTextSizePx)

            digitPaint.textSize = textSizePx
            val digitBounds = android.graphics.Rect()
            digitPaint.getTextBounds(refDigits, 0, refDigits.length, digitBounds)
            val inkH = digitBounds.height().toFloat()

            // Center the entire [date + gap + digits] visual group cleanly inside [topPadPx .. h - bottomClearancePx]
            val groupH = if (hasDate) dateInkH + dateGapPx + inkH else inkH
            val safeCenterY = (topPadPx + (h - bottomClearancePx)) * 0.5f
            val groupTop = (safeCenterY - groupH * 0.5f).coerceIn(
                topPadPx,
                (h - bottomClearancePx - groupH).coerceAtLeast(topPadPx)
            )
            val digitTop = if (hasDate) groupTop + dateInkH + dateGapPx else groupTop
            val maxAllowedDigitTop = (h - bottomClearancePx - inkH).coerceAtLeast(topReservePx)
            val finalDigitTop = digitTop.coerceIn(topReservePx, maxAllowedDigitTop)
            val digitBaselineY = finalDigitTop - digitBounds.top.toFloat()

            if (hasDate) {
                val dateTop = (finalDigitTop - dateGapPx - dateInkH).coerceAtLeast(topPadPx)
                val dateBaselineY = dateTop - dateBounds.top.toFloat()
                datePaint.textSize = dateFontSizePx
                datePaint.color = dateColorArgb
                datePaint.setShadowLayer(6f, 0f, 1f, dateShadowArgb)
                drawContext.canvas.nativeCanvas.drawText(formattedDate, w * 0.5f, dateBaselineY, datePaint)
            }

            val canvas = drawContext.canvas.nativeCanvas
            if (hasColonSplit) {
                val slotW = (0..9).maxOf { digitPaint.measureText(it.toString()) }.coerceAtLeast(1f)
                val colonW = digitPaint.measureText(":")
                val totalW = hoursPart.length * slotW + colonW + minutesPart.length * slotW
                val startX = (w - totalW) * 0.5f
                val colonCenterX = startX + hoursPart.length * slotW + colonW * 0.5f

                // Optional distinct-colored 0-9 silhouette layer underneath live time (erased together via DstOut)
                if (showAllDigitsMap && allDigitsMapColor.alpha > 0.01f) {
                    val mapAlphaInt = (allDigitsMapColor.alpha.coerceIn(0.15f, 0.90f) * 255f).roundToInt()
                    val saveId = canvas.saveLayerAlpha(0f, 0f, w, h, mapAlphaInt)
                    digitPaint.color = mapColorArgb
                    digitPaint.clearShadowLayer()
                    digitPaint.textAlign = android.graphics.Paint.Align.CENTER

                    for (i in hoursPart.indices) {
                        val cx = startX + (i + 0.5f) * slotW
                        for (d in '0'..'9') {
                            canvas.drawText(d.toString(), cx, digitBaselineY, digitPaint)
                        }
                    }
                    if (clockShowColon) {
                        canvas.drawText(":", colonCenterX, digitBaselineY, digitPaint)
                    }
                    for (i in minutesPart.indices) {
                        val cx = startX + hoursPart.length * slotW + colonW + (i + 0.5f) * slotW
                        for (d in '0'..'9') {
                            canvas.drawText(d.toString(), cx, digitBaselineY, digitPaint)
                        }
                    }
                    canvas.restoreToCount(saveId)
                }

                // Active time numerals in their primary color on top
                digitPaint.color = digitColorArgb
                digitPaint.setShadowLayer(shadowBlurPx, 0f, shadowOffsetYPx, digitShadowArgb)
                digitPaint.textAlign = android.graphics.Paint.Align.CENTER

                for (i in hoursPart.indices) {
                    val cx = startX + (i + 0.5f) * slotW
                    canvas.drawText(hoursPart[i].toString(), cx, digitBaselineY, digitPaint)
                }
                if (clockShowColon) {
                    canvas.drawText(":", colonCenterX, digitBaselineY, digitPaint)
                }
                for (i in minutesPart.indices) {
                    val cx = startX + hoursPart.length * slotW + colonW + (i + 0.5f) * slotW
                    canvas.drawText(minutesPart[i].toString(), cx, digitBaselineY, digitPaint)
                }
            } else {
                digitPaint.color = digitColorArgb
                digitPaint.setShadowLayer(shadowBlurPx, 0f, shadowOffsetYPx, digitShadowArgb)
                digitPaint.textAlign = android.graphics.Paint.Align.CENTER
                canvas.drawText(formattedTime, w * 0.5f, digitBaselineY, digitPaint)
            }
        }
    }
}

@Composable
fun DepthClockWidget(
    settings: SeedbedSettings,
    isLandscape: Boolean,
    rootSizePx: IntSize,
    modifier: Modifier = Modifier,
    isInteractivePreview: Boolean = false,
    onBoundsChanged: ((Rect) -> Unit)? = null,
    onDateClick: (() -> Unit)? = null,
    onTimeClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val ext = SeedbedThemeDefaults.colors

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val cur = System.currentTimeMillis()
            nowMs = cur
            val nextMinuteDelay = (60_000L - (cur % 60_000L)).coerceIn(500L, 60_000L)
            delay(nextMinuteDelay + 50L)
        }
    }

    val clockCfg = remember(settings, isLandscape) {
        settings.effectiveClockConfig(isLandscape)
    }

    val lang = LocalAppLanguage.current
    val timePattern = if (clockCfg.use24Hour) "HH:mm" else "hh:mm"
    val locale = remember(lang) {
        if (lang == AppLanguage.ENGLISH) Locale.ENGLISH else Locale.forLanguageTag("es-ES")
    }
    val datePattern = if (lang == AppLanguage.ENGLISH) "EEE, MMM d" else "EEE, d MMM"
    val formattedTime = remember(nowMs / 60_000L, timePattern, locale) {
        SimpleDateFormat(timePattern, locale).format(Date(nowMs))
    }
    val formattedDate = remember(nowMs / 60_000L, datePattern, locale) {
        SimpleDateFormat(datePattern, locale).format(Date(nowMs)).uppercase(locale)
    }

    var widgetBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

    val effectiveWallpaperMode = settings.effectiveWallpaperMode(isLandscape)
    val effectiveWallpaperTone = settings.effectiveWallpaperTone(isLandscape)
    val effectiveWallpaperDim = settings.effectiveSystemWallpaperDim(isLandscape)
    val effectiveCustomPath = settings.effectiveCustomWallpaperPath(isLandscape)
    val effectiveCustomVersion = settings.effectiveCustomWallpaperVersion(isLandscape)

    val cutoutFile = remember(clockCfg.cutoutPhotoPath, clockCfg.cutoutPhotoVersion) {
        clockCfg.cutoutPhotoPath?.let(::File)?.takeIf { it.exists() }
    }
    val hasStandaloneClockPhoto = cutoutFile != null

    val cornerRadius = if (settings.applyDockStyleToWidgets) settings.dockCornerRadius.dp else 24.dp
    val shape = RoundedCornerShape(cornerRadius)

    val toneOverlayArgb = remember(effectiveWallpaperTone, effectiveWallpaperDim) {
        val alpha = effectiveWallpaperDim.coerceIn(0f, 0.85f)
        when (effectiveWallpaperTone) {
            WallpaperTone.NONE -> null
            WallpaperTone.DARKEN -> Color.Black.copy(alpha = alpha).toArgb()
        }
    }

    val isManualMode = clockCfg.depthEnabled

    val manualMaskBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        isManualMode,
        clockCfg.depthMaskPath,
        clockCfg.depthMaskVersion
    ) {
        if (!isManualMode || clockCfg.depthMaskPath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = WallpaperHelper.loadClockMask(clockCfg.depthMaskPath)?.asImageBitmap()
    }

    val rootW = rootSizePx.width.toFloat()
    val rootH = rootSizePx.height.toFloat()
    val isWidgetSettledOnScreen = !widgetBoundsInRoot.isEmpty &&
        rootW > 20f &&
        rootH > 20f &&
        widgetBoundsInRoot.left >= -12f &&
        widgetBoundsInRoot.right <= rootW + 12f
    val autoLeftPct = if (isWidgetSettledOnScreen) ((widgetBoundsInRoot.left / rootW).coerceIn(0f, 1f) * 50f).roundToInt() else -1
    val autoTopPct = if (isWidgetSettledOnScreen) ((widgetBoundsInRoot.top / rootH).coerceIn(0f, 1f) * 50f).roundToInt() else -1
    val autoRightPct = if (isWidgetSettledOnScreen) ((widgetBoundsInRoot.right / rootW).coerceIn(0f, 1f) * 50f).roundToInt() else -1
    val autoBottomPct = if (isWidgetSettledOnScreen) ((widgetBoundsInRoot.bottom / rootH).coerceIn(0f, 1f) * 50f).roundToInt() else -1

    val autoMaskBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        isManualMode,
        clockCfg.depthMaskPath,
        cutoutFile?.absolutePath,
        clockCfg.cutoutPhotoVersion,
        effectiveWallpaperMode,
        effectiveCustomPath,
        effectiveCustomVersion,
        autoLeftPct,
        autoTopPct,
        autoRightPct,
        autoBottomPct
    ) {
        if (!isManualMode || !clockCfg.depthMaskPath.isNullOrBlank() || autoLeftPct < 0) {
            value = null
            return@produceState
        }
        val sourceVersion = if (cutoutFile != null) clockCfg.cutoutPhotoVersion else effectiveCustomVersion
        val bmp = WallpaperHelper.computeAutoClockDepthMask(
            context = context,
            cutoutPhotoFile = cutoutFile,
            wallpaperMode = effectiveWallpaperMode,
            customWallpaperPath = effectiveCustomPath,
            sourceVersion = sourceVersion,
            widgetLeftFrac = autoLeftPct / 50f,
            widgetTopFrac = autoTopPct / 50f,
            widgetRightFrac = autoRightPct / 50f,
            widgetBottomFrac = autoBottomPct / 50f
        )
        value = bmp?.asImageBitmap()
    }

    val inkPalette = rememberSurfaceInkPalette(
        settings = settings,
        surfaceColor = if (hasStandaloneClockPhoto) Color.Black.copy(alpha = 0.25f) else Color.Transparent,
        hasFrost = false,
        isLandscape = isLandscape
    )

    val digitColor = when (clockCfg.colorPreset) {
        "ADAPTIVE" -> inkPalette.primary
        "ACCENT" -> {
            val base = MaterialTheme.colorScheme.primary
            Color.White.copy(alpha = 0.35f).compositeOver(base)
        }
        else -> Color(0xFFFDFCFA)
    }

    val fontFamily = resolveClockFontFamily(clockCfg.fontStyle)

    val activeDepthMask = manualMaskBitmap ?: autoMaskBitmap
    val useManualMask = isManualMode && activeDepthMask != null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (hasStandaloneClockPhoto || isInteractivePreview) {
                    Modifier.clip(shape)
                } else {
                    Modifier
                }
            )
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInRoot()
                if (!bounds.isEmpty && bounds != widgetBoundsInRoot) {
                    widgetBoundsInRoot = bounds
                    onBoundsChanged?.invoke(bounds)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Optional self-contained depth photo card when user picked a dedicated photo
        if (cutoutFile != null) {
            val req = remember(cutoutFile.absolutePath, clockCfg.cutoutPhotoVersion) {
                ImageRequest.Builder(context)
                    .data(cutoutFile)
                    .size(coil.size.Size.ORIGINAL)
                    .crossfade(false)
                    .memoryCacheKey("clock_bg_${cutoutFile.absolutePath}_${clockCfg.cutoutPhotoVersion}")
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isInteractivePreview && effectiveCustomPath.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xFF6B8596),
                            0.55f to Color(0xFF4C636E),
                            1.0f to Color(0xFF28343B)
                        )
                    )
            )
        }

        // Compute giant legible condensed numerals fitted neatly inside widget bounds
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

        val clockOpacity = clockCfg.opacity.coerceIn(0.15f, 1f)
        val manualMaskModifier = if (useManualMask && activeDepthMask != null) {
            val mask = activeDepthMask
            Modifier
                .graphicsLayer(
                    alpha = clockOpacity,
                    compositingStrategy = CompositingStrategy.Offscreen
                )
                .drawWithContent {
                    drawContent()
                    drawImage(
                        image = mask,
                        dstSize = IntSize(
                            size.width.roundToInt().coerceAtLeast(1),
                            size.height.roundToInt().coerceAtLeast(1)
                        ),
                        blendMode = BlendMode.DstOut,
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                    )
                }
        } else if (clockOpacity < 0.999f) {
            Modifier.graphicsLayer(
                alpha = clockOpacity,
                compositingStrategy = CompositingStrategy.Offscreen
            )
        } else {
            Modifier
        }

        // Giant editorial clock + optional date. When a manual mask is saved,
        // DstOut punches transparent holes so the real wallpaper shines straight through.
        ClockDateAndDigitsContent(
            formattedTime = formattedTime,
            formattedDate = formattedDate,
            hasDate = hasDate,
            clockFontStyle = clockCfg.fontStyle,
            digitColor = digitColor,
            clockShowColon = clockCfg.showColon,
            modifier = Modifier
                .fillMaxSize()
                .then(manualMaskModifier)
        )

        // Invisible overlay tap targets so Date (Calendar) and Time (Clock) are easy to tap
        // without altering Text layout metrics, clipping digits, or shifting the saved cutout mask.
        if (onDateClick != null || onTimeClick != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (hasDate && onDateClick != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.34f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDateClick
                            )
                    )
                }
                if (onTimeClick != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (hasDate && onDateClick != null) 0.66f else 1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onTimeClick
                            )
                    )
                }
            }
        }
    }
}
