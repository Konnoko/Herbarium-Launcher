package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.db.ItemType
import com.example.data.preferences.DockStylePreset
import com.example.data.preferences.SeedbedSettings
import com.example.service.MediaPlaybackState
import com.example.service.MediaSessionHub
import com.example.ui.i18n.tr
import com.example.ui.theme.SeedbedThemeDefaults
import kotlinx.coroutines.delay

@Composable
fun MusicWidgetCard(
    mediaState: MediaPlaybackState,
    widgetType: String = ItemType.WIDGET_MUSIC_WIDE,
    settings: SeedbedSettings = SeedbedSettings(),
    modifier: Modifier = Modifier,
    isLandscape: Boolean = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE,
    widgetItemId: Long? = null
) {
    val context = LocalContext.current
    val ext = SeedbedThemeDefaults.colors

    var livePosMs by remember(mediaState) { mutableLongStateOf(mediaState.currentProgressMs()) }

    LaunchedEffect(
        mediaState.isPlaying,
        mediaState.positionMs,
        mediaState.lastPositionUpdateElapsed,
        mediaState.durationMs
    ) {
        livePosMs = mediaState.currentProgressMs()
        while (mediaState.isPlaying && mediaState.durationMs > 0L) {
            delay(500L)
            livePosMs = mediaState.currentProgressMs()
        }
    }

    val progressFraction = if (mediaState.durationMs > 0L) {
        (livePosMs.toFloat() / mediaState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val openApp = { MediaSessionHub.openSourceApp(context) }
    val grantAccess = { MediaSessionHub.openNotificationAccessSettings(context) }
    val seekToFraction: (Float) -> Unit = { frac ->
        if (mediaState.durationMs > 0L) {
            val target = (frac.coerceIn(0f, 1f) * mediaState.durationMs).toLong()
            livePosMs = target
            MediaSessionHub.seekTo(target)
        }
    }

    val tag = when (widgetType) {
        ItemType.WIDGET_MUSIC_COVER -> "music_widget_cover"
        ItemType.WIDGET_MUSIC_SLIM -> "music_widget_slim"
        ItemType.WIDGET_MUSIC_SQUARE -> "music_widget_square"
        ItemType.WIDGET_MUSIC_SHELF -> "music_widget_shelf"
        ItemType.WIDGET_MUSIC_CONTROLS -> "music_widget_controls"
        ItemType.WIDGET_MUSIC_INFO -> "music_widget_info"
        ItemType.WIDGET_MUSIC_TRANSPARENT -> "music_widget_transparent"
        else -> "music_widget_wide"
    }

    val isCompletelyIdle = mediaState.hasPermission && !mediaState.hasActiveSession && mediaState.albumArt == null

    if (widgetType == ItemType.WIDGET_MUSIC_TRANSPARENT) {
        val transparentInk = rememberSurfaceInkPalette(
            settings = settings,
            surfaceColor = Color.Transparent,
            hasFrost = false,
            isLandscape = isLandscape
        )
        if (isCompletelyIdle) {
            IdleMusicNoteWidget(
                ink = transparentInk,
                onOpenApp = openApp,
                modifier = modifier.testTag(tag)
            )
        } else {
            val transparentCfg = settings.transparentMusicConfigFor(widgetItemId)
            TransparentMinimalMusicWidget(
                mediaState = mediaState,
                ink = transparentInk,
                textAlignMode = transparentCfg.align,
                showNowPlaying = transparentCfg.showNowPlaying,
                onTap = {
                    if (!mediaState.hasPermission) grantAccess() else openApp()
                },
                modifier = modifier.testTag(tag)
            )
        }
        return
    }

    val hasArt = mediaState.albumArt != null
    val isFullBleedArt = (widgetType == ItemType.WIDGET_MUSIC_COVER ||
        widgetType == ItemType.WIDGET_MUSIC_SQUARE ||
        widgetType == ItemType.WIDGET_MUSIC_INFO) && hasArt

    val syncWithDock = settings.applyDockStyleToWidgets
    val cornerRadius = if (syncWithDock) settings.dockCornerRadius.dp else 22.dp
    val shape = RoundedCornerShape(cornerRadius)
    val baseOpacity = settings.dockOpacity.coerceIn(0f, 1f)
    val (dockBgColor, dockBorderColor) = rememberDockVisualColors(settings)
    val frostBrush = if (syncWithDock && !isFullBleedArt) dockFrostBrush(settings) else null

    val containerColor = when {
        isFullBleedArt && syncWithDock -> Color.Black.copy(alpha = baseOpacity.coerceIn(0.25f, 1f))
        isFullBleedArt -> Color.Black
        syncWithDock -> dockBgColor
        else -> ext.elevatedSurface.copy(alpha = 0.88f)
    }

    val borderWidth = if (syncWithDock) settings.dockBorderWidth.dp else 0.75.dp
    val borderColor = when {
        isFullBleedArt && syncWithDock -> Color.White.copy(alpha = 0.20f * baseOpacity)
        isFullBleedArt -> Color.White.copy(alpha = 0.14f)
        syncWithDock -> dockBorderColor
        else -> ext.border.copy(alpha = 0.75f)
    }

    val shadowColor = if (ext.isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF1F1E1A).copy(alpha = 0.28f)
    val effectiveShadowElevation = when {
        !syncWithDock -> 0.dp
        settings.dockStyle == DockStylePreset.MINIMAL_OUTLINE -> 0.dp
        baseOpacity <= 0.02f -> 0.dp
        else -> settings.dockElevation.dp
    }

    val bgModifier = if (frostBrush != null) {
        Modifier.background(containerColor).background(frostBrush)
    } else {
        Modifier.background(containerColor)
    }
    val borderModifier = if (borderWidth > 0.dp && borderColor.alpha > 0.005f) {
        Modifier.border(width = borderWidth, color = borderColor, shape = shape)
    } else {
        Modifier
    }

    val ink = rememberSurfaceInkPalette(
        settings = settings,
        surfaceColor = containerColor,
        hasFrost = frostBrush != null,
        isLandscape = isLandscape
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .outerDockShadow(
                elevation = effectiveShadowElevation,
                cornerRadius = cornerRadius,
                opacity = baseOpacity,
                color = shadowColor
            )
            .clip(shape)
            .then(bgModifier)
            .then(borderModifier)
            .testTag(tag)
    ) {
        if (!mediaState.hasPermission && widgetType != ItemType.WIDGET_MUSIC_COVER) {
            MinimalPermissionPrompt(ink = ink, onGrantClick = grantAccess)
        } else if (isCompletelyIdle) {
            IdleMusicNoteWidget(ink = ink, onOpenApp = openApp)
        } else {
            when (widgetType) {
                ItemType.WIDGET_MUSIC_COVER -> CoverOnlyMusicWidget(
                    mediaState = mediaState,
                    ink = ink,
                    onTap = {
                        when {
                            !mediaState.hasPermission -> grantAccess()
                            mediaState.hasActiveSession -> MediaSessionHub.togglePlayPause()
                            else -> openApp()
                        }
                    },
                    onOpenApp = openApp
                )

                ItemType.WIDGET_MUSIC_SLIM -> SlimMusicWidgetContent(
                    mediaState = mediaState,
                    progressFraction = progressFraction,
                    ink = ink,
                    onOpenApp = openApp
                )

                ItemType.WIDGET_MUSIC_SQUARE -> SquareMinimalMusicWidget(
                    mediaState = mediaState,
                    progressFraction = progressFraction,
                    ink = ink,
                    onOpenApp = openApp
                )

                ItemType.WIDGET_MUSIC_SHELF -> ShelfMusicWidgetContent(
                    mediaState = mediaState,
                    progressFraction = progressFraction,
                    ink = ink,
                    onSeekToFraction = seekToFraction,
                    onOpenApp = openApp,
                    onOpenPackage = { pkg -> MediaSessionHub.openPackage(context, pkg) }
                )

                ItemType.WIDGET_MUSIC_CONTROLS -> ControlsOnlyMusicWidget(
                    mediaState = mediaState,
                    progressFraction = progressFraction,
                    ink = ink,
                    onOpenApp = openApp
                )

                ItemType.WIDGET_MUSIC_INFO -> CoverInfoMusicWidget(
                    mediaState = mediaState,
                    ink = ink,
                    onOpenApp = openApp
                )

                else -> WideMinimalMusicWidget(
                    mediaState = mediaState,
                    progressFraction = progressFraction,
                    livePosMs = livePosMs,
                    ink = ink,
                    onSeekToFraction = seekToFraction,
                    onOpenApp = openApp
                )
            }
        }
    }
}

@Composable
private fun IdleMusicNoteWidget(
    ink: SurfaceInkPalette,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onOpenApp),
        contentAlignment = Alignment.Center
    ) {
        val iconSize = (minOf(maxWidth, maxHeight) * 0.42f).coerceIn(20.dp, 48.dp)
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = tr("Abrir reproductor", "Open player"),
            tint = ink.secondary,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun CoverArtworkImage(
    mediaState: MediaPlaybackState,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.White.copy(alpha = 0.54f),
    placeholderColor: Color? = null
) {
    val art = mediaState.albumArt
    if (art != null) {
        Image(
            bitmap = art.asImageBitmap(),
            contentDescription = mediaState.album.ifBlank { tr("Carátula", "Album art") },
            modifier = modifier,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High
        )
    } else {
        BoxWithConstraints(
            modifier = modifier.then(
                if (placeholderColor != null) {
                    Modifier.background(placeholderColor)
                } else {
                    Modifier
                }
            ),
            contentAlignment = Alignment.Center
        ) {
            val iconSize = (minOf(maxWidth, maxHeight) * 0.38f).coerceIn(16.dp, 54.dp)
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = tr("Sin carátula", "No artwork"),
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun AdaptiveTransportButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    buttonSize: Dp,
    iconSize: Dp,
    enabled: Boolean = true,
    backgroundColor: Color = Color.Transparent,
    borderColor: Color = Color.Transparent,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(backgroundColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, CircleShape)
                } else Modifier
            )
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Pure gallery-style album cover widget (adapts cleanly from 1×1 to 4×4+).
 */
@Composable
private fun CoverOnlyMusicWidget(
    mediaState: MediaPlaybackState,
    ink: SurfaceInkPalette,
    onTap: () -> Unit,
    onOpenApp: () -> Unit
) {
    val hasArt = mediaState.albumArt != null
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTap)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val badgeSize = (minDim * 0.24f).coerceIn(22.dp, 38.dp)
        val badgePadding = (minDim * 0.08f).coerceIn(6.dp, 12.dp)

        CoverArtworkImage(
            mediaState = mediaState,
            iconTint = if (hasArt) Color.White.copy(alpha = 0.54f) else ink.secondary,
            placeholderColor = Color.Transparent,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(badgePadding)
                .size(badgeSize)
                .clip(CircleShape)
                .background(if (hasArt) Color.Black.copy(alpha = 0.44f) else ink.slotBg)
                .then(
                    if (!hasArt) Modifier.border(0.75.dp, ink.slotBorder, CircleShape) else Modifier
                )
                .clickable(onClick = if (mediaState.hasActiveSession) onTap else onOpenApp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    !mediaState.hasPermission -> Icons.Rounded.GraphicEq
                    mediaState.isPlaying -> Icons.Rounded.Pause
                    else -> Icons.Rounded.PlayArrow
                },
                contentDescription = if (mediaState.isPlaying) tr("Pausar", "Pause") else tr("Reproducir", "Play"),
                tint = if (hasArt) Color.White.copy(alpha = 0.94f) else ink.primary,
                modifier = Modifier.size((badgeSize * 0.56f).coerceIn(13.dp, 22.dp))
            )
        }
    }
}

/**
 * Ultra-minimal square player: full-bleed cover art when available, or launcher-themed card when idle.
 */
@Composable
private fun SquareMinimalMusicWidget(
    mediaState: MediaPlaybackState,
    progressFraction: Float,
    ink: SurfaceInkPalette,
    onOpenApp: () -> Unit
) {
    val hasArt = mediaState.albumArt != null
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        if (minDim < 88.dp) {
            CoverOnlyMusicWidget(
                mediaState = mediaState,
                ink = ink,
                onTap = {
                    if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                },
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }

        val compact = maxHeight < 132.dp || maxWidth < 136.dp
        val showArtist = maxHeight >= 118.dp
        val showProgress = maxHeight >= 102.dp
        val showSideControls = maxWidth >= 118.dp
        val padH = if (compact) 8.dp else 12.dp
        val padV = if (compact) 8.dp else 10.dp
        val sideBtnSize = if (compact) 28.dp else 36.dp
        val playBtnSize = if (compact) 32.dp else 40.dp
        val primaryColor = if (hasArt) Color.White else ink.primary
        val secondaryColor = if (hasArt) Color.White.copy(alpha = 0.72f) else ink.secondary
        val trackBg = if (hasArt) Color.White.copy(alpha = 0.24f) else ink.trackBg
        val trackFill = if (hasArt) Color.White.copy(alpha = 0.92f) else ink.trackFill
        val txtShadow = if (hasArt) null else ink.textShadow

        CoverArtworkImage(
            mediaState = mediaState,
            iconTint = if (hasArt) Color.White.copy(alpha = 0.54f) else ink.secondary.copy(alpha = 0.65f),
            placeholderColor = Color.Transparent,
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onOpenApp)
        )
        if (hasArt) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.38f to Color.Black.copy(alpha = 0.28f),
                            1.0f to Color.Black.copy(alpha = 0.80f)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                text = mediaState.title.ifBlank { tr("Sin título", "Untitled") },
                style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall)
                    .copy(fontWeight = FontWeight.SemiBold, shadow = txtShadow),
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenApp)
            )
            if (showArtist) {
                Text(
                    text = if (mediaState.hasActiveSession) {
                        mediaState.artist.ifBlank { mediaState.sourceAppLabel }
                    } else tr("Toca para abrir", "Tap to open"),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = txtShadow),
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenApp)
                )
            }
            if (showProgress) {
                Spacer(modifier = Modifier.height(if (compact) 5.dp else 7.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(trackBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(trackFill)
                    )
                }
            }
            Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (showSideControls) Arrangement.SpaceBetween else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSideControls) {
                    AdaptiveTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = tr("Anterior", "Previous"),
                        tint = if (mediaState.hasActiveSession) primaryColor.copy(alpha = 0.9f) else primaryColor.copy(alpha = 0.4f),
                        buttonSize = sideBtnSize,
                        iconSize = if (compact) 17.dp else 20.dp,
                        enabled = mediaState.hasActiveSession,
                        onClick = { MediaSessionHub.skipPrevious() }
                    )
                }
                AdaptiveTransportButton(
                    icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (mediaState.isPlaying) tr("Pausar", "Pause") else tr("Reproducir", "Play"),
                    tint = primaryColor,
                    buttonSize = playBtnSize,
                    iconSize = if (compact) 21.dp else 25.dp,
                    onClick = {
                        if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                    }
                )
                if (showSideControls) {
                    AdaptiveTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = tr("Siguiente", "Next"),
                        tint = if (mediaState.hasActiveSession) primaryColor.copy(alpha = 0.9f) else primaryColor.copy(alpha = 0.4f),
                        buttonSize = sideBtnSize,
                        iconSize = if (compact) 17.dp else 20.dp,
                        enabled = mediaState.hasActiveSession,
                        onClick = { MediaSessionHub.skipNext() }
                    )
                }
            }
        }
    }
}

/**
 * Sleek horizontal slim bar that gracefully adapts to any width or height.
 */
@Composable
private fun SlimMusicWidgetContent(
    mediaState: MediaPlaybackState,
    progressFraction: Float,
    ink: SurfaceInkPalette,
    onOpenApp: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxHeight >= 132.dp && maxWidth < 210.dp) {
            SquareMinimalMusicWidget(
                mediaState = mediaState,
                progressFraction = progressFraction,
                ink = ink,
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }
        if (maxWidth < 96.dp) {
            CoverOnlyMusicWidget(
                mediaState = mediaState,
                ink = ink,
                onTap = {
                    if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                },
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }

        val showArt = maxWidth >= 145.dp && maxHeight >= 42.dp
        val showArtist = maxHeight >= 54.dp && maxWidth >= 135.dp
        val showPrev = maxWidth >= 260.dp
        val showNext = maxWidth >= 180.dp
        val artSize = (maxHeight - 18.dp).coerceIn(28.dp, 58.dp)
        val btnSize = (maxHeight - 20.dp).coerceIn(28.dp, 38.dp)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showArt) {
                CoverArtworkImage(
                    mediaState = mediaState,
                    iconTint = ink.secondary,
                    placeholderColor = ink.slotBg,
                    modifier = Modifier
                        .size(artSize)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .border(0.5.dp, ink.artBorder, RoundedCornerShape(11.dp))
                        .clickable(onClick = onOpenApp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenApp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (mediaState.hasActiveSession) {
                        mediaState.title.ifBlank { tr("Sin título", "Untitled") }
                    } else tr("Sin reproducción", "Nothing playing"),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Medium,
                        shadow = ink.textShadow
                    ),
                    color = ink.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showArtist) {
                    Text(
                        text = if (mediaState.hasActiveSession) {
                            mediaState.artist.ifBlank { mediaState.sourceAppLabel }
                        } else tr("Toca para abrir", "Tap to open"),
                        style = MaterialTheme.typography.bodySmall.copy(shadow = ink.textShadow),
                        color = ink.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (showPrev) {
                    AdaptiveTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = tr("Anterior", "Previous"),
                        tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.90f) else ink.disabled,
                        buttonSize = btnSize,
                        iconSize = (btnSize * 0.54f).coerceIn(16.dp, 20.dp),
                        enabled = mediaState.hasActiveSession,
                        onClick = { MediaSessionHub.skipPrevious() }
                    )
                }
                AdaptiveTransportButton(
                    icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (mediaState.isPlaying) tr("Pausar", "Pause") else tr("Reproducir", "Play"),
                    tint = ink.primary,
                    buttonSize = btnSize,
                    iconSize = (btnSize * 0.6f).coerceIn(18.dp, 23.dp),
                    testTag = "music_slim_play_pause",
                    onClick = {
                        if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                    }
                )
                if (showNext) {
                    AdaptiveTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = tr("Siguiente", "Next"),
                        tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.90f) else ink.disabled,
                        buttonSize = btnSize,
                        iconSize = (btnSize * 0.54f).coerceIn(16.dp, 20.dp),
                        enabled = mediaState.hasActiveSession,
                        testTag = "music_slim_next",
                        onClick = { MediaSessionHub.skipNext() }
                    )
                }
            }
        }
        if (mediaState.hasActiveSession && mediaState.durationMs > 0L) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ink.trackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .background(ink.trackFill)
                )
            }
        }
    }
}

/**
 * Airy, Notion-minimalist horizontal editorial player that adapts smoothly to any grid span.
 */
@Composable
private fun WideMinimalMusicWidget(
    mediaState: MediaPlaybackState,
    progressFraction: Float,
    livePosMs: Long,
    ink: SurfaceInkPalette,
    onSeekToFraction: (Float) -> Unit,
    onOpenApp: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxHeight < 96.dp) {
            SlimMusicWidgetContent(
                mediaState = mediaState,
                progressFraction = progressFraction,
                ink = ink,
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }
        if (maxWidth < 185.dp) {
            SquareMinimalMusicWidget(
                mediaState = mediaState,
                progressFraction = progressFraction,
                ink = ink,
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }

        val widgetWidth = maxWidth
        val pad = if (maxHeight < 120.dp || widgetWidth < 230.dp) 10.dp else 14.dp
        val innerH = (maxHeight - pad * 2).coerceAtLeast(56.dp)
        val showArt = widgetWidth >= 210.dp
        val artSize = minOf(innerH, widgetWidth * 0.36f).coerceIn(52.dp, 124.dp)
        val showTimestamps = maxHeight >= 128.dp && mediaState.hasActiveSession && mediaState.durationMs > 0L
        val showProgress = mediaState.hasActiveSession && mediaState.durationMs > 0L
        val ctrlSize = if (maxHeight < 120.dp) 30.dp else 36.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showArt) {
                CoverArtworkImage(
                    mediaState = mediaState,
                    iconTint = ink.secondary,
                    placeholderColor = ink.slotBg,
                    modifier = Modifier
                        .size(artSize)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(0.5.dp, ink.artBorder, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenApp)
                )
                Spacer(modifier = Modifier.width(if (widgetWidth < 250.dp) 10.dp else 14.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenApp)
                    ) {
                        Text(
                            text = mediaState.title.ifBlank { tr("Sin título", "Untitled") },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                shadow = ink.textShadow
                            ),
                            color = ink.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (mediaState.hasActiveSession) {
                                mediaState.artist.ifBlank { mediaState.album.ifBlank { mediaState.sourceAppLabel } }
                            } else tr("Abre tu reproductor", "Open your player"),
                            style = MaterialTheme.typography.bodySmall.copy(shadow = ink.textShadow),
                            color = ink.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (mediaState.sessionCount > 1 && widgetWidth >= 250.dp) {
                        AdaptiveTransportButton(
                            icon = Icons.Rounded.SwapHoriz,
                            contentDescription = tr("Cambiar reproductor", "Switch player"),
                            tint = ink.secondary,
                            buttonSize = 30.dp,
                            iconSize = 18.dp,
                            testTag = "music_switch_session_button",
                            onClick = { MediaSessionHub.cycleSession() }
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (showProgress) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .pointerInput(mediaState.durationMs) {
                                    detectTapGestures { offset ->
                                        if (size.width > 0) {
                                            onSeekToFraction(offset.x / size.width.toFloat())
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(ink.trackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFraction)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(ink.trackFill)
                                )
                            }
                        }
                        if (showTimestamps) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatMs(livePosMs),
                                    style = MaterialTheme.typography.labelSmall.copy(shadow = ink.textShadow),
                                    color = ink.tertiary
                                )
                                Text(
                                    text = formatMs(mediaState.durationMs),
                                    style = MaterialTheme.typography.labelSmall.copy(shadow = ink.textShadow),
                                    color = ink.tertiary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AdaptiveTransportButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = tr("Pista anterior", "Previous track"),
                            tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.90f) else ink.disabled,
                            buttonSize = ctrlSize,
                            iconSize = 20.dp,
                            enabled = mediaState.hasActiveSession,
                            testTag = "music_prev_button",
                            onClick = { MediaSessionHub.skipPrevious() }
                        )
                        AdaptiveTransportButton(
                            icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (mediaState.isPlaying) tr("Pausar", "Pause") else tr("Reproducir", "Play"),
                            tint = ink.primary,
                            buttonSize = ctrlSize,
                            iconSize = 20.dp,
                            backgroundColor = ink.sideBg,
                            borderColor = ink.sideBorder,
                            testTag = "music_play_pause_button",
                            onClick = {
                                if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                            }
                        )
                        AdaptiveTransportButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = tr("Pista siguiente", "Next track"),
                            tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.90f) else ink.disabled,
                            buttonSize = ctrlSize,
                            iconSize = 20.dp,
                            enabled = mediaState.hasActiveSession,
                            testTag = "music_next_button",
                            onClick = { MediaSessionHub.skipNext() }
                        )
                    }
                }
            }
        }
    }
}

private data class ShelfSlotData(
    val title: String,
    val art: android.graphics.Bitmap?,
    val iconUri: String? = null,
    val queueId: Long?,
    val fallbackPackage: String?
)

/**
 * Now-playing header (with prev / play-pause / next, NO app icon)
 * + hairline progress divider
 * + adaptive upcoming-queue shelf in Seedbed's flat matte Notion style.
 */
@Composable
private fun ShelfMusicWidgetContent(
    mediaState: MediaPlaybackState,
    progressFraction: Float,
    ink: SurfaceInkPalette,
    onSeekToFraction: (Float) -> Unit,
    onOpenApp: () -> Unit,
    onOpenPackage: (String) -> Unit
) {
    val context = LocalContext.current

    // Build upcoming queue slots; if the player exposes no queue, fall back gracefully to recent non-current tracks
    val shelfItems = remember(
        mediaState.upcomingQueue,
        mediaState.recentTracks,
        mediaState.title,
        mediaState.sourcePackage
    ) {
        if (mediaState.upcomingQueue.isNotEmpty()) {
            mediaState.upcomingQueue.map { q ->
                ShelfSlotData(
                    title = q.title,
                    art = q.albumArt,
                    iconUri = q.iconUri,
                    queueId = q.queueId,
                    fallbackPackage = null
                )
            }
        } else {
            mediaState.recentTracks
                .filterNot { it.title == mediaState.title && it.sourcePackage == mediaState.sourcePackage }
                .take(4)
                .map { r ->
                    ShelfSlotData(
                        title = r.title,
                        art = r.albumArt,
                        queueId = null,
                        fallbackPackage = r.sourcePackage
                    )
                }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth < 130.dp && maxHeight < 110.dp) {
            CoverOnlyMusicWidget(
                mediaState = mediaState,
                ink = ink,
                onTap = {
                    if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                },
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }
        if (maxHeight < 108.dp) {
            SlimMusicWidgetContent(
                mediaState = mediaState,
                progressFraction = progressFraction,
                ink = ink,
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }
        if (maxWidth < 175.dp) {
            SquareMinimalMusicWidget(
                mediaState = mediaState,
                progressFraction = progressFraction,
                ink = ink,
                onOpenApp = onOpenApp
            )
            return@BoxWithConstraints
        }

        val padH = if (maxWidth < 250.dp) 10.dp else 14.dp
        val padV = if (maxHeight < 140.dp) 9.dp else 12.dp
        val showArt = maxWidth >= 220.dp
        val artSize = if (maxHeight < 140.dp) 34.dp else 42.dp
        val showArtist = maxHeight >= 132.dp
        val isCompactWidth = maxWidth < 260.dp
        val skipBtnSize = if (isCompactWidth) 26.dp else 30.dp
        val playBtnSize = if (isCompactWidth) 32.dp else 36.dp
        val progressRowH = 12.dp
        val gapH = if (maxHeight < 140.dp) 4.dp else 7.dp

        val innerW = (maxWidth - padH * 2).coerceAtLeast(80.dp)
        val innerH = (maxHeight - padV * 2).coerceAtLeast(60.dp)
        val headerH = maxOf(artSize, playBtnSize)
        val remainingShelfH = (innerH - headerH - progressRowH - gapH * 2).coerceAtLeast(0.dp)
        val showShelf = remainingShelfH >= 28.dp

        // Always fill the entire row width cleanly with zero dead gaps!
        val tileGap = if (innerW >= 210.dp) 8.dp else 6.dp
        val idealTileW = 48.dp
        val maxFitCount = ((innerW + tileGap) / (idealTileW + tileGap)).toInt().coerceIn(2, 4)
        val tileCount = if (innerW >= 150.dp) maxFitCount.coerceAtLeast(3) else 2
        val captionReserved = if (remainingShelfH >= 74.dp && mediaState.upcomingQueue.isNotEmpty()) 16.dp else 0.dp
        val cellW = ((innerW - tileGap * (tileCount - 1)) / tileCount).coerceAtLeast(24.dp)
        val maxShelfRowH = (remainingShelfH - captionReserved).coerceAtLeast(28.dp)
        val tileH = minOf(maxShelfRowH, cellW * 1.18f).coerceAtLeast(28.dp)
        val tileSize = minOf(cellW, tileH)
        val showQueueCaption = captionReserved > 0.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top header: small cover, title + artist, prev / play-pause / next (NO app icon!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerH),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showArt) {
                    CoverArtworkImage(
                        mediaState = mediaState,
                        iconTint = ink.secondary,
                        placeholderColor = ink.slotBg,
                        modifier = Modifier
                            .size(artSize)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.5.dp, ink.artBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenApp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenApp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (mediaState.hasActiveSession) {
                            mediaState.title.ifBlank { tr("Sin título", "Untitled") }
                        } else tr("Sin reproducción", "Nothing playing"),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            shadow = ink.textShadow
                        ),
                        color = ink.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showArtist) {
                        Text(
                            text = if (mediaState.hasActiveSession) {
                                mediaState.artist.ifBlank { mediaState.sourceAppLabel }
                            } else tr("Abre tu reproductor", "Open your player"),
                            style = MaterialTheme.typography.bodySmall.copy(shadow = ink.textShadow),
                            color = ink.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 2.dp else 4.dp)
                ) {
                    AdaptiveTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = tr("Pista anterior", "Previous track"),
                        tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.90f) else ink.disabled,
                        buttonSize = skipBtnSize,
                        iconSize = if (isCompactWidth) 17.dp else 19.dp,
                        enabled = mediaState.hasActiveSession,
                        testTag = "music_shelf_prev",
                        onClick = { MediaSessionHub.skipPrevious() }
                    )
                    AdaptiveTransportButton(
                        icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (mediaState.isPlaying) tr("Pausar", "Pause") else tr("Reproducir", "Play"),
                        tint = ink.playIcon,
                        buttonSize = playBtnSize,
                        iconSize = if (isCompactWidth) 18.dp else 21.dp,
                        backgroundColor = ink.playBg,
                        borderColor = ink.playBorder,
                        testTag = "music_shelf_play_pause",
                        onClick = {
                            if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                        }
                    )
                    AdaptiveTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = tr("Pista siguiente", "Next track"),
                        tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.90f) else ink.disabled,
                        buttonSize = skipBtnSize,
                        iconSize = if (isCompactWidth) 17.dp else 19.dp,
                        enabled = mediaState.hasActiveSession,
                        testTag = "music_shelf_next",
                        onClick = { MediaSessionHub.skipNext() }
                    )
                }
            }

            // Full-width hairline progress divider (tappable to seek)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(progressRowH)
                    .pointerInput(mediaState.durationMs) {
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                onSeekToFraction(offset.x / size.width.toFloat())
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(ink.trackBg)
                ) {
                    if (progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(ink.trackFill)
                        )
                    }
                }
            }

            // Bottom shelf: upcoming queue songs (square tiles sized to fit cleanly without clipping)
            if (showShelf) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (showQueueCaption) {
                        Text(
                            text = tr("A continuación en cola", "Up next"),
                            style = MaterialTheme.typography.labelSmall.copy(shadow = ink.textShadow),
                            color = ink.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(tileGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(tileCount) { index ->
                            val slot = shelfItems.getOrNull(index)
                            val tileShape = RoundedCornerShape(12.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(tileH)
                                    .clip(tileShape)
                                    .background(ink.slotBg)
                                    .border(
                                        width = 0.5.dp,
                                        color = ink.slotBorder,
                                        shape = tileShape
                                    )
                                    .clickable {
                                        when {
                                            slot?.queueId != null -> MediaSessionHub.skipToQueueItem(slot.queueId)
                                            slot?.fallbackPackage != null -> onOpenPackage(slot.fallbackPackage)
                                            else -> onOpenApp()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (slot?.art != null) {
                                    Image(
                                        bitmap = slot.art.asImageBitmap(),
                                        contentDescription = slot.title.ifBlank { tr("Siguiente en cola", "Up next") },
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        filterQuality = FilterQuality.High
                                    )
                                } else if (!slot?.iconUri.isNullOrBlank()) {
                                    val req = remember(slot.iconUri) {
                                        ImageRequest.Builder(context)
                                            .data(slot.iconUri)
                                            .size(384)
                                            .crossfade(true)
                                            .build()
                                    }
                                    SubcomposeAsyncImage(
                                        model = req,
                                        contentDescription = slot.title.ifBlank { tr("Siguiente en cola", "Up next") },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        loading = {
                                            ShelfSlotTitleFallback(slot.title, tileSize, ink)
                                        },
                                        error = {
                                            ShelfSlotTitleFallback(slot.title, tileSize, ink)
                                        }
                                    )
                                } else if (slot != null && slot.title.isNotBlank()) {
                                    ShelfSlotTitleFallback(slot.title, tileSize, ink)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = tr("Espacio en cola", "Queue slot"),
                                        tint = ink.disabled,
                                        modifier = Modifier.size((tileSize * 0.32f).coerceIn(14.dp, 20.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlsOnlyMusicWidget(
    mediaState: MediaPlaybackState,
    progressFraction: Float,
    ink: SurfaceInkPalette,
    onOpenApp: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onOpenApp)
    ) {
        val widgetW = maxWidth
        val widgetH = maxHeight
        val padH = if (widgetW < 150.dp) 6.dp else 12.dp
        val availW = (widgetW - padH * 2).coerceAtLeast(36.dp)
        val availH = (widgetH - 12.dp).coerceAtLeast(24.dp)

        // Always keep all 3 buttons (Prev, Play/Pause, Next) in ONE horizontal row
        // Budget: sideBtn + gap + playBtn + gap + sideBtn <= availW, with sideBtn = 0.78 * playBtn
        val maxPlayByW = availW / 2.95f
        val maxPlayByH = availH * 0.78f
        val playBtnSize = minOf(maxPlayByW, maxPlayByH).coerceIn(24.dp, 54.dp)
        val sideBtnSize = (playBtnSize * 0.78f).coerceIn(20.dp, 44.dp)
        val remainingGap = (availW - playBtnSize - sideBtnSize * 2).coerceAtLeast(4.dp)
        val horizontalGap = (remainingGap / 4f).coerceIn(2.dp, 22.dp)
        val playIconSize = (playBtnSize * 0.54f).coerceIn(14.dp, 28.dp)
        val sideIconSize = (sideBtnSize * 0.56f).coerceIn(12.dp, 24.dp)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH),
            horizontalArrangement = Arrangement.spacedBy(horizontalGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdaptiveTransportButton(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = tr("Pista anterior", "Previous track"),
                tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.92f) else ink.disabled,
                buttonSize = sideBtnSize,
                iconSize = sideIconSize,
                enabled = mediaState.hasActiveSession,
                backgroundColor = ink.sideBg,
                borderColor = ink.sideBorder,
                testTag = "music_controls_prev",
                onClick = { MediaSessionHub.skipPrevious() }
            )
            AdaptiveTransportButton(
                icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (mediaState.isPlaying) tr("Pausar", "Pause") else tr("Reproducir", "Play"),
                tint = ink.playIcon,
                buttonSize = playBtnSize,
                iconSize = playIconSize,
                backgroundColor = ink.playBg,
                borderColor = ink.playBorder,
                testTag = "music_controls_play_pause",
                onClick = {
                    if (mediaState.hasActiveSession) MediaSessionHub.togglePlayPause() else onOpenApp()
                }
            )
            AdaptiveTransportButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = tr("Pista siguiente", "Next track"),
                tint = if (mediaState.hasActiveSession) ink.primary.copy(alpha = 0.92f) else ink.disabled,
                buttonSize = sideBtnSize,
                iconSize = sideIconSize,
                enabled = mediaState.hasActiveSession,
                backgroundColor = ink.sideBg,
                borderColor = ink.sideBorder,
                testTag = "music_controls_next",
                onClick = { MediaSessionHub.skipNext() }
            )
        }

        if (mediaState.hasActiveSession && mediaState.durationMs > 0L) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ink.trackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .background(ink.trackFill)
                )
            }
        }
    }
}

@Composable
private fun CoverInfoMusicWidget(
    mediaState: MediaPlaybackState,
    ink: SurfaceInkPalette,
    onOpenApp: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onOpenApp)
    ) {
        val widgetW = maxWidth
        val widgetH = maxHeight
        val songTitle = if (mediaState.hasActiveSession) {
            mediaState.title.ifBlank { tr("Sin título", "Untitled") }
        } else {
            tr("Sin reproducción", "Nothing playing")
        }
        val artistText = if (mediaState.hasActiveSession) {
            mediaState.artist.ifBlank { mediaState.album.ifBlank { mediaState.sourceAppLabel } }
        } else {
            tr("Abre tu reproductor", "Open your player")
        }

        val hasArt = mediaState.albumArt != null
        val isSlimBar = widgetH < 86.dp
        val isCompactCell = widgetW < 120.dp && widgetH < 115.dp
        val showArtist = !isCompactCell && widgetH >= 56.dp
        val padH = if (widgetW < 160.dp) 9.dp else 13.dp
        val padV = if (isSlimBar) 7.dp else 11.dp
        val overlayShadow = if (hasArt) {
            androidx.compose.ui.graphics.Shadow(
                color = Color.Black.copy(alpha = 0.72f),
                offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
                blurRadius = 6f
            )
        } else {
            ink.textShadow
        }
        val titleColor = if (hasArt) Color.White else ink.primary
        val artistColor = if (hasArt) Color.White.copy(alpha = 0.86f) else ink.secondary

        CoverArtworkImage(
            mediaState = mediaState,
            iconTint = if (hasArt) Color.White.copy(alpha = 0.54f) else ink.secondary.copy(alpha = 0.6f),
            placeholderColor = Color.Transparent,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (hasArt) {
                        Modifier.background(
                            if (isSlimBar) {
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.34f),
                                    0.5f to Color.Black.copy(alpha = 0.48f),
                                    1.0f to Color.Black.copy(alpha = 0.72f)
                                )
                            } else {
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.32f to Color.Black.copy(alpha = 0.16f),
                                    0.68f to Color.Black.copy(alpha = 0.58f),
                                    1.0f to Color.Black.copy(alpha = 0.86f)
                                )
                            }
                        )
                    } else Modifier
                )
                .padding(horizontal = padH, vertical = padV),
            contentAlignment = if (isSlimBar) Alignment.CenterStart else Alignment.BottomStart
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (isSlimBar) 1.dp else 2.dp)
            ) {
                Text(
                    text = songTitle,
                    style = when {
                        isCompactCell -> MaterialTheme.typography.labelMedium
                        widgetH >= 128.dp && widgetW >= 180.dp -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }.copy(
                        fontWeight = FontWeight.SemiBold,
                        shadow = overlayShadow
                    ),
                    color = titleColor,
                    maxLines = if (widgetH >= 130.dp && !isSlimBar) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showArtist) {
                    Text(
                        text = artistText,
                        style = MaterialTheme.typography.bodySmall.copy(shadow = overlayShadow),
                        color = artistColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Fully transparent minimal music widget displaying Now playing... (animated 3 dots)
 * or a 3-vertical-lines breathing equalizer icon, plus artist & song title.
 */
@Composable
private fun TransparentMinimalMusicWidget(
    mediaState: MediaPlaybackState,
    ink: SurfaceInkPalette,
    textAlignMode: String = "LEFT",
    showNowPlaying: Boolean = true,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textShadow = ink.textShadow ?: androidx.compose.ui.graphics.Shadow(
        color = if (ink.isLightInk) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.72f),
        offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
        blurRadius = 6f
    )
    val horizontalAlign = when (textAlignMode) {
        "CENTER" -> Alignment.CenterHorizontally
        "RIGHT" -> Alignment.End
        else -> Alignment.Start
    }
    val boxAlign = when (textAlignMode) {
        "CENTER" -> Alignment.Center
        "RIGHT" -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }
    val textAlign = when (textAlignMode) {
        "CENTER" -> TextAlign.Center
        "RIGHT" -> TextAlign.End
        else -> TextAlign.Start
    }

    val infiniteTransition = rememberInfiniteTransition(label = "transparentMusicAnim")
    val dotPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nowPlayingDots"
    )
    val breath1 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathBar1"
    )
    val breath2 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathBar2"
    )
    val breath3 by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 840, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathBar3"
    )

    val dotsText = when {
        !mediaState.isPlaying -> ""
        dotPhase < 1f -> "."
        dotPhase < 2f -> ".."
        else -> "..."
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onTap),
        contentAlignment = boxAlign
    ) {
        val isCompactWidth = maxWidth < 104.dp
        val hPad = if (isCompactWidth) 4.dp else 8.dp
        val barGap = if (isCompactWidth) 2.dp else 3.dp
        val barWidth = if (isCompactWidth) 2.5.dp else 3.dp
        val rowGap = if (isCompactWidth) 6.dp else 10.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = 4.dp),
            contentAlignment = boxAlign
        ) {
            if (!mediaState.hasPermission) {
                Text(
                    text = if (isCompactWidth) "♪" else tr("♪ Conectar música", "♪ Connect music"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        shadow = textShadow
                    ),
                    color = ink.primary,
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (mediaState.hasActiveSession && mediaState.title.isNotBlank()) {
                val subtitleLine = buildString {
                    if (mediaState.artist.isNotBlank() && !isCompactWidth) {
                        append(mediaState.artist)
                        append(" · ")
                    }
                    append(mediaState.title)
                }
                if (showNowPlaying) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = horizontalAlign,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (mediaState.isPlaying) {
                                if (isCompactWidth) "♪$dotsText" else "Now playing$dotsText"
                            } else {
                                tr("En pausa", "Paused")
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                shadow = textShadow
                            ),
                            color = ink.secondary,
                            textAlign = textAlign,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleLine,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                shadow = textShadow
                            ),
                            color = ink.primary,
                            textAlign = textAlign,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(rowGap)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = horizontalAlign,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (mediaState.artist.isNotBlank() && !isCompactWidth) {
                                Text(
                                    text = mediaState.artist,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        shadow = textShadow
                                    ),
                                    color = ink.secondary,
                                    textAlign = textAlign,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = mediaState.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = textShadow
                                ),
                                color = ink.primary,
                                textAlign = textAlign,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // 3-vertical-lines equalizer pinned to the right edge of the widget
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(barGap),
                            modifier = Modifier.height(18.dp)
                        ) {
                            val b1 = if (mediaState.isPlaying) breath1 else 0.35f
                            val b2 = if (mediaState.isPlaying) breath2 else 0.55f
                            val b3 = if (mediaState.isPlaying) breath3 else 0.35f
                            listOf(b1, b2, b3).forEach { frac ->
                                Box(
                                    modifier = Modifier
                                        .width(barWidth)
                                        .height((16.dp * frac).coerceAtLeast(4.dp))
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(ink.primary.copy(alpha = if (mediaState.isPlaying) 0.92f else 0.45f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfSlotTitleFallback(title: String, tileSize: Dp, ink: SurfaceInkPalette) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = title.ifBlank { tr("Siguiente en cola", "Up next") },
            tint = ink.secondary,
            modifier = Modifier.size((tileSize * 0.28f).coerceIn(12.dp, 18.dp))
        )
        if (tileSize >= 46.dp && title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(shadow = ink.textShadow),
                color = ink.primary.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MinimalPermissionPrompt(
    ink: SurfaceInkPalette,
    onGrantClick: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onGrantClick)
            .testTag("music_grant_access_button")
    ) {
        val widgetWidth = maxWidth
        val widgetHeight = maxHeight
        if (widgetHeight < 92.dp) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = ink.secondary,
                    modifier = Modifier.size(18.dp)
                )
                if (widgetWidth >= 140.dp) {
                    Text(
                        text = tr("Conectar música", "Connect music"),
                        style = MaterialTheme.typography.bodySmall.copy(shadow = ink.textShadow),
                        color = ink.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (widgetWidth >= 220.dp) {
                    Text(
                        text = tr("Activar", "Enable"),
                        style = MaterialTheme.typography.labelLarge.copy(shadow = ink.textShadow),
                        color = if (ink.isLightInk) Color.White else MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = ink.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tr("Conectar música", "Connect music"),
                    style = MaterialTheme.typography.titleSmall.copy(shadow = ink.textShadow),
                    color = ink.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (widgetHeight >= 112.dp) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tr("Toca para dar acceso", "Tap to grant access"),
                        style = MaterialTheme.typography.bodySmall.copy(shadow = ink.textShadow),
                        color = ink.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
