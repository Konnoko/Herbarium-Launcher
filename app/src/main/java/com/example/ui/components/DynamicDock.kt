package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.i18n.tr
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.ItemType
import com.example.data.preferences.DockStylePreset
import com.example.data.preferences.SeedbedSettings
import com.example.ui.state.ResolvedApp
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.SeedbedThemeDefaults
import com.example.ui.theme.toComposeShape

/**
 * Draws a soft rounded shadow strictly OUTSIDE the dock's exact silhouette so it never bleeds
 * through translucent/transparent docks or forms a mismatched dark bar along the bottom edge.
 */
internal fun Modifier.outerDockShadow(
    elevation: Dp,
    cornerRadius: Dp,
    opacity: Float,
    color: Color
): Modifier = drawBehind {
    val elevPx = elevation.toPx()
    val effectiveAlpha = (color.alpha * opacity).coerceIn(0f, 1f)
    if (elevPx <= 0.5f || effectiveAlpha <= 0.005f || size.width <= 0f || size.height <= 0f) {
        return@drawBehind
    }

    val r = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val dockPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                cornerRadius = CornerRadius(r, r)
            )
        )
    }

    clipPath(dockPath, clipOp = ClipOp.Difference) {
        val steps = 6
        val yOffset = elevPx * 0.14f
        for (i in steps downTo 1) {
            val t = i.toFloat() / steps
            val spread = elevPx * t * 0.85f
            val dy = yOffset * t
            val layerAlpha = effectiveAlpha * ((1f - t) * 0.24f + 0.04f)
            drawRoundRect(
                color = color.copy(alpha = layerAlpha),
                topLeft = Offset(-spread, -spread + dy),
                size = Size(size.width + spread * 2f, size.height + spread * 2f),
                cornerRadius = CornerRadius(r + spread, r + spread)
            )
        }
    }
}

@Composable
internal fun rememberDockVisualColors(
    settings: SeedbedSettings
): Pair<Color, Color> {
    val ext = SeedbedThemeDefaults.colors
    val baseOpacity = settings.dockOpacity.coerceIn(0f, 1f)
    val bgColor = when (settings.dockStyle) {
        DockStylePreset.NOTION_CARD -> ext.elevatedSurface.copy(alpha = baseOpacity)
        DockStylePreset.FLOATING_GLASS -> {
            val alpha = if (settings.dockFrostEffect) (baseOpacity * 0.70f) else baseOpacity
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha.coerceIn(0f, 1f))
        }
        DockStylePreset.MINIMAL_OUTLINE -> Color.Transparent
    }
    val borderColor = ext.border.copy(alpha = baseOpacity)
    return bgColor to borderColor
}

@Composable
internal fun dockFrostBrush(settings: SeedbedSettings): Brush? {
    val ext = SeedbedThemeDefaults.colors
    val baseOpacity = settings.dockOpacity.coerceIn(0f, 1f)
    if (settings.dockStyle != DockStylePreset.FLOATING_GLASS || !settings.dockFrostEffect || baseOpacity <= 0.01f) {
        return null
    }
    val topAlpha = (if (ext.isDark) 0.14f else 0.36f) * baseOpacity
    return Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = topAlpha),
            Color.Transparent
        )
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicDock(
    dockItems: List<HomeItemEntity>,
    folders: List<FolderEntity>,
    settings: SeedbedSettings,
    isLandscape: Boolean,
    isDragHovering: Boolean,
    showNewSlotIndicator: Boolean,
    resolveApp: (String?) -> ResolvedApp?,
    effectiveShape: (String?) -> IconShapeType,
    appsInFolder: (Long) -> List<ResolvedApp>,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    onAppClick: (ResolvedApp) -> Unit,
    onAppLongClick: (HomeItemEntity, ResolvedApp, Rect) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onFolderLongClick: (HomeItemEntity, FolderEntity) -> Unit,
    onDockBoundsChanged: (Rect) -> Unit,
    onOpenDrawerClick: () -> Unit,
    onEmptyLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEmptyDoubleTap: () -> Unit = {},
    notificationCounts: Map<String, Int> = emptyMap(),
    isPreview: Boolean = false,
    overrideWallpaperLum: Float? = null,
    getCachedIcon: (String, String?) -> ImageBitmap? = { _, _ -> null },
    onSeparatorFolderLongClick: (FolderEntity) -> Unit = {},
    onReorderDockItem: (itemId: Long, newIndex: Int) -> Unit = { _, _ -> }
) {
    val ext = SeedbedThemeDefaults.colors
    val haptics = LocalHapticFeedback.current
    val latestOnEmptyLongClick by rememberUpdatedState(onEmptyLongClick)
    val latestOnEmptyDoubleTap by rememberUpdatedState(onEmptyDoubleTap)
    val latestOnReorderDockItem by rememberUpdatedState(onReorderDockItem)
    val latestOnAppLongClick by rememberUpdatedState(onAppLongClick)
    val latestOnFolderLongClick by rememberUpdatedState(onFolderLongClick)
    val density = LocalDensity.current
    val bodyLineHeightDp = with(density) { MaterialTheme.typography.bodySmall.lineHeight.toDp() }
    val dragThresholdPx = with(density) { 8.dp.toPx() }
    val itemParentRects = remember { mutableStateMapOf<Long, Rect>() }
    var draggingDockItemId by remember { mutableStateOf<Long?>(null) }
    var dragFromIndex by remember { mutableIntStateOf(-1) }
    var dragTargetIndex by remember { mutableIntStateOf(-1) }
    var dragStartCenterX by remember { mutableFloatStateOf(0f) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragHasMoved by remember { mutableStateOf(false) }

    val displayedDockItems = remember(dockItems, settings.dockExpandInLandscape, isLandscape) {
        if (settings.dockExpandInLandscape && !isLandscape) dockItems.take(8) else dockItems
    }
    val separatorFolders = remember(
        settings.dockSeparatorEnabled,
        settings.dockSeparatorFolderIds,
        folders
    ) {
        if (!settings.dockSeparatorEnabled) {
            emptyList()
        } else {
            settings.dockSeparatorFolderIds.mapNotNull { id -> folders.firstOrNull { it.id == id } }
        }
    }
    val showTrailingDrawer = settings.dockSeparatorEnabled && settings.dockShowDrawerButton
    val trailingSlotsCount = (if (showTrailingDrawer) 1 else 0) + separatorFolders.size
    val hasTrailingZone = settings.dockSeparatorEnabled && trailingSlotsCount > 0

    val cornerRadius = settings.dockCornerRadius.dp
    val shape = RoundedCornerShape(cornerRadius)
    val baseOpacity = settings.dockOpacity.coerceIn(0f, 1f)

    val (containerColor, baseBorderColor) = rememberDockVisualColors(settings)
    val frostBrush = dockFrostBrush(settings)

    val borderColor by animateColorAsState(
        targetValue = if (isDragHovering) {
            MaterialTheme.colorScheme.primary
        } else {
            baseBorderColor
        },
        label = "dockBorderColor"
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isDragHovering) 2.dp else settings.dockBorderWidth.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dockBorderWidth"
    )

    val shadowColor = if (ext.isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF1F1E1A).copy(alpha = 0.28f)
    val effectiveShadowElevation = when {
        settings.dockStyle == DockStylePreset.MINIMAL_OUTLINE -> 0.dp
        baseOpacity <= 0.02f -> 0.dp
        else -> settings.dockElevation.dp
    }

    val expandFloatSpec = remember { spring<Float>(dampingRatio = 0.84f, stiffness = 340f) }
    val expandDpSpec = remember { spring<Dp>(dampingRatio = 0.84f, stiffness = 340f) }

    val targetDockHeight = (if (isLandscape) settings.dockHeightLandscape else settings.dockHeightPortrait).dp
    val targetBottomOffset = (if (isLandscape) settings.dockBottomOffsetLandscape else settings.dockBottomOffsetPortrait).dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isPreview) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    ) {
        val hideGestureEnabled = if (isLandscape) {
            settings.dockDoubleTapHideDesktopLandscape
        } else {
            settings.dockDoubleTapHideDesktop
        }
        val baseSidePad = when {
            isPreview -> if (isLandscape && hideGestureEnabled) 18.dp else 6.dp
            isLandscape && hideGestureEnabled -> 44.dp
            !isLandscape && hideGestureEnabled -> 16.dp
            else -> 12.dp
        }
        val safeBorder = settings.dockBorderWidth.dp
        val effectiveCorner = minOf(cornerRadius, targetDockHeight / 2f)
        val safePadHBase = maxOf(14.dp, effectiveCorner * 0.45f) + safeBorder
        val safePadVBase = (if (isLandscape) 4.dp else 5.dp) + safeBorder
        val availHBase = (targetDockHeight - safePadVBase * 2).coerceAtLeast(28.dp)
        val extraLabelHBase = if (settings.showLabelsDock) {
            bodyLineHeightDp * (if (settings.doubleLineLabels) 2 else 1) + 6.dp
        } else 0.dp
        val preferredMaxIconBase = minOf(
            settings.effectiveIconSizeDock().dp,
            (availHBase - 4.dp - extraLabelHBase - 2.dp).coerceAtLeast(22.dp)
        )
        val slotExtraWBase = if (settings.showLabelsDock) 22.dp else 4.dp
        val mainSlotsBase = displayedDockItems.size + if (showNewSlotIndicator) 1 else 0
        val showDividerBase = hasTrailingZone && mainSlotsBase > 0
        val totalSlotsBase = (mainSlotsBase + trailingSlotsCount).coerceAtLeast(1)
        val totalGapsBase = (totalSlotsBase - 1 + if (showDividerBase) 1 else 0).coerceAtLeast(0)
        val dividerWBase = if (showDividerBase) 2.dp else 0.dp
        val preferredGapBase = 10.dp
        val neededInnerW = (preferredMaxIconBase + slotExtraWBase) * totalSlotsBase +
            dividerWBase +
            preferredGapBase * totalGapsBase
        val trackMaxW = (maxWidth - baseSidePad * 2).coerceAtLeast(120.dp)
        val neededWidthFraction = ((neededInnerW + safePadHBase * 2) / trackMaxW).coerceIn(0f, 1f)

        val baseLandscapeFraction = settings.dockWidthFractionLandscape.coerceIn(0.35f, 1f)
        val targetWidthFraction = when {
            settings.dockExpandInLandscape && isLandscape ->
                maxOf(baseLandscapeFraction, neededWidthFraction).coerceIn(0.35f, 1f)
            isLandscape -> baseLandscapeFraction
            else -> settings.dockWidthFractionPortrait.coerceIn(0.4f, 1f)
        }
        val isEdgeToEdge = !hideGestureEnabled &&
            settings.dockExpandInLandscape &&
            isLandscape &&
            targetWidthFraction >= 0.96f
        val horizBias = when {
            isEdgeToEdge -> 0f
            isLandscape -> settings.dockHorizontalBiasLandscape
            else -> settings.dockHorizontalBiasPortrait
        }
        val targetSidePadding = when {
            isEdgeToEdge -> 2.dp
            else -> baseSidePad
        }

        val widthFraction by animateFloatAsState(
            targetValue = targetWidthFraction,
            animationSpec = expandFloatSpec,
            label = "dockWidthFraction"
        )
        val dockHeight by animateDpAsState(
            targetValue = targetDockHeight,
            animationSpec = expandDpSpec,
            label = "dockHeight"
        )
        val bottomOffset by animateDpAsState(
            targetValue = targetBottomOffset,
            animationSpec = expandDpSpec,
            label = "dockBottomOffset"
        )
        val sidePadding by animateDpAsState(
            targetValue = targetSidePadding,
            animationSpec = expandDpSpec,
            label = "dockSidePadding"
        )

        val trackWidthDp = (maxWidth - sidePadding * 2).coerceAtLeast(120.dp)
        val pillWidthDp = (trackWidthDp * widthFraction.coerceIn(0.35f, 1f)).coerceAtMost(trackWidthDp)
        val freeTrackDp = (trackWidthDp - pillWidthDp).coerceAtLeast(0.dp)
        val leftZoneWidthDp = when {
            horizBias < -0.25f -> sidePadding
            horizBias > 0.25f -> sidePadding + freeTrackDp
            else -> sidePadding + freeTrackDp / 2f
        }
        val rightZoneWidthDp = (maxWidth - pillWidthDp - leftZoneWidthDp).coerceAtLeast(0.dp)

        val fillColor = if (isDragHovering) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            containerColor
        }
        val effectiveBgModifier = if (frostBrush != null && !isDragHovering) {
            Modifier.background(fillColor).background(frostBrush)
        } else {
            Modifier.background(fillColor)
        }
        val effectiveBorderModifier = if (borderWidth > 0.dp && borderColor.alpha > 0.005f) {
            Modifier.border(width = borderWidth, color = borderColor, shape = shape)
        } else {
            Modifier
        }
        val dockInk = rememberSurfaceInkPalette(
            settings = settings,
            surfaceColor = fillColor,
            hasFrost = frostBrush != null && !isDragHovering,
            overrideWallpaperLum = overrideWallpaperLum,
            isLandscape = isLandscape
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    bottom = if (isPreview) (bottomOffset * 0.5f).coerceIn(4.dp, 20.dp) else bottomOffset
                ),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left empty side zone outside the dock pill (double-tap hide/show desktop)
            Box(
                modifier = Modifier
                    .width(leftZoneWidthDp)
                    .height(dockHeight)
                    .then(
                        if (!isPreview && hideGestureEnabled && leftZoneWidthDp > 0.dp) {
                            Modifier
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { latestOnEmptyDoubleTap() },
                                        onLongPress = { latestOnEmptyLongClick() }
                                    )
                                }
                                .testTag("dock_side_zone_left")
                        } else {
                            Modifier
                        }
                    )
            )

            Box(
                modifier = Modifier
                    .width(pillWidthDp)
                    .height(dockHeight)
                    .then(
                        if (isPreview) Modifier
                        else Modifier.onGloballyPositioned { coords -> onDockBoundsChanged(coords.boundsInRoot()) }
                    )
                    .outerDockShadow(
                        elevation = effectiveShadowElevation,
                        cornerRadius = cornerRadius,
                        opacity = if (isDragHovering) 1f else baseOpacity,
                        color = shadowColor
                    )
                    .clip(shape)
                    .then(effectiveBgModifier)
                    .then(effectiveBorderModifier)
                    .then(
                        if (isPreview) Modifier
                        else Modifier
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onLongPress = { latestOnEmptyLongClick() }
                                )
                            }
                            .testTag("dynamic_dock")
                    )
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                ) {
                val safeBorder = settings.dockBorderWidth.dp
                val effectiveCornerRadius = minOf(cornerRadius, maxHeight / 2f)
                val safePadH = maxOf(14.dp, effectiveCornerRadius * 0.45f) + safeBorder
                val safePadV = (if (isLandscape) 4.dp else 5.dp) + safeBorder
                val availW = (maxWidth - safePadH * 2).coerceAtLeast(48.dp)
                val availH = (maxHeight - safePadV * 2).coerceAtLeast(28.dp)

                val mainSlots = displayedDockItems.size + if (showNewSlotIndicator) 1 else 0
                val showSeparatorDivider = hasTrailingZone && mainSlots > 0
                val visibleSlots = (mainSlots + trailingSlotsCount).coerceAtLeast(1)
                val totalGapCount = (visibleSlots - 1 + if (showSeparatorDivider) 1 else 0).coerceAtLeast(0)
                val dividerW = if (showSeparatorDivider) 2.dp else 0.dp
                val slotExtraW = if (settings.showLabelsDock) 22.dp else 4.dp
                val itemPadH = slotExtraW
                val itemPadV = 4.dp // 2.dp each side from AppIconTile / FolderIconTile
                val extraLabelH = if (settings.showLabelsDock) {
                    with(LocalDensity.current) { MaterialTheme.typography.bodySmall.lineHeight.toDp() } *
                        (if (settings.doubleLineLabels) 2 else 1) + 6.dp
                } else {
                    0.dp
                }
                val safetyV = 2.dp
                val preferredMaxIcon = minOf(
                    settings.effectiveIconSizeDock().dp,
                    (availH - itemPadV - extraLabelH - safetyV).coerceAtLeast(22.dp)
                )

                val preferredGap = 10.dp
                val minGap = 4.dp

                val fitAtPreferred = (preferredMaxIcon + itemPadH) * visibleSlots + dividerW + preferredGap * totalGapCount
                val fitAtMinGap = (preferredMaxIcon + itemPadH) * visibleSlots + dividerW + minGap * totalGapCount

                val computedGap = when {
                    fitAtPreferred <= availW -> preferredGap
                    fitAtMinGap <= availW && totalGapCount > 0 ->
                        ((availW - dividerW - (preferredMaxIcon + itemPadH) * visibleSlots) / totalGapCount).coerceIn(minGap, preferredGap)
                    else -> minGap
                }

                val maxIconByWidth = ((availW - dividerW - computedGap * totalGapCount) / visibleSlots) - itemPadH
                val needsScroll = maxIconByWidth < 28.dp
                val targetItemIconSize = if (needsScroll) {
                    minOf(preferredMaxIcon, 36.dp)
                } else {
                    minOf(preferredMaxIcon, maxIconByWidth).coerceAtLeast(22.dp)
                }
                val itemIconSize by animateDpAsState(
                    targetValue = targetItemIconSize,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
                    label = "dockItemIconSize"
                )

                val scrollState = rememberScrollState()
                val rowModifier = if (needsScroll) {
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .horizontalScroll(scrollState)
                        .padding(horizontal = safePadH, vertical = safePadV)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = safePadH, vertical = safePadV)
                }

                Row(
                    modifier = rowModifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(
                        space = computedGap,
                        alignment = if (needsScroll) Alignment.Start else Alignment.CenterHorizontally
                    )
                ) {
                    // Optional separated leading zone (left side): pinned Dock Folders & App Drawer button
                    if (hasTrailingZone) {
                        separatorFolders.forEach { folder ->
                            androidx.compose.runtime.key("dock_sep_folder_${folder.id}") {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = itemIconSize + slotExtraW)
                                        .combinedClickable(
                                            onClick = { onFolderClick(folder) },
                                            onLongClick = { onSeparatorFolderLongClick(folder) }
                                        )
                                        .testTag("dock_sep_folder_${folder.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FolderIconTile(
                                        folder = folder,
                                        apps = appsInFolder(folder.id),
                                        iconShape = settings.effectiveShapeDock(),
                                        iconPackKey = settings.iconPackPackage,
                                        iconSize = itemIconSize,
                                        showLabel = settings.showLabelsDock,
                                        loadIcon = loadIcon,
                                        textColor = dockInk.primary,
                                        labelShadow = dockInk.textShadow,
                                        getCachedIcon = getCachedIcon,
                                        maxLabelWidth = itemIconSize + slotExtraW - 4.dp,
                                        labelSpacerHeight = 3.dp,
                                        labelMaxLines = if (settings.doubleLineLabels) 2 else 1,
                                        badgeCount = if (settings.showNotificationBadges) {
                                            appsInFolder(folder.id).sumOf { notificationCounts[it.packageName] ?: 0 }
                                        } else 0,
                                        badgeStyle = rememberNotificationBadgeStyle(settings)
                                    )
                                }
                            }
                        }

                        if (showTrailingDrawer) {
                            DockDrawerTile(
                                iconSize = itemIconSize,
                                shapeType = settings.effectiveShapeDock(),
                                showLabel = settings.showLabelsDock,
                                labelMaxLines = if (settings.doubleLineLabels) 2 else 1,
                                maxLabelWidth = itemIconSize + slotExtraW - 4.dp,
                                dockInk = dockInk,
                                modifier = Modifier
                                    .widthIn(max = itemIconSize + slotExtraW)
                                    .combinedClickable(
                                        onClick = onOpenDrawerClick,
                                        onLongClick = onEmptyLongClick
                                    )
                                    .testTag("dock_drawer_button")
                            )
                        }

                        if (showSeparatorDivider) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .width(1.dp)
                                    .height((itemIconSize * 0.42f).coerceIn(14.dp, 22.dp))
                                    .clip(CircleShape)
                                    .background(dockInk.primary.copy(alpha = 0.22f))
                                    .testTag("dock_separator_divider")
                            )
                        }
                    }

                    if (displayedDockItems.isEmpty() && !showNewSlotIndicator && !hasTrailingZone) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    onClick = onOpenDrawerClick,
                                    onLongClick = onEmptyLongClick
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr(
                                    "Mantén pulsado para ajustes · Arrastra apps aquí",
                                    "Long press for settings · Drag apps here"
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(shadow = dockInk.textShadow),
                                color = dockInk.secondary
                            )
                        }
                    } else if (displayedDockItems.isNotEmpty()) {
                        val slotStridePx = with(density) { (itemIconSize + slotExtraW + computedGap).toPx() }
                        val visibleDockList = displayedDockItems
                        val latestVisibleDockList by rememberUpdatedState(visibleDockList)

                        dockItems.forEachIndexed { index, item ->
                            val isExtraItem = settings.dockExpandInLandscape && index >= 8
                            val isBeingDragged = draggingDockItemId == item.id
                            val targetShiftPx = when {
                                draggingDockItemId == null || !dragHasMoved || isBeingDragged -> 0f
                                dragFromIndex < dragTargetIndex && index in (dragFromIndex + 1)..dragTargetIndex -> -slotStridePx
                                dragFromIndex > dragTargetIndex && index in dragTargetIndex until dragFromIndex -> slotStridePx
                                else -> 0f
                            }
                            val animatedShiftPx by animateFloatAsState(
                                targetValue = targetShiftPx,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "dockSiblingShift_${item.id}"
                            )
                            val itemDragVisualModifier = Modifier
                                .zIndex(if (isBeingDragged) 10f else 0f)
                                .graphicsLayer {
                                    if (isBeingDragged) {
                                        translationX = dragAccumX
                                        scaleX = if (dragHasMoved) 1.14f else 1.06f
                                        scaleY = if (dragHasMoved) 1.14f else 1.06f
                                        alpha = if (dragHasMoved) 0.94f else 1f
                                    } else {
                                        translationX = animatedShiftPx
                                    }
                                }

                            val renderItem: @Composable () -> Unit = {
                                when (item.type) {
                                    ItemType.APP -> {
                                        val app = resolveApp(item.packageName)
                                        if (app != null) {
                                            var iconBounds by remember(item.id) { mutableStateOf(Rect.Zero) }
                                            Box(
                                                modifier = Modifier
                                                    .zIndex(if (isBeingDragged) 10f else 0f)
                                                    .widthIn(max = itemIconSize + slotExtraW)
                                                    .onGloballyPositioned { coords ->
                                                        iconBounds = coords.boundsInRoot()
                                                        itemParentRects[item.id] = coords.boundsInParent()
                                                    }
                                                    .clickable(onClick = { onAppClick(app) })
                                                    .then(
                                                        if (isPreview) Modifier
                                                        else Modifier.pointerInput(item.id, index, visibleDockList.size) {
                                                            detectDragGesturesAfterLongPress(
                                                                onDragStart = {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    draggingDockItemId = item.id
                                                                    dragFromIndex = index
                                                                    dragTargetIndex = index
                                                                    dragStartCenterX = itemParentRects[item.id]?.center?.x ?: 0f
                                                                    dragAccumX = 0f
                                                                    dragHasMoved = false
                                                                },
                                                                onDrag = { change, dragAmount ->
                                                                    change.consume()
                                                                    dragAccumX += dragAmount.x
                                                                    if (kotlin.math.abs(dragAccumX) > dragThresholdPx) {
                                                                        dragHasMoved = true
                                                                    }
                                                                    if (dragHasMoved) {
                                                                        val curCenterX = dragStartCenterX + dragAccumX
                                                                        val list = latestVisibleDockList
                                                                        var bestIdx = dragTargetIndex
                                                                        var bestDist = Float.MAX_VALUE
                                                                        list.forEachIndexed { slotIdx, slotItem ->
                                                                            val rect = itemParentRects[slotItem.id] ?: return@forEachIndexed
                                                                            val d = kotlin.math.abs(rect.center.x - curCenterX)
                                                                            if (d < bestDist) {
                                                                                bestDist = d
                                                                                bestIdx = slotIdx
                                                                            }
                                                                        }
                                                                        if (bestIdx != dragTargetIndex) {
                                                                            dragTargetIndex = bestIdx.coerceIn(0, (list.size - 1).coerceAtLeast(0))
                                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        }
                                                                    }
                                                                },
                                                                onDragEnd = {
                                                                    val moved = dragHasMoved
                                                                    val from = dragFromIndex
                                                                    val to = dragTargetIndex
                                                                    draggingDockItemId = null
                                                                    dragFromIndex = -1
                                                                    dragTargetIndex = -1
                                                                    dragAccumX = 0f
                                                                    dragHasMoved = false
                                                                    if (moved && to >= 0 && to != from) {
                                                                        latestOnReorderDockItem(item.id, to)
                                                                    } else if (!moved) {
                                                                        latestOnAppLongClick(item, app, iconBounds)
                                                                    }
                                                                },
                                                                onDragCancel = {
                                                                    draggingDockItemId = null
                                                                    dragFromIndex = -1
                                                                    dragTargetIndex = -1
                                                                    dragAccumX = 0f
                                                                    dragHasMoved = false
                                                                }
                                                            )
                                                        }
                                                    )
                                                    .testTag("dock_app_${app.packageName}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(modifier = itemDragVisualModifier) {
                                                    AppIconTile(
                                                        app = app,
                                                        shapeType = effectiveShape(app.packageName),
                                                        iconPackKey = settings.iconPackPackage,
                                                        iconSize = itemIconSize,
                                                        showLabel = settings.showLabelsDock,
                                                        loadIcon = loadIcon,
                                                        textColor = dockInk.primary,
                                                        labelShadow = dockInk.textShadow,
                                                        getCachedIcon = getCachedIcon,
                                                        maxLabelWidth = itemIconSize + slotExtraW - 4.dp,
                                                        labelSpacerHeight = 3.dp,
                                                        labelMaxLines = if (settings.doubleLineLabels) 2 else 1,
                                                        badgeCount = if (settings.showNotificationBadges) (notificationCounts[app.packageName] ?: 0) else 0,
                                                        badgeStyle = rememberNotificationBadgeStyle(settings)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    ItemType.FOLDER -> {
                                        val folder = folders.firstOrNull { it.id == item.folderId }
                                        if (folder != null) {
                                            Box(
                                                modifier = Modifier
                                                    .zIndex(if (isBeingDragged) 10f else 0f)
                                                    .widthIn(max = itemIconSize + slotExtraW)
                                                    .onGloballyPositioned { coords ->
                                                        itemParentRects[item.id] = coords.boundsInParent()
                                                    }
                                                    .clickable(onClick = { onFolderClick(folder) })
                                                    .then(
                                                        if (isPreview) Modifier
                                                        else Modifier.pointerInput(item.id, index, visibleDockList.size) {
                                                            detectDragGesturesAfterLongPress(
                                                                onDragStart = {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    draggingDockItemId = item.id
                                                                    dragFromIndex = index
                                                                    dragTargetIndex = index
                                                                    dragStartCenterX = itemParentRects[item.id]?.center?.x ?: 0f
                                                                    dragAccumX = 0f
                                                                    dragHasMoved = false
                                                                },
                                                                onDrag = { change, dragAmount ->
                                                                    change.consume()
                                                                    dragAccumX += dragAmount.x
                                                                    if (kotlin.math.abs(dragAccumX) > dragThresholdPx) {
                                                                        dragHasMoved = true
                                                                    }
                                                                    if (dragHasMoved) {
                                                                        val curCenterX = dragStartCenterX + dragAccumX
                                                                        val list = latestVisibleDockList
                                                                        var bestIdx = dragTargetIndex
                                                                        var bestDist = Float.MAX_VALUE
                                                                        list.forEachIndexed { slotIdx, slotItem ->
                                                                            val rect = itemParentRects[slotItem.id] ?: return@forEachIndexed
                                                                            val d = kotlin.math.abs(rect.center.x - curCenterX)
                                                                            if (d < bestDist) {
                                                                                bestDist = d
                                                                                bestIdx = slotIdx
                                                                            }
                                                                        }
                                                                        if (bestIdx != dragTargetIndex) {
                                                                            dragTargetIndex = bestIdx.coerceIn(0, (list.size - 1).coerceAtLeast(0))
                                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        }
                                                                    }
                                                                },
                                                                onDragEnd = {
                                                                    val moved = dragHasMoved
                                                                    val from = dragFromIndex
                                                                    val to = dragTargetIndex
                                                                    draggingDockItemId = null
                                                                    dragFromIndex = -1
                                                                    dragTargetIndex = -1
                                                                    dragAccumX = 0f
                                                                    dragHasMoved = false
                                                                    if (moved && to >= 0 && to != from) {
                                                                        latestOnReorderDockItem(item.id, to)
                                                                    } else if (!moved) {
                                                                        latestOnFolderLongClick(item, folder)
                                                                    }
                                                                },
                                                                onDragCancel = {
                                                                    draggingDockItemId = null
                                                                    dragFromIndex = -1
                                                                    dragTargetIndex = -1
                                                                    dragAccumX = 0f
                                                                    dragHasMoved = false
                                                                }
                                                            )
                                                        }
                                                    )
                                                    .testTag("dock_folder_${folder.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(modifier = itemDragVisualModifier) {
                                                    FolderIconTile(
                                                        folder = folder,
                                                        apps = appsInFolder(folder.id),
                                                        iconShape = settings.effectiveShapeDock(),
                                                        iconPackKey = settings.iconPackPackage,
                                                        iconSize = itemIconSize,
                                                        showLabel = settings.showLabelsDock,
                                                        loadIcon = loadIcon,
                                                        textColor = dockInk.primary,
                                                        labelShadow = dockInk.textShadow,
                                                        getCachedIcon = getCachedIcon,
                                                        maxLabelWidth = itemIconSize + slotExtraW - 4.dp,
                                                        labelSpacerHeight = 3.dp,
                                                        labelMaxLines = if (settings.doubleLineLabels) 2 else 1,
                                                        badgeCount = if (settings.showNotificationBadges) {
                                                            appsInFolder(folder.id).sumOf { notificationCounts[it.packageName] ?: 0 }
                                                        } else 0,
                                                        badgeStyle = rememberNotificationBadgeStyle(settings)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            androidx.compose.runtime.key(item.id) {
                                if (isExtraItem) {
                                    val delayMs = ((index - 8).coerceIn(0, 10)) * 22
                                    AnimatedVisibility(
                                        visible = isLandscape,
                                        enter = fadeIn(tween(durationMillis = 220, delayMillis = delayMs)) +
                                            expandHorizontally(
                                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
                                                expandFrom = Alignment.CenterHorizontally
                                            ) +
                                            scaleIn(
                                                initialScale = 0.72f,
                                                animationSpec = tween(durationMillis = 220, delayMillis = delayMs)
                                            ),
                                        exit = fadeOut(tween(durationMillis = 130)) +
                                            shrinkHorizontally(
                                                animationSpec = spring(dampingRatio = 0.9f, stiffness = 420f),
                                                shrinkTowards = Alignment.CenterHorizontally
                                            ) +
                                            scaleOut(
                                                targetScale = 0.72f,
                                                animationSpec = tween(durationMillis = 130)
                                            )
                                    ) {
                                        renderItem()
                                    }
                                } else {
                                    renderItem()
                                }
                            }
                        }
                    }

                    // Dynamic expanding slot indicator while dragging an icon over the dock
                    AnimatedVisibility(visible = showNewSlotIndicator) {
                        Box(
                            modifier = Modifier
                                .size(itemIconSize)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("dock_new_slot_indicator"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Nuevo espacio en el dock",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                }
            }

            // Right empty side zone outside the dock pill (double-tap hide/show desktop)
            Box(
                modifier = Modifier
                    .width(rightZoneWidthDp)
                    .height(dockHeight)
                    .then(
                        if (!isPreview && hideGestureEnabled && rightZoneWidthDp > 0.dp) {
                            Modifier
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { latestOnEmptyDoubleTap() },
                                        onLongPress = { latestOnEmptyLongClick() }
                                    )
                                }
                                .testTag("dock_side_zone_right")
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}

@Composable
private fun DockDrawerTile(
    iconSize: Dp,
    shapeType: IconShapeType,
    showLabel: Boolean,
    labelMaxLines: Int = 1,
    maxLabelWidth: Dp,
    dockInk: SurfaceInkPalette,
    modifier: Modifier = Modifier
) {
    val outerShape = shapeType.toComposeShape()
    Column(
        modifier = modifier.padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(outerShape)
                .background(dockInk.slotBg)
                .border(1.dp, dockInk.slotBorder, outerShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = tr("Cajón de aplicaciones", "App drawer"),
                tint = dockInk.primary,
                modifier = Modifier.size((iconSize * 0.54f).coerceIn(14.dp, 28.dp))
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = tr("Cajón", "Drawer"),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    shadow = dockInk.textShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = dockInk.primary,
                maxLines = labelMaxLines,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = maxLabelWidth)
            )
        }
    }
}
