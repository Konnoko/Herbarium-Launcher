package com.example.service

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import androidx.core.graphics.ColorUtils
import com.example.data.preferences.WallpaperMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

object WallpaperHelper {
    private const val PORTRAIT_FILE_NAME = "seedbed_custom_wallpaper.jpg"
    private const val LANDSCAPE_FILE_NAME = "seedbed_custom_wallpaper_landscape.jpg"
    private const val CLOCK_PHOTO_FILE_NAME = "seedbed_clock_cutout_photo.jpg"
    private const val CLOCK_PHOTO_LANDSCAPE_FILE_NAME = "seedbed_clock_cutout_photo_landscape.jpg"
    private const val CLOCK_MASK_FILE_NAME = "seedbed_clock_depth_mask.png"
    private const val CLOCK_MASK_LANDSCAPE_FILE_NAME = "seedbed_clock_depth_mask_landscape.png"
    private val customLuminanceCache = ConcurrentHashMap<String, Float>()
    private val customAccentCache = ConcurrentHashMap<String, Int>()
    private val autoClockMaskCache = ConcurrentHashMap<String, Bitmap>()
    @Volatile
    private var cachedSystemLuminance: Float? = null
    @Volatile
    private var cachedSystemLuminanceAtMs: Long = 0L

    fun invalidateSystemWallpaperCaches() {
        cachedSystemLuminance = null
        cachedSystemLuminanceAtMs = 0L
        autoClockMaskCache.clear()
    }

    fun customWallpaperFile(context: Context, isLandscape: Boolean = false): File =
        File(context.filesDir, if (isLandscape) LANDSCAPE_FILE_NAME else PORTRAIT_FILE_NAME)

    fun clockPhotoFile(context: Context, isLandscapeClock: Boolean = false): File =
        File(context.filesDir, if (isLandscapeClock) CLOCK_PHOTO_LANDSCAPE_FILE_NAME else CLOCK_PHOTO_FILE_NAME)

    fun clockMaskFile(context: Context, isLandscapeMask: Boolean = false): File =
        File(context.filesDir, if (isLandscapeMask) CLOCK_MASK_LANDSCAPE_FILE_NAME else CLOCK_MASK_FILE_NAME)

    suspend fun saveClockMask(
        context: Context,
        bitmap: Bitmap,
        isLandscapeMask: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = clockMaskFile(context, isLandscapeMask)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun loadClockMask(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    suspend fun clearClockMask(context: Context, isLandscapeMask: Boolean = false): Unit = withContext(Dispatchers.IO) {
        runCatching { clockMaskFile(context, isLandscapeMask).delete() }
    }

    /**
     * Lightweight, cached subject/sky depth mask heuristic (~128x72 grid, <8ms, zero ML overhead)
     * so DepthClockWidget attempts automatic depth cutout by default without draining resources.
     * Returns null when the wallpaper region has no clear foreground subject (e.g., flat/minimal).
     */
    suspend fun computeAutoClockDepthMask(
        context: Context,
        cutoutPhotoFile: File?,
        wallpaperMode: WallpaperMode,
        customWallpaperPath: String?,
        sourceVersion: Long,
        widgetLeftFrac: Float,
        widgetTopFrac: Float,
        widgetRightFrac: Float,
        widgetBottomFrac: Float,
        sensitivity: Float = 0.5f,
        permissiveForPreview: Boolean = false
    ): Bitmap? = withContext(Dispatchers.Default) {
        val lPct = (widgetLeftFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        val tPct = (widgetTopFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        val rPct = (widgetRightFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        val bPct = (widgetBottomFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        if (rPct <= lPct || bPct <= tPct) return@withContext null

        val sensPct = (sensitivity.coerceIn(0f, 1f) * 100f).roundToInt()
        val sourceKey = when {
            cutoutPhotoFile != null -> "cutout:${cutoutPhotoFile.absolutePath}:$sourceVersion"
            wallpaperMode == WallpaperMode.CUSTOM_PHOTO && !customWallpaperPath.isNullOrBlank() ->
                "custom:$customWallpaperPath:$sourceVersion"
            else -> "system:${cachedSystemLuminanceAtMs}"
        }
        val cacheKey = "$sourceKey|$lPct,$tPct,$rPct,$bPct|$sensPct|$permissiveForPreview"
        autoClockMaskCache[cacheKey]?.let { if (!it.isRecycled) return@withContext it }

        val sampledWallpaper: Bitmap = when {
            cutoutPhotoFile != null -> decodeTinyBitmapFromFile(cutoutPhotoFile.absolutePath, maxSide = 640)
            !customWallpaperPath.isNullOrBlank() ->
                decodeTinyBitmapFromFile(customWallpaperPath, maxSide = 640)
            else -> tryReadTinySystemWallpaperBitmap(context, maxSide = 640)
        } ?: return@withContext null

        computeAutoClockDepthMaskFromBitmap(
            sourceBitmap = sampledWallpaper,
            recycleSource = true,
            isStandaloneCrop = cutoutPhotoFile != null,
            widgetLeftFrac = widgetLeftFrac,
            widgetTopFrac = widgetTopFrac,
            widgetRightFrac = widgetRightFrac,
            widgetBottomFrac = widgetBottomFrac,
            sensitivity = sensitivity,
            permissiveForPreview = permissiveForPreview,
            cacheKey = cacheKey
        )
    }

    suspend fun computeAutoClockDepthMaskFromBitmap(
        sourceBitmap: Bitmap,
        recycleSource: Boolean = false,
        isStandaloneCrop: Boolean = false,
        widgetLeftFrac: Float,
        widgetTopFrac: Float,
        widgetRightFrac: Float,
        widgetBottomFrac: Float,
        sensitivity: Float = 0.5f,
        permissiveForPreview: Boolean = false,
        cacheKey: String? = null
    ): Bitmap? = withContext(Dispatchers.Default) {
        val lPct = (widgetLeftFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        val tPct = (widgetTopFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        val rPct = (widgetRightFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        val bPct = (widgetBottomFrac.coerceIn(0f, 1f) * 100f).roundToInt()
        if (rPct <= lPct || bPct <= tPct) {
            if (recycleSource) sourceBitmap.recycle()
            return@withContext null
        }
        val sampledWallpaper = sourceBitmap
        val gridW = 320
        val gridH = 180
        val cropGrid = Bitmap.createBitmap(gridW, gridH, Bitmap.Config.ARGB_8888)
        try {
            val cropCanvas = Canvas(cropGrid)
            val srcW = sampledWallpaper.width.toFloat()
            val srcH = sampledWallpaper.height.toFloat()
            val srcLeft: Float
            val srcTop: Float
            val srcRight: Float
            val srcBottom: Float

            if (isStandaloneCrop) {
                // Standalone clock photo fills the widget box directly (ContentScale.Crop)
                val widgetRatio = ((rPct - lPct).coerceAtLeast(1) / (bPct - tPct).coerceAtLeast(1).toFloat())
                val srcRatio = srcW / srcH.coerceAtLeast(1f)
                if (srcRatio > widgetRatio) {
                    val cropW = srcH * widgetRatio
                    srcLeft = (srcW - cropW) * 0.5f
                    srcRight = srcLeft + cropW
                    srcTop = 0f
                    srcBottom = srcH
                } else {
                    val cropH = srcW / widgetRatio.coerceAtLeast(0.1f)
                    srcTop = (srcH - cropH) * 0.5f
                    srcBottom = srcTop + cropH
                    srcLeft = 0f
                    srcRight = srcW
                }
            } else {
                srcLeft = (lPct / 100f) * srcW
                srcTop = (tPct / 100f) * srcH
                srcRight = (rPct / 100f) * srcW
                srcBottom = (bPct / 100f) * srcH
            }

            val srcRect = android.graphics.Rect(
                srcLeft.roundToInt().coerceIn(0, sampledWallpaper.width - 1),
                srcTop.roundToInt().coerceIn(0, sampledWallpaper.height - 1),
                srcRight.roundToInt().coerceIn(1, sampledWallpaper.width),
                srcBottom.roundToInt().coerceIn(1, sampledWallpaper.height)
            )
            if (srcRect.width() < 4 || srcRect.height() < 4) return@withContext null

            val dstRect = android.graphics.Rect(0, 0, gridW, gridH)
            cropCanvas.drawBitmap(sampledWallpaper, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))

            val n = gridW * gridH
            val px = IntArray(n)
            cropGrid.getPixels(px, 0, gridW, 0, 0, gridW, gridH)

            // 1. Estimate upper-edge sky/background palette (global + per-column baseline to handle sky gradients)
            var bgR = 0.0
            var bgG = 0.0
            var bgB = 0.0
            var bgCount = 0
            val colR = FloatArray(gridW)
            val colG = FloatArray(gridW)
            val colB = FloatArray(gridW)
            val topBandRows = (gridH * 0.22f).roundToInt().coerceAtLeast(4)
            for (x in 0 until gridW) {
                var cr = 0.0
                var cg = 0.0
                var cb = 0.0
                for (y in 0 until topBandRows) {
                    val c = px[y * gridW + x]
                    val r = android.graphics.Color.red(c)
                    val g = android.graphics.Color.green(c)
                    val b = android.graphics.Color.blue(c)
                    cr += r; cg += g; cb += b
                    bgR += r; bgG += g; bgB += b
                    bgCount++
                }
                colR[x] = (cr / topBandRows).toFloat()
                colG[x] = (cg / topBandRows).toFloat()
                colB[x] = (cb / topBandRows).toFloat()
            }
            if (bgCount == 0) return@withContext null
            val meanR = (bgR / bgCount).toFloat()
            val meanG = (bgG / bgCount).toFloat()
            val meanB = (bgB / bgCount).toFloat()

            var varSum = 0.0
            for (y in 0 until topBandRows) {
                val rowOff = y * gridW
                for (x in 0 until gridW) {
                    val c = px[rowOff + x]
                    val dr = android.graphics.Color.red(c) - meanR
                    val dg = android.graphics.Color.green(c) - meanG
                    val db = android.graphics.Color.blue(c) - meanB
                    varSum += kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble())
                }
            }
            val bgSpread = (varSum / bgCount).toFloat().coerceIn(8f, 65f)
            // Higher sensitivity lowers the contrast threshold to include softer subject edges
            val sensFactor = (1.32f - sensitivity.coerceIn(0f, 1f) * 0.72f)
            val diffThreshold = (bgSpread * 1.90f * sensFactor).coerceIn(16f, 100f)

            // 2. Score foreground candidacy using perceptual redmean color distance + local edge energy
            val isFg = BooleanArray(n)
            var fgCount = 0
            var strongContrastSum = 0f
            for (y in 0 until gridH) {
                val yNorm = y.toFloat() / (gridH - 1).toFloat()
                if (yNorm < 0.10f) continue
                val rowThreshold = diffThreshold * if (yNorm < 0.40f) 1.22f else 0.90f
                val rowOff = y * gridW
                for (x in 0 until gridW) {
                    val c = px[rowOff + x]
                    val r = android.graphics.Color.red(c).toFloat()
                    val g = android.graphics.Color.green(c).toFloat()
                    val b = android.graphics.Color.blue(c).toFloat()

                    // Blend global top-band mean with column baseline to suppress smooth sky gradients
                    val refR = meanR * 0.65f + colR[x] * 0.35f
                    val refG = meanG * 0.65f + colG[x] * 0.35f
                    val refB = meanB * 0.65f + colB[x] * 0.35f

                    val rMean = (r + refR) * 0.5f
                    val dr = r - refR
                    val dg = g - refG
                    val db = b - refB
                    val perceptualDist = kotlin.math.sqrt(
                        ((2f + rMean / 256f) * dr * dr + 4f * dg * dg + (2f + (255f - rMean) / 256f) * db * db) / 3f
                    )

                    // Subtle local gradient boost helps crisp subject silhouettes stand out
                    val leftC = if (x > 0) px[rowOff + x - 1] else c
                    val upC = if (y > 0) px[(y - 1) * gridW + x] else c
                    val gradX = kotlin.math.abs(android.graphics.Color.red(c) - android.graphics.Color.red(leftC)) +
                        kotlin.math.abs(android.graphics.Color.green(c) - android.graphics.Color.green(leftC)) +
                        kotlin.math.abs(android.graphics.Color.blue(c) - android.graphics.Color.blue(leftC))
                    val gradY = kotlin.math.abs(android.graphics.Color.red(c) - android.graphics.Color.red(upC)) +
                        kotlin.math.abs(android.graphics.Color.green(c) - android.graphics.Color.green(upC)) +
                        kotlin.math.abs(android.graphics.Color.blue(c) - android.graphics.Color.blue(upC))
                    val edgeBoost = ((gradX + gradY) * 0.08f).coerceAtMost(14f)

                    val score = perceptualDist + edgeBoost
                    if (score >= rowThreshold) {
                        isFg[rowOff + x] = true
                        fgCount++
                        strongContrastSum += score
                    }
                }
            }

            // 3. Enforce vertical continuity (a real foreground object rests on the bottom edge of the clock)
            val connectedFg = BooleanArray(n)
            val queue = IntArray(n)
            var head = 0
            var tail = 0
            for (y in (gridH - 4).coerceAtLeast(0) until gridH) {
                val rowOff = y * gridW
                for (x in 0 until gridW) {
                    val idx = rowOff + x
                    if (isFg[idx] && !connectedFg[idx]) {
                        connectedFg[idx] = true
                        queue[tail++] = idx
                    }
                }
            }
            while (head < tail) {
                val cur = queue[head++]
                val cx = cur % gridW
                val cy = cur / gridW
                val neighbors = intArrayOf(
                    if (cx > 0) cur - 1 else -1,
                    if (cx + 1 < gridW) cur + 1 else -1,
                    if (cy > 0) cur - gridW else -1,
                    if (cy + 1 < gridH) cur + gridW else -1
                )
                for (nb in neighbors) {
                    if (nb >= 0 && isFg[nb] && !connectedFg[nb]) {
                        connectedFg[nb] = true
                        queue[tail++] = nb
                    }
                }
            }

            val connectedRatio = tail.toFloat() / n.toFloat()
            val avgContrast = if (fgCount > 0) strongContrastSum / fgCount else 0f
            val minConnected = if (permissiveForPreview) 0.015f else 0.045f
            val maxConnected = if (permissiveForPreview) 0.85f else 0.68f
            val minContrastRatio = if (permissiveForPreview) 0.85f else 1.05f
            // Guard against flat/noisy/gradient wallpapers with no clear overlapping subject
            if (connectedRatio < minConnected || connectedRatio > maxConnected || avgContrast < diffThreshold * minContrastRatio) {
                return@withContext null
            }

            // 3b. Morphological 3x3 close (dilate then erode) to fill small interior holes in subjects
            val dilated = BooleanArray(n)
            for (y in 0 until gridH) {
                for (x in 0 until gridW) {
                    var any = false
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny !in 0 until gridH) continue
                        val rowOff = ny * gridW
                        for (dx in -1..1) {
                            val nx = x + dx
                            if (nx !in 0 until gridW) continue
                            if (connectedFg[rowOff + nx]) { any = true; break }
                        }
                        if (any) break
                    }
                    dilated[y * gridW + x] = any
                }
            }
            val closedFg = BooleanArray(n)
            for (y in 0 until gridH) {
                for (x in 0 until gridW) {
                    var all = true
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny !in 0 until gridH) continue
                        val rowOff = ny * gridW
                        for (dx in -1..1) {
                            val nx = x + dx
                            if (nx !in 0 until gridW) continue
                            if (!dilated[rowOff + nx]) { all = false; break }
                        }
                        if (!all) break
                    }
                    closedFg[y * gridW + x] = all
                }
            }

            // 4. Two-pass soft 3x3 feather (approximates Gaussian) into ARGB_8888 mask bitmap
            val pass1 = FloatArray(n)
            for (y in 0 until gridH) {
                for (x in 0 until gridW) {
                    var hits = 0
                    var total = 0
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny !in 0 until gridH) continue
                        val rowOff = ny * gridW
                        for (dx in -1..1) {
                            val nx = x + dx
                            if (nx !in 0 until gridW) continue
                            total++
                            if (closedFg[rowOff + nx]) hits++
                        }
                    }
                    pass1[y * gridW + x] = hits.toFloat() / total.coerceAtLeast(1).toFloat()
                }
            }
            val outPixels = IntArray(n)
            for (y in 0 until gridH) {
                for (x in 0 until gridW) {
                    var sum = 0f
                    var total = 0
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny !in 0 until gridH) continue
                        val rowOff = ny * gridW
                        for (dx in -1..1) {
                            val nx = x + dx
                            if (nx !in 0 until gridW) continue
                            total++
                            sum += pass1[rowOff + nx]
                        }
                    }
                    val alpha = ((sum / total.coerceAtLeast(1).toFloat()) * 255f)
                        .roundToInt()
                        .coerceIn(0, 255)
                    outPixels[y * gridW + x] = if (alpha > 10) {
                        android.graphics.Color.argb(alpha, 255, 255, 255)
                    } else {
                        android.graphics.Color.TRANSPARENT
                    }
                }
            }

            val maskBitmap = Bitmap.createBitmap(gridW, gridH, Bitmap.Config.ARGB_8888)
            maskBitmap.setPixels(outPixels, 0, gridW, 0, 0, gridW, gridH)
            if (cacheKey != null) {
                if (autoClockMaskCache.size >= 8) autoClockMaskCache.clear()
                autoClockMaskCache[cacheKey] = maskBitmap
            }
            maskBitmap
        } finally {
            cropGrid.recycle()
            if (recycleSource) sampledWallpaper.recycle()
        }
    }

    private fun decodeTinyBitmapFromFile(path: String, maxSide: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun tryReadTinySystemWallpaperBitmap(context: Context, maxSide: Int): Bitmap? = runCatching {
        val wm = WallpaperManager.getInstance(context)
        val drawable = runCatching { wm.peekDrawable() }.getOrNull()
            ?: runCatching { wm.drawable }.getOrNull()
            ?: return@runCatching null
        val w = drawable.intrinsicWidth.coerceAtLeast(1)
        val h = drawable.intrinsicHeight.coerceAtLeast(1)
        val scale = minOf(1f, maxSide.toFloat() / max(w, h).toFloat())
        val outW = (w * scale).roundToInt().coerceAtLeast(1)
        val outH = (h * scale).roundToInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        bmp
    }.getOrNull()

    /**
     * Loads the full wallpaper bitmap (not cropped to the widget box) so the clock mask editor
     * can zoom and pan the entire image edge-to-edge alongside the clock widget.
     */
    fun loadFullClockEditorWallpaper(
        context: Context,
        cutoutPhotoFile: File?,
        wallpaperMode: WallpaperMode,
        customWallpaperPath: String?,
        toneOverlayArgb: Int?,
        allowSystemWallpaperFallback: Boolean = true
    ): Bitmap? {
        val base: Bitmap = when {
            cutoutPhotoFile != null -> decodeSampledBitmapFromFile(cutoutPhotoFile.absolutePath)
            !customWallpaperPath.isNullOrBlank() ->
                decodeSampledBitmapFromFile(customWallpaperPath)
            allowSystemWallpaperFallback ->
                tryReadSystemWallpaperBitmap(context)
            else -> null
        } ?: return null

        if (toneOverlayArgb == null) return base
        return runCatching {
            val tinted = base.copy(Bitmap.Config.ARGB_8888, true)
            Canvas(tinted).drawColor(toneOverlayArgb)
            if (tinted != base) base.recycle()
            tinted
        }.getOrDefault(base)
    }

    private fun tryReadSystemWallpaperBitmap(context: Context): Bitmap? = runCatching {
        val wm = WallpaperManager.getInstance(context)
        val drawable = runCatching { wm.peekDrawable() }.getOrNull()
            ?: runCatching { wm.drawable }.getOrNull()
            ?: return@runCatching null
        val w = drawable.intrinsicWidth.coerceAtLeast(1)
        val h = drawable.intrinsicHeight.coerceAtLeast(1)
        val maxDim = 2200f
        val scale = minOf(1f, maxDim / max(w, h).toFloat())
        val outW = (w * scale).roundToInt().coerceAtLeast(1)
        val outH = (h * scale).roundToInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        bmp
    }.getOrNull()

    private fun decodeSampledBitmapFromFile(path: String): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    suspend fun savePickedClockPhoto(
        context: Context,
        uri: Uri,
        isLandscapeClock: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxDim = 2560
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching null
            val outFile = clockPhotoFile(context, isLandscapeClock)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            bitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    /**
     * Copies a photo chosen via Android's zero-permission Photo Picker into app storage,
     * downscaling only if larger than 2560px to keep RAM & startup ultra-lightweight.
     */
    suspend fun savePickedWallpaper(
        context: Context,
        uri: Uri,
        isLandscape: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            val maxDim = 2560
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching null

            val outFile = customWallpaperFile(context, isLandscape = isLandscape)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            bitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    /**
     * Applies the saved photo as the device's real system wallpaper using SET_WALLPAPER permission.
     */
    suspend fun applyToSystemWallpaper(context: Context, path: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (!file.exists()) return@runCatching false
            val wm = WallpaperManager.getInstance(context)
            FileInputStream(file).use { stream ->
                wm.setStream(stream)
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Estimates perceptual luminance [0f..1f] of a saved custom wallpaper file, cached by path & timestamp.
     */
    suspend fun computeCustomWallpaperLuminance(path: String?): Float? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        val cacheKey = "${file.absolutePath}@${file.lastModified()}"
        customLuminanceCache[cacheKey]?.let { return@withContext it }

        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val minDim = minOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sample = (minDim / 32).coerceAtLeast(1)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
            try {
                val w = bmp.width
                val h = bmp.height
                val pixels = IntArray(w * h)
                bmp.getPixels(pixels, 0, w, 0, 0, w, h)
                if (pixels.isEmpty()) return@runCatching null
                var lumSum = 0.0
                for (px in pixels) {
                    lumSum += ColorUtils.calculateLuminance(px)
                }
                val avgLum = (lumSum / pixels.size).toFloat().coerceIn(0f, 1f)
                customLuminanceCache[cacheKey] = avgLum
                avgLum
            } finally {
                bmp.recycle()
            }
        }.getOrNull()
    }

    /**
     * Queries Android's WallpaperColors on API 27+ off the main thread with a short cache
     * so multiple widgets avoid repeating synchronous Binder IPC.
     */
    suspend fun getSystemWallpaperLuminance(context: Context): Float? {
        val now = System.currentTimeMillis()
        cachedSystemLuminance?.let { cached ->
            if (now - cachedSystemLuminanceAtMs < 5_000L) return cached
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                var result: Float? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    val wm = WallpaperManager.getInstance(context)
                    val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    if (colors != null) {
                        val supportsDarkText = (colors.colorHints and android.app.WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
                        result = if (supportsDarkText) {
                            0.84f
                        } else {
                            val primaryLum = ColorUtils.calculateLuminance(colors.primaryColor.toArgb()).toFloat().coerceIn(0f, 1f)
                            val secondaryLum = colors.secondaryColor?.let {
                                ColorUtils.calculateLuminance(it.toArgb()).toFloat().coerceIn(0f, 1f)
                            } ?: primaryLum
                            val combinedLum = primaryLum * 0.7f + secondaryLum * 0.3f
                            if (combinedLum >= 0.62f) 0.78f else combinedLum.coerceAtMost(0.42f)
                        }
                    }
                }
                if (result == null) {
                    val tiny = tryReadTinySystemWallpaperBitmap(context, maxSide = 48)
                    if (tiny != null) {
                        try {
                            val px = IntArray(tiny.width * tiny.height)
                            tiny.getPixels(px, 0, tiny.width, 0, 0, tiny.width, tiny.height)
                            if (px.isNotEmpty()) {
                                var lumSum = 0.0
                                for (c in px) lumSum += ColorUtils.calculateLuminance(c)
                                result = (lumSum / px.size).toFloat().coerceIn(0f, 1f)
                            }
                        } finally {
                            tiny.recycle()
                        }
                    }
                }
                if (result != null) {
                    cachedSystemLuminance = result
                    cachedSystemLuminanceAtMs = System.currentTimeMillis()
                }
                result
            }.getOrNull()
        }
    }

    /**
     * Samples a saved custom wallpaper file using a saturation-weighted hue histogram
     * to derive a natural dominant accent color ARGB, cached by path & timestamp.
     */
    suspend fun extractDominantAccentArgb(path: String?): Int? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        val cacheKey = "${file.absolutePath}@${file.lastModified()}"
        customAccentCache[cacheKey]?.let { return@withContext it }

        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sample = (maxDim / 64).coerceAtLeast(1)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
            try {
                val w = bmp.width
                val h = bmp.height
                val pixels = IntArray(w * h)
                bmp.getPixels(pixels, 0, w, 0, 0, w, h)
                if (pixels.isEmpty()) return@runCatching null

                val binCount = 36
                val binWeights = DoubleArray(binCount)
                val binSin = DoubleArray(binCount)
                val binCos = DoubleArray(binCount)
                val binSatSum = DoubleArray(binCount)
                val binValSum = DoubleArray(binCount)
                val hsv = FloatArray(3)
                var grayR = 0.0
                var grayG = 0.0
                var grayB = 0.0
                var totalWeight = 0.0

                for (px in pixels) {
                    val alpha = android.graphics.Color.alpha(px)
                    if (alpha < 180) continue
                    val r = android.graphics.Color.red(px)
                    val g = android.graphics.Color.green(px)
                    val b = android.graphics.Color.blue(px)
                    grayR += r
                    grayG += g
                    grayB += b

                    android.graphics.Color.RGBToHSV(r, g, b, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (sat < 0.14f || value < 0.15f || value > 0.96f) continue

                    // Favor clear, balanced mid-tones over dark shadows or washed-out highlights
                    val midtoneBoost = 1.0 - kotlin.math.abs(value - 0.56f).toDouble() * 1.15
                    val weight = sat.toDouble() * midtoneBoost.coerceAtLeast(0.25)
                    val bin = ((hsv[0] / 360f) * binCount).toInt().coerceIn(0, binCount - 1)
                    val rad = Math.toRadians(hsv[0].toDouble())
                    binWeights[bin] += weight
                    binSin[bin] += kotlin.math.sin(rad) * weight
                    binCos[bin] += kotlin.math.cos(rad) * weight
                    binSatSum[bin] += sat * weight
                    binValSum[bin] += value * weight
                    totalWeight += weight
                }

                val argb = if (totalWeight > 1.0) {
                    var bestBin = 0
                    var bestScore = -1.0
                    for (i in 0 until binCount) {
                        // Smooth with immediate neighbor bins so split hues win accurately
                        val prev = binWeights[(i - 1 + binCount) % binCount]
                        val next = binWeights[(i + 1) % binCount]
                        val score = binWeights[i] + (prev + next) * 0.45
                        if (score > bestScore) {
                            bestScore = score
                            bestBin = i
                        }
                    }
                    var sumW = 0.0
                    var sumSin = 0.0
                    var sumCos = 0.0
                    var sumSat = 0.0
                    var sumVal = 0.0
                    for (offset in -1..1) {
                        val idx = (bestBin + offset + binCount) % binCount
                        sumW += binWeights[idx]
                        sumSin += binSin[idx]
                        sumCos += binCos[idx]
                        sumSat += binSatSum[idx]
                        sumVal += binValSum[idx]
                    }
                    if (sumW > 0.0) {
                        var hue = Math.toDegrees(kotlin.math.atan2(sumSin, sumCos)).toFloat()
                        if (hue < 0f) hue += 360f
                        val avgSat = (sumSat / sumW).toFloat().coerceIn(0f, 1f)
                        val avgVal = (sumVal / sumW).toFloat().coerceIn(0f, 1f)
                        android.graphics.Color.HSVToColor(floatArrayOf(hue, avgSat, avgVal))
                    } else {
                        android.graphics.Color.rgb(
                            (grayR / pixels.size).roundToInt().coerceIn(0, 255),
                            (grayG / pixels.size).roundToInt().coerceIn(0, 255),
                            (grayB / pixels.size).roundToInt().coerceIn(0, 255)
                        )
                    }
                } else {
                    android.graphics.Color.rgb(
                        (grayR / pixels.size).roundToInt().coerceIn(0, 255),
                        (grayG / pixels.size).roundToInt().coerceIn(0, 255),
                        (grayB / pixels.size).roundToInt().coerceIn(0, 255)
                    )
                }

                customAccentCache[cacheKey] = argb
                argb
            } finally {
                bmp.recycle()
            }
        }.getOrNull()
    }
}
