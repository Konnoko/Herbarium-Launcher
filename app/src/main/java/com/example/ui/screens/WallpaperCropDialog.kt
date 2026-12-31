package com.example.ui.screens

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.tr
import com.example.ui.theme.SeedbedThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Interactive pan & zoom cropper for a custom wallpaper file.
 * Saves the cropped result directly to [wallpaperPath] so it works seamlessly
 * with WallpaperBackdrop, DepthClockWidget, and independent portrait/landscape layouts.
 */
@Composable
fun WallpaperCropDialog(
    wallpaperPath: String,
    isLandscapeTarget: Boolean,
    onSaved: (newVersion: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current
    var isSaving by remember { mutableStateOf(false) }

    val sourceBitmap by produceState<Bitmap?>(initialValue = null, wallpaperPath) {
        value = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(wallpaperPath) }.getOrNull()
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val targetAspect = if (isLandscapeTarget) 16f / 9f else 9f / 19.5f

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E0F11))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLandscapeTarget) {
                            tr("Encuadrar fondo horizontal", "Crop landscape wallpaper")
                        } else {
                            tr("Encuadrar fondo vertical", "Crop portrait wallpaper")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        }
                    ) {
                        Text(tr("Restablecer", "Reset"), color = Color.White.copy(alpha = 0.85f))
                    }
                }

                Text(
                    text = tr(
                        "Arrastra para mover · Pellizca para hacer zoom",
                        "Drag to pan · Pinch to zoom"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                var frameWidthPx by remember { mutableFloatStateOf(1f) }
                var frameHeightPx by remember { mutableFloatStateOf(1f) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = sourceBitmap
                    if (bmp != null) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .then(
                                    if (isLandscapeTarget) {
                                        Modifier
                                            .fillMaxWidth(0.96f)
                                            .aspectRatio(targetAspect)
                                    } else {
                                        Modifier
                                            .fillMaxHeight(0.98f)
                                            .aspectRatio(targetAspect, matchHeightConstraintsFirst = true)
                                    }
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .clipToBounds()
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                                .background(Color.Black)
                                .pointerInput(bmp) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                        val maxPanX = (size.width * (nextScale - 1f)) / 2f
                                        val maxPanY = (size.height * (nextScale - 1f)) / 2f
                                        scale = nextScale
                                        offset = Offset(
                                            x = (offset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                            y = (offset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                    }
                                }
                        ) {
                            frameWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                            frameHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = tr("Vista previa del fondo", "Wallpaper preview"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offset.x
                                        translationY = offset.y
                                    }
                            )
                        }
                    } else {
                        Text(
                            text = tr("Cargando imagen...", "Loading image..."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(18.dp)
                        )
                ) {
                    val saveCrop: (Boolean) -> Unit = { applyToSystem ->
                        val bmp = sourceBitmap
                        if (bmp != null && !isSaving) {
                            isSaving = true
                            val capturedScale = scale
                            val capturedOffset = offset
                            val capturedW = frameWidthPx
                            val capturedH = frameHeightPx
                            scope.launch {
                                val croppedBitmap = withContext(Dispatchers.IO) {
                                    saveCroppedBitmap(
                                        source = bmp,
                                        targetFile = File(wallpaperPath),
                                        frameW = capturedW,
                                        frameH = capturedH,
                                        scale = capturedScale,
                                        offset = capturedOffset,
                                        isLandscape = isLandscapeTarget
                                    )
                                }
                                if (croppedBitmap != null && applyToSystem) {
                                    val applied = withContext(Dispatchers.IO) {
                                        runCatching {
                                            WallpaperManager.getInstance(context).setBitmap(
                                                croppedBitmap,
                                                null,
                                                true,
                                                WallpaperManager.FLAG_SYSTEM
                                            )
                                            true
                                        }.getOrDefault(false)
                                    }
                                    if (applied) {
                                        Toast.makeText(
                                            context,
                                            if (java.util.Locale.getDefault().language == "es")
                                                "Fondo aplicado también al sistema"
                                            else
                                                "Wallpaper also applied to system",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                isSaving = false
                                if (croppedBitmap != null) {
                                    onSaved(System.currentTimeMillis())
                                } else {
                                    onDismiss()
                                }
                            }
                        }
                    }

                    var applyAsSystemWallpaper by remember { mutableStateOf(true) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr(
                                    "Aplicar también como fondo del sistema",
                                    "Also apply as system wallpaper"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            androidx.compose.material3.Switch(
                                checked = applyAsSystemWallpaper,
                                onCheckedChange = { applyAsSystemWallpaper = it },
                                colors = SeedbedThemeDefaults.switchColors(),
                                modifier = Modifier.testTag("crop_apply_system_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                enabled = !isSaving,
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("crop_cancel_button")
                            ) {
                                Text(tr("Cancelar", "Cancel"))
                            }
                            Button(
                                enabled = !isSaving && sourceBitmap != null,
                                onClick = { saveCrop(applyAsSystemWallpaper) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("crop_save_button")
                            ) {
                                Text(
                                    if (isSaving) tr("Guardando...", "Saving...")
                                    else if (applyAsSystemWallpaper) tr("Guardar y aplicar", "Save & apply")
                                    else tr("Guardar", "Save")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun saveCroppedBitmap(
    source: Bitmap,
    targetFile: File,
    frameW: Float,
    frameH: Float,
    scale: Float,
    offset: Offset,
    isLandscape: Boolean
): Bitmap? = runCatching {
    val outW = if (isLandscape) 1920 else 1080
    val outH = (outW * (frameH / frameW)).roundToInt().coerceIn(480, 2400)
    val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val srcW = source.width.toFloat()
    val srcH = source.height.toFloat()
    val baseScale = max(frameW / srcW, frameH / srcH)
    val totalScale = baseScale * scale * (outW / frameW)

    val matrix = Matrix().apply {
        postTranslate(-srcW / 2f, -srcH / 2f)
        postScale(totalScale, totalScale)
        postTranslate(
            outW / 2f + offset.x * (outW / frameW),
            outH / 2f + offset.y * (outH / frameH)
        )
    }
    canvas.drawBitmap(source, matrix, paint)

    FileOutputStream(targetFile).use { out ->
        output.compress(Bitmap.CompressFormat.JPEG, 92, out)
    }
    output
}.getOrNull()
