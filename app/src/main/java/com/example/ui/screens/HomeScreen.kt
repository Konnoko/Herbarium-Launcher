package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToPhotos
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.ItemType
import com.example.data.db.LauncherPageEntity
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.service.SeedbedWidgetHostManager
import com.example.service.computeWidgetMinSpan
import com.example.ui.components.AppIconTile
import com.example.ui.components.BluetoothBatteryWidget
import com.example.ui.components.DepthClockWidget
import com.example.ui.components.DynamicDock
import com.example.ui.components.FolderIconTile
import com.example.ui.components.MusicWidgetCard
import com.example.ui.components.rememberNotificationBadgeStyle
import com.example.ui.components.SystemWidgetView
import androidx.compose.ui.unit.IntSize
import com.example.ui.i18n.tr
import com.example.ui.state.IconZone
import com.example.ui.state.ResolvedApp
import com.example.ui.state.SeedbedUiState
import com.example.ui.theme.SeedbedThemeDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt

private data class ActiveHomeDrag(
    val item: HomeItemEntity,
    val pointerInRoot: Offset,
    val initialItemPosInRoot: Offset,
    val dragOffset: Offset = Offset.Zero,
    val itemWidthPx: Float,
    val itemHeightPx: Float
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    uiState: SeedbedUiState,
    isLandscape: Boolean,
    widgetHostManager: SeedbedWidgetHostManager,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onAppClick: (ResolvedApp) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onShowFloatingAppMenu: (HomeItemEntity, ResolvedApp, Rect, Boolean) -> Unit,
    onShowFloatingWidgetMenu: (HomeItemEntity, Rect) -> Unit = { _, _ -> },
    onEditFolder: (FolderEntity) -> Unit,
    onUpdateWidgetBounds: (itemId: Long, col: Int, row: Int, spanX: Int, spanY: Int) -> Unit,
    onMoveItemToGrid: (Long, Long, Int, Int) -> Unit,
    onMoveItemToDock: (Long, Int?) -> Unit,
    onMergeIntoFolder: (Long, Long) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onQuickAddPage: () -> Unit,
    onDockBoundsChanged: (Rect) -> Unit,
    externalDrawerDragOverDock: Boolean,
    currentPageChanged: (Long) -> Unit,
    modifier: Modifier = Modifier,
    externalResizeWidgetId: Long? = null,
    onExternalResizeConsumed: () -> Unit = {},
    onClockWidgetBoundsChanged: (Rect, IntSize) -> Unit = { _, _ -> },
    onOpenClockApp: () -> Unit = {},
    onOpenCalendarApp: () -> Unit = {},
    isClockMaskEditing: Boolean = false,
    onOpenBluetoothConfig: () -> Unit = {},
    externalDrawerDragPointer: Offset? = null,
    onExternalDrawerDropTargetChanged: (pageId: Long?, col: Int, row: Int, mergeItemId: Long?) -> Unit = { _, _, _, _ -> },
    onDoubleTapLock: () -> Unit = {},
    onSwipeDownNotifications: () -> Unit = {},
    getCachedIcon: (String, String?) -> ImageBitmap? = { _, _ -> null },
    onReorderDockItem: (itemId: Long, newIndex: Int) -> Unit = { _, _ -> },
    onOpenWidgets: () -> Unit = {},
    onSetDefaultHomePage: (LauncherPageEntity) -> Unit = {}
) {
    val ext = SeedbedThemeDefaults.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val pages = uiState.pagesForOrientation(isLandscape)
    val safePageCount = pages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { safePageCount })

    val defaultPageIndex = remember(pages, uiState.settings, isLandscape) {
        val targetId = uiState.settings.effectiveDefaultHomePageId(isLandscape)
        pages.indexOfFirst { it.id == targetId }.takeIf { it >= 0 } ?: 0
    }

    var savedPortraitPage by remember { mutableIntStateOf(0) }
    var savedLandscapePage by remember { mutableIntStateOf(0) }
    var initialPortraitApplied by remember { mutableStateOf(false) }
    var initialLandscapeApplied by remember { mutableStateOf(false) }
    var prevLandscape by remember { mutableStateOf(isLandscape) }

    LaunchedEffect(pagerState.currentPage, isLandscape) {
        if (isLandscape) savedLandscapePage = pagerState.currentPage
        else savedPortraitPage = pagerState.currentPage
    }

    LaunchedEffect(pages.size, defaultPageIndex, isLandscape) {
        if (pages.isNotEmpty()) {
            if (!isLandscape && !initialPortraitApplied) {
                initialPortraitApplied = true
                savedPortraitPage = defaultPageIndex
                pagerState.scrollToPage(defaultPageIndex.coerceIn(0, pages.lastIndex))
            } else if (isLandscape && !initialLandscapeApplied) {
                initialLandscapeApplied = true
                savedLandscapePage = defaultPageIndex
                pagerState.scrollToPage(defaultPageIndex.coerceIn(0, pages.lastIndex))
            }
        }
    }

    LaunchedEffect(isLandscape, pages.size) {
        if (prevLandscape != isLandscape) {
            prevLandscape = isLandscape
            val target = if (isLandscape) {
                if (initialLandscapeApplied) savedLandscapePage else defaultPageIndex
            } else {
                if (initialPortraitApplied) savedPortraitPage else defaultPageIndex
            }.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            pagerState.scrollToPage(target)
        } else if (pagerState.currentPage >= pages.size && pages.isNotEmpty()) {
            pagerState.scrollToPage((pages.size - 1).coerceAtLeast(0))
        }
    }

    val currentPage = pages.getOrNull(pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
    LaunchedEffect(currentPage?.id) {
        currentPage?.id?.let(currentPageChanged)
    }

    val cols = if (isLandscape) uiState.settings.homeColsLandscape else uiState.settings.homeColsPortrait
    val rows = if (isLandscape) uiState.settings.homeRowsLandscape else uiState.settings.homeRowsPortrait

    // Expandable '+' button next to page indicator when tapped
    var showAddPageButton by remember { mutableStateOf(false) }
    LaunchedEffect(showAddPageButton) {
        if (showAddPageButton) {
            delay(4500L)
            showAddPageButton = false
        }
    }

    // Drag & Drop state in root coordinates
    var activeDrag by remember { mutableStateOf<ActiveHomeDrag?>(null) }
    var resizingWidgetId by remember { mutableStateOf<Long?>(null) }
    var gridBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var dockBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var pagerWidthPx by remember { mutableFloatStateOf(0f) }
    var hoverCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var hoverSpan by remember { mutableStateOf(1 to 1) }
    var hoverCellValid by remember { mutableStateOf(true) }
    var hoverMergeItem by remember { mutableStateOf<HomeItemEntity?>(null) }
    var isHoveringDock by remember { mutableStateOf(false) }
    var lastPageFlipTime by remember { mutableStateOf(0L) }
    var showHomeQuickMenu by remember { mutableStateOf(false) }
    var desktopItemsHiddenPortrait by remember { mutableStateOf(false) }
    var desktopItemsHiddenLandscape by remember { mutableStateOf(false) }
    val desktopItemsHidden = if (isLandscape) desktopItemsHiddenLandscape else desktopItemsHiddenPortrait
    val desktopItemsAlpha by animateFloatAsState(
        targetValue = if (desktopItemsHidden) 0f else 1f,
        animationSpec = tween(durationMillis = 280),
        label = "desktopItemsFade"
    )
    LaunchedEffect(uiState.settings.dockDoubleTapHideDesktop) {
        if (!uiState.settings.dockDoubleTapHideDesktop) desktopItemsHiddenPortrait = false
    }
    LaunchedEffect(uiState.settings.dockDoubleTapHideDesktopLandscape) {
        if (!uiState.settings.dockDoubleTapHideDesktopLandscape) desktopItemsHiddenLandscape = false
    }
    BackHandler(enabled = showHomeQuickMenu) {
        showHomeQuickMenu = false
    }

    LaunchedEffect(externalResizeWidgetId) {
        if (externalResizeWidgetId != null) {
            resizingWidgetId = externalResizeWidgetId
            onExternalResizeConsumed()
        }
    }

    LaunchedEffect(uiState.homeNavigationTick) {
        if (uiState.homeNavigationTick > 0 && pages.isNotEmpty()) {
            resizingWidgetId = null
            activeDrag = null
            showAddPageButton = false
            val target = defaultPageIndex.coerceIn(0, pages.lastIndex)
            if (isLandscape) savedLandscapePage = target else savedPortraitPage = target
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    // Exit inline widget resize mode on system back press or when page changes
    BackHandler(enabled = resizingWidgetId != null) {
        resizingWidgetId = null
    }
    LaunchedEffect(pagerState.currentPage, isLandscape) {
        resizingWidgetId = null
    }

    var columnContentBottomInRoot by remember { mutableFloatStateOf(0f) }
    val dockItems = uiState.dockItemsForOrientation(isLandscape)
    val dockBaseSizeDp = (if (isLandscape) {
        uiState.settings.dockHeightLandscape + uiState.settings.dockBottomOffsetLandscape
    } else {
        uiState.settings.dockHeightPortrait + uiState.settings.dockBottomOffsetPortrait
    }).dp
    val animatedFormulaDockDp by animateDpAsState(
        targetValue = dockBaseSizeDp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
        label = "homeDockReserve"
    )
    val measuredDockOccupiedDp = if (dockBoundsInRoot.height > 0f && columnContentBottomInRoot > 0f) {
        with(density) { (columnContentBottomInRoot - dockBoundsInRoot.top).coerceAtLeast(0f).toDp() }
    } else {
        0.dp
    }
    val topGridSpacing = if (isLandscape) 10.dp else 14.dp
    val bottomDockClearance = if (uiState.settings.hidePageIndicator) {
        if (isLandscape) 10.dp else 14.dp
    } else {
        if (isLandscape) 6.dp else 8.dp
    }
    val dockReservedBottom = maxOf(animatedFormulaDockDp, measuredDockOccupiedDp) + bottomDockClearance

    val latestOnOpenDrawer by rememberUpdatedState(onOpenDrawer)
    val latestOnSwipeDownNotif by rememberUpdatedState(onSwipeDownNotifications)
    val latestSwipeUpEnabled by rememberUpdatedState(uiState.settings.swipeUpDrawer)
    val latestSwipeDownEnabled by rememberUpdatedState(uiState.settings.swipeDownNotifications)

    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }

    // Live cell highlight & folder-merge detection when dragging an app from the Drawer onto the Desktop
    var externalHoverCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var externalHoverMergeItemId by remember { mutableStateOf<Long?>(null) }
    var externalHoverValid by remember { mutableStateOf(true) }
    val latestOnExternalDropTarget by rememberUpdatedState(onExternalDrawerDropTargetChanged)

    LaunchedEffect(externalDrawerDragPointer, gridBoundsInRoot, currentPage?.id, cols, rows, uiState.homeItems, isLandscape) {
        val ptr = externalDrawerDragPointer
        val page = currentPage
        if (ptr == null || page == null || gridBoundsInRoot.width <= 0f || gridBoundsInRoot.height <= 0f) {
            externalHoverCell = null
            externalHoverMergeItemId = null
            externalHoverValid = true
            latestOnExternalDropTarget(null, 0, 0, null)
            return@LaunchedEffect
        }
        val pageItems = uiState.itemsOnPage(page.id, isLandscape)
        val cellW = gridBoundsInRoot.width / cols
        val cellH = gridBoundsInRoot.height / rows
        val floatC = (ptr.x - gridBoundsInRoot.left) / cellW
        val floatR = (ptr.y - gridBoundsInRoot.top) / cellH
        val ptrCol = floor(floatC).toInt().coerceIn(0, (cols - 1).coerceAtLeast(0))
        val ptrRow = floor(floatR).toInt().coerceIn(0, (rows - 1).coerceAtLeast(0))

        val mergeTarget = pageItems.firstOrNull { candidate ->
            (candidate.type == ItemType.APP || candidate.type == ItemType.FOLDER) &&
                (if (isLandscape) candidate.landscapeCol else candidate.portraitCol) == ptrCol &&
                (if (isLandscape) candidate.landscapeRow else candidate.portraitRow) == ptrRow
        }
        if (mergeTarget != null) {
            externalHoverMergeItemId = mergeTarget.id
            externalHoverCell = ptrCol to ptrRow
            externalHoverValid = true
            latestOnExternalDropTarget(page.id, ptrCol, ptrRow, mergeTarget.id)
        } else {
            val (snapC, snapR, isFree) = resolveSmartGridDropCell(
                pageItems = pageItems,
                draggedItemId = -1L,
                rawCol = ptrCol,
                rawRow = ptrRow,
                floatCol = floatC,
                floatRow = floatR,
                spanX = 1,
                spanY = 1,
                cols = cols,
                rows = rows,
                isLandscape = isLandscape
            )
            externalHoverMergeItemId = null
            externalHoverCell = snapC to snapR
            externalHoverValid = isFree
            latestOnExternalDropTarget(page.id, snapC, snapR, null)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.size != rootSizePx) rootSizePx = coords.size
            }
            .pointerInput(Unit) {
                var accum = 0f
                detectVerticalDragGestures(
                    onDragStart = { accum = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (activeDrag == null && resizingWidgetId == null) {
                            accum += dragAmount
                            if (latestSwipeUpEnabled && accum < -95f) {
                                accum = 0f
                                latestOnOpenDrawer()
                            } else if (latestSwipeDownEnabled && accum > 110f) {
                                accum = 0f
                                latestOnSwipeDownNotif()
                            }
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .onGloballyPositioned { coords ->
                    columnContentBottomInRoot = coords.boundsInRoot().bottom
                }
        ) {
            Spacer(modifier = Modifier.height(topGridSpacing))

            // Multi-page adaptive Home Grid (strictly bounded above the Dock with symmetric margins)
            val latestUiState by rememberUpdatedState(uiState)
            val latestPages by rememberUpdatedState(pages)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
                    .onGloballyPositioned { coords ->
                        pagerWidthPx = coords.size.width.toFloat()
                        val r = coords.boundsInRoot()
                        if (!r.isEmpty) {
                            val padH = with(density) { 12.dp.toPx() }
                            val padV = with(density) { 4.dp.toPx() }
                            val safeBottom = if (dockBoundsInRoot.height > 0f) {
                                minOf(r.bottom - padV, dockBoundsInRoot.top - padV)
                            } else {
                                r.bottom - padV
                            }
                            gridBoundsInRoot = Rect(
                                left = r.left + padH,
                                top = r.top + padV,
                                right = (r.right - padH).coerceAtLeast(r.left + padH + 1f),
                                bottom = safeBottom.coerceAtLeast(r.top + padV + 1f)
                            )
                        }
                    }
            ) {
                if (pages.isNotEmpty()) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = (pages.size - 1).coerceIn(1, 10),
                        userScrollEnabled = activeDrag == null && resizingWidgetId == null,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val page = pages.getOrNull(pageIndex) ?: return@HorizontalPager
                        val pageItems = uiState.itemsOnPage(page.id, isLandscape)
                        val pageScrollOffsetPages = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction

                        HomePageGridCanvas(
                            items = pageItems,
                            uiState = uiState,
                            isLandscape = isLandscape,
                            cols = cols,
                            rows = rows,
                            widgetHostManager = widgetHostManager,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon,
                            activeDragItemId = activeDrag?.item?.id,
                            resizingWidgetId = if (pageIndex == pagerState.currentPage) resizingWidgetId else null,
                            rootSizePx = rootSizePx,
                            pageScrollOffsetPages = pageScrollOffsetPages,
                            pagerWidthPx = pagerWidthPx,
                            hoverCell = when {
                                pageIndex != pagerState.currentPage -> null
                                externalDrawerDragPointer != null -> externalHoverCell
                                activeDrag != null && !isHoveringDock -> hoverCell
                                else -> null
                            },
                            hoverSpan = if (externalDrawerDragPointer != null) (1 to 1) else hoverSpan,
                            hoverCellValid = if (externalDrawerDragPointer != null) externalHoverValid else hoverCellValid,
                            hoverMergeItemId = if (externalDrawerDragPointer != null) externalHoverMergeItemId else hoverMergeItem?.id,
                            isDragActive = activeDrag != null || resizingWidgetId != null || externalDrawerDragPointer != null,
                            onClockWidgetBoundsChanged = onClockWidgetBoundsChanged,
                            onOpenClockApp = onOpenClockApp,
                            onOpenCalendarApp = onOpenCalendarApp,
                            isClockMaskEditing = isClockMaskEditing,
                            onOpenBluetoothConfig = onOpenBluetoothConfig,
                            desktopItemsAlpha = desktopItemsAlpha,
                            desktopItemsHidden = desktopItemsHidden,
                            onAppClick = { app ->
                                if (desktopItemsHidden) return@HomePageGridCanvas
                                if (resizingWidgetId != null) resizingWidgetId = null else onAppClick(app)
                            },
                            onFolderClick = { folder ->
                                if (desktopItemsHidden) return@HomePageGridCanvas
                                if (resizingWidgetId != null) resizingWidgetId = null else onFolderClick(folder)
                            },
                            onEmptyTap = {
                                if (resizingWidgetId != null) resizingWidgetId = null
                            },
                            onEmptyDoubleTap = {
                                if (resizingWidgetId == null && activeDrag == null) {
                                    onDoubleTapLock()
                                }
                            },
                            onEmptyLongClick = {
                                resizingWidgetId = null
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                showHomeQuickMenu = true
                            },
                            onCommitWidgetBounds = { itemId, c, r, sx, sy ->
                                onUpdateWidgetBounds(itemId, c, r, sx, sy)
                            },
                            onExitWidgetResize = {
                                resizingWidgetId = null
                            },
                            onStartDrag = { item, posInRoot, sizePx, pointerInRoot ->
                                resizingWidgetId = null
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                activeDrag = ActiveHomeDrag(
                                    item = item,
                                    pointerInRoot = pointerInRoot,
                                    initialItemPosInRoot = posInRoot,
                                    itemWidthPx = sizePx.x,
                                    itemHeightPx = sizePx.y
                                )
                            },
                            onDragDelta = { delta ->
                                val cur = activeDrag ?: return@HomePageGridCanvas
                                val newPtr = cur.pointerInRoot + delta
                                activeDrag = cur.copy(
                                    pointerInRoot = newPtr,
                                    dragOffset = cur.dragOffset + delta
                                )

                                // Hit-test dock (apps/folders only) and grid
                                val canDropInDock = cur.item.type == ItemType.APP || cur.item.type == ItemType.FOLDER
                                isHoveringDock = canDropInDock && dockBoundsInRoot.inflate(16f).contains(newPtr)

                                if (!isHoveringDock && gridBoundsInRoot.width > 0f && gridBoundsInRoot.height > 0f) {
                                    val destPage = latestPages.getOrNull(pagerState.currentPage)
                                    val destPageItems = if (destPage != null) {
                                        latestUiState.itemsOnPage(destPage.id, isLandscape)
                                    } else {
                                        pageItems
                                    }
                                    val cellW = gridBoundsInRoot.width / cols
                                    val cellH = gridBoundsInRoot.height / rows
                                    val dragSpanX = (if (isLandscape) cur.item.landscapeSpanX else cur.item.portraitSpanX).coerceIn(1, cols)
                                    val dragSpanY = (if (isLandscape) cur.item.landscapeSpanY else cur.item.portraitSpanY).coerceIn(1, rows)

                                    val ptrCol = floor((newPtr.x - gridBoundsInRoot.left) / cellW).toInt().coerceIn(0, cols - 1)
                                    val ptrRow = floor((newPtr.y - gridBoundsInRoot.top) / cellH).toInt().coerceIn(0, rows - 1)

                                    val mergeTarget = if (cur.item.type == ItemType.APP) {
                                        destPageItems.firstOrNull { candidate ->
                                            candidate.id != cur.item.id &&
                                                (candidate.type == ItemType.APP || candidate.type == ItemType.FOLDER) &&
                                                (if (isLandscape) candidate.landscapeCol else candidate.portraitCol) == ptrCol &&
                                                (if (isLandscape) candidate.landscapeRow else candidate.portraitRow) == ptrRow
                                        }
                                    } else null
                                    hoverMergeItem = mergeTarget

                                    if (mergeTarget != null) {
                                        hoverCell = ptrCol to ptrRow
                                        hoverSpan = 1 to 1
                                        hoverCellValid = true
                                    } else {
                                        val pad4Px = with(density) { 4.dp.toPx() }
                                        val ghostLeft = cur.initialItemPosInRoot.x + cur.dragOffset.x - pad4Px
                                        val ghostTop = cur.initialItemPosInRoot.y + cur.dragOffset.y - pad4Px
                                        val floatC = (ghostLeft + cellW * 0.5f - gridBoundsInRoot.left) / cellW
                                        val floatR = (ghostTop + cellH * 0.5f - gridBoundsInRoot.top) / cellH
                                        val maxC = (cols - dragSpanX).coerceAtLeast(0)
                                        val maxR = (rows - dragSpanY).coerceAtLeast(0)
                                        val rawC = floor(floatC).toInt().coerceIn(0, maxC)
                                        val rawR = floor(floatR).toInt().coerceIn(0, maxR)

                                        val (snapC, snapR, isFree) = if (cur.item.sendToBack) {
                                            Triple(rawC, rawR, true)
                                        } else {
                                            resolveSmartGridDropCell(
                                                pageItems = destPageItems,
                                                draggedItemId = cur.item.id,
                                                rawCol = rawC,
                                                rawRow = rawR,
                                                floatCol = floatC,
                                                floatRow = floatR,
                                                spanX = dragSpanX,
                                                spanY = dragSpanY,
                                                cols = cols,
                                                rows = rows,
                                                isLandscape = isLandscape
                                            )
                                        }
                                        hoverCell = snapC to snapR
                                        hoverSpan = dragSpanX to dragSpanY
                                        hoverCellValid = isFree
                                    }

                                    val now = System.currentTimeMillis()
                                    if (!pagerState.isScrollInProgress && now - lastPageFlipTime > 520L) {
                                        val edgePx = with(density) { 28.dp.toPx() }
                                        if (newPtr.x < gridBoundsInRoot.left + edgePx && pagerState.currentPage > 0) {
                                            lastPageFlipTime = now
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                        } else if (newPtr.x > gridBoundsInRoot.right - edgePx && pagerState.currentPage < latestPages.lastIndex) {
                                            lastPageFlipTime = now
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                        }
                                    }
                                } else {
                                    hoverCell = null
                                    hoverSpan = 1 to 1
                                    hoverCellValid = true
                                    hoverMergeItem = null
                                }
                            },
                            onDragEnd = {
                                val cur = activeDrag ?: return@HomePageGridCanvas
                                val destPage = latestPages.getOrNull(pagerState.currentPage)
                                val movedDist = cur.dragOffset.getDistance()
                                when {
                                    movedDist < 24f && ItemType.isAnyWidget(cur.item.type) -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val anchor = Rect(
                                            left = cur.initialItemPosInRoot.x,
                                            top = cur.initialItemPosInRoot.y,
                                            right = cur.initialItemPosInRoot.x + cur.itemWidthPx,
                                            bottom = cur.initialItemPosInRoot.y + cur.itemHeightPx
                                        )
                                        onShowFloatingWidgetMenu(cur.item, anchor)
                                    }
                                    movedDist < 24f && cur.item.type == ItemType.FOLDER -> {
                                        uiState.folders.firstOrNull { it.id == cur.item.folderId }?.let(onEditFolder)
                                    }
                                    movedDist < 24f && cur.item.type == ItemType.APP -> {
                                        val app = uiState.resolveApp(cur.item.packageName)
                                        if (app != null) {
                                            val anchor = Rect(
                                                left = cur.initialItemPosInRoot.x,
                                                top = cur.initialItemPosInRoot.y,
                                                right = cur.initialItemPosInRoot.x + cur.itemWidthPx,
                                                bottom = cur.initialItemPosInRoot.y + cur.itemHeightPx
                                            )
                                            onShowFloatingAppMenu(cur.item, app, anchor, false)
                                        }
                                    }
                                    isHoveringDock -> onMoveItemToDock(cur.item.id, null)
                                    hoverMergeItem != null && cur.item.type == ItemType.APP -> {
                                        onMergeIntoFolder(cur.item.id, hoverMergeItem!!.id)
                                    }
                                    hoverCell != null && destPage != null -> {
                                        onMoveItemToGrid(cur.item.id, destPage.id, hoverCell!!.first, hoverCell!!.second)
                                    }
                                }
                                activeDrag = null
                                hoverCell = null
                                hoverSpan = 1 to 1
                                hoverCellValid = true
                                hoverMergeItem = null
                                isHoveringDock = false
                            },
                            onDragCancel = {
                                activeDrag = null
                                hoverCell = null
                                hoverSpan = 1 to 1
                                hoverCellValid = true
                                hoverMergeItem = null
                                isHoveringDock = false
                            }
                        )
                    }
                }
            }

            // Discrete page indicator (hideable in Settings; tap to reveal '+' button on the right!)
            if (!uiState.settings.hidePageIndicator) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = if (isLandscape) 4.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ext.elevatedSurface.copy(alpha = 0.72f))
                            .border(0.75.dp, ext.border.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
                            .clickable { showAddPageButton = !showAddPageButton }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("home_page_indicator"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pages.forEachIndexed { idx, _ ->
                            val active = idx == pagerState.currentPage
                            val width by animateDpAsState(
                                targetValue = if (active) 18.dp else 6.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "pageDotW"
                            )
                            val color by animateColorAsState(
                                targetValue = if (active) MaterialTheme.colorScheme.primary else ext.mutedText.copy(alpha = 0.35f),
                                label = "pageDotColor"
                            )
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showAddPageButton,
                        enter = expandHorizontally(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(32.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
                                    .clip(CircleShape)
                                    .clickable {
                                        onQuickAddPage()
                                        showAddPageButton = false
                                    }
                                    .testTag("home_quick_add_page")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = tr("Añadir nueva página", "Add new page"),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(dockReservedBottom))
        }

        // Dynamic Dock (ALWAYS anchored at bottom in portrait AND landscape; long-press empty area -> Settings!)
        DynamicDock(
            dockItems = dockItems,
            folders = uiState.folders,
            settings = uiState.settings,
            isLandscape = isLandscape,
            isDragHovering = isHoveringDock || externalDrawerDragOverDock,
            showNewSlotIndicator = isHoveringDock || externalDrawerDragOverDock,
            resolveApp = uiState::resolveApp,
            effectiveShape = { pkg -> uiState.effectiveShape(pkg, IconZone.DOCK) },
            appsInFolder = uiState::appsInFolder,
            loadIcon = loadIcon,
            onAppClick = onAppClick,
            onAppLongClick = { item, app, bounds ->
                onShowFloatingAppMenu(item, app, bounds, true)
            },
            onFolderClick = onFolderClick,
            onFolderLongClick = { _, folder -> onEditFolder(folder) },
            onDockBoundsChanged = { rect ->
                dockBoundsInRoot = rect
                onDockBoundsChanged(rect)
            },
            onOpenDrawerClick = onOpenDrawer,
            onEmptyLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenSettings()
            },
            onEmptyDoubleTap = {
                val enabled = if (isLandscape) {
                    uiState.settings.dockDoubleTapHideDesktopLandscape
                } else {
                    uiState.settings.dockDoubleTapHideDesktop
                }
                if (enabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (isLandscape) {
                        desktopItemsHiddenLandscape = !desktopItemsHiddenLandscape
                    } else {
                        desktopItemsHiddenPortrait = !desktopItemsHiddenPortrait
                    }
                }
            },
            notificationCounts = uiState.notificationCounts,
            modifier = Modifier.align(Alignment.BottomCenter),
            getCachedIcon = getCachedIcon,
            onSeparatorFolderLongClick = onEditFolder,
            onReorderDockItem = onReorderDockItem
        )

        // Floating Drag Ghost rendered above everything in root coords
        activeDrag?.let { drag ->
            val ghostX = (drag.initialItemPosInRoot.x + drag.dragOffset.x).roundToInt()
            val ghostY = (drag.initialItemPosInRoot.y + drag.dragOffset.y).roundToInt()
            val wDp = with(density) { drag.itemWidthPx.toDp() }
            val hDp = with(density) { drag.itemHeightPx.toDp() }

            Box(
                modifier = Modifier
                    .zIndex(99f)
                    .offset { IntOffset(ghostX, ghostY) }
                    .size(width = wDp, height = hDp)
                    .scale(1.08f),
                contentAlignment = Alignment.Center
            ) {
                when (drag.item.type) {
                    ItemType.APP -> uiState.resolveApp(drag.item.packageName)?.let { app ->
                        AppIconTile(
                            app = app,
                            shapeType = uiState.effectiveShape(app.packageName, IconZone.HOME),
                            iconPackKey = uiState.settings.iconPackPackage,
                            iconSize = uiState.settings.effectiveIconSizeHome().dp,
                            showLabel = false,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon
                        )
                    }
                    ItemType.FOLDER -> uiState.folders.firstOrNull { it.id == drag.item.folderId }?.let { folder ->
                        FolderIconTile(
                            folder = folder,
                            apps = uiState.appsInFolder(folder.id),
                            iconShape = uiState.settings.effectiveShapeHome(),
                            iconPackKey = uiState.settings.iconPackPackage,
                            iconSize = uiState.settings.effectiveIconSizeHome().dp,
                            showLabel = false,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon
                        )
                    }
                    ItemType.WIDGET_CLOCK_DEPTH -> DepthClockWidget(
                        settings = uiState.settings,
                        isLandscape = isLandscape,
                        rootSizePx = rootSizePx,
                        modifier = Modifier.fillMaxSize()
                    )
                    ItemType.WIDGET_BLUETOOTH -> BluetoothBatteryWidget(
                        bluetoothState = uiState.bluetoothState,
                        overrides = uiState.bluetoothOverrides,
                        settings = uiState.settings,
                        isLandscape = isLandscape,
                        modifier = Modifier.fillMaxSize()
                    )
                    ItemType.WIDGET_MUSIC_WIDE,
                    ItemType.WIDGET_MUSIC_SHELF,
                    ItemType.WIDGET_MUSIC_SLIM,
                    ItemType.WIDGET_MUSIC_SQUARE,
                    ItemType.WIDGET_MUSIC_COVER,
                    ItemType.WIDGET_MUSIC_CONTROLS,
                    ItemType.WIDGET_MUSIC_INFO,
                    ItemType.WIDGET_MUSIC_TRANSPARENT -> MusicWidgetCard(
                        mediaState = uiState.mediaState,
                        widgetType = drag.item.type,
                        settings = uiState.settings,
                        isLandscape = isLandscape,
                        widgetItemId = drag.item.id,
                        modifier = Modifier.fillMaxSize()
                    )
                    ItemType.WIDGET_SYSTEM -> Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Floating 4-action Home Screen quick menu triggered by long-pressing empty HS space
        AnimatedVisibility(
            visible = showHomeQuickMenu,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(95f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showHomeQuickMenu = false }
                    )
            )
        }

        AnimatedVisibility(
            visible = showHomeQuickMenu,
            enter = fadeIn(tween(160)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 480f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = dockReservedBottom + 16.dp
                )
                .zIndex(96f)
        ) {
            val isCurrentDefault = currentPage != null &&
                currentPage.id == (pages.getOrNull(defaultPageIndex)?.id ?: currentPage.id)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ext.elevatedSurface.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .border(1.dp, ext.border, RoundedCornerShape(24.dp))
                    .testTag("home_quick_menu")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    HomeQuickMenuAction(
                        icon = Icons.Rounded.Settings,
                        label = tr("Ajustes", "Settings"),
                        highlighted = false,
                        testTag = "hs_menu_settings",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showHomeQuickMenu = false
                            onOpenSettings()
                        }
                    )
                    HomeQuickMenuAction(
                        icon = if (isCurrentDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        label = if (isCurrentDefault) {
                            tr("Predeter-\nminada", "Default\nhome")
                        } else {
                            tr("Usar por\ndefecto", "Set as\ndefault")
                        },
                        highlighted = isCurrentDefault,
                        testTag = "hs_menu_set_default",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            currentPage?.let { onSetDefaultHomePage(it) }
                            showHomeQuickMenu = false
                        }
                    )
                    HomeQuickMenuAction(
                        icon = Icons.Rounded.AddToPhotos,
                        label = tr("Nueva\npantalla", "New\nscreen"),
                        highlighted = false,
                        testTag = "hs_menu_add_page",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showHomeQuickMenu = false
                            onQuickAddPage()
                        }
                    )
                    HomeQuickMenuAction(
                        icon = Icons.Rounded.Widgets,
                        label = tr("Añadir\nwidget", "Add\nwidget"),
                        highlighted = false,
                        testTag = "hs_menu_add_widget",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showHomeQuickMenu = false
                            onOpenWidgets()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeQuickMenuAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    val badgeBg = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val iconTint = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(
                    width = if (highlighted) 1.dp else 0.75.dp,
                    color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else ext.border.copy(alpha = 0.7f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace('\n', ' '),
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomePageGridCanvas(
    items: List<HomeItemEntity>,
    uiState: SeedbedUiState,
    isLandscape: Boolean,
    cols: Int,
    rows: Int,
    widgetHostManager: SeedbedWidgetHostManager,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    getCachedIcon: (String, String?) -> ImageBitmap?,
    activeDragItemId: Long?,
    resizingWidgetId: Long?,
    rootSizePx: IntSize,
    pageScrollOffsetPages: Float,
    pagerWidthPx: Float,
    hoverCell: Pair<Int, Int>?,
    hoverSpan: Pair<Int, Int>,
    hoverCellValid: Boolean,
    hoverMergeItemId: Long?,
    isDragActive: Boolean,
    onClockWidgetBoundsChanged: (Rect, IntSize) -> Unit,
    onOpenClockApp: () -> Unit,
    onOpenCalendarApp: () -> Unit,
    isClockMaskEditing: Boolean,
    onOpenBluetoothConfig: () -> Unit,
    desktopItemsAlpha: Float = 1f,
    desktopItemsHidden: Boolean = false,
    onAppClick: (ResolvedApp) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onEmptyTap: () -> Unit,
    onEmptyDoubleTap: () -> Unit,
    onEmptyLongClick: () -> Unit,
    onCommitWidgetBounds: (Long, Int, Int, Int, Int) -> Unit,
    onExitWidgetResize: () -> Unit,
    onStartDrag: (HomeItemEntity, Offset, Offset, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    val primary = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current
    val latestOnStartDrag by rememberUpdatedState(onStartDrag)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    // Crisp label ink + shadow so Home Screen app & folder names stay readable on ANY wallpaper
    val effectiveWallpaperMode = uiState.settings.effectiveWallpaperMode(isLandscape)
    val effectiveWallpaperTone = uiState.settings.effectiveWallpaperTone(isLandscape)
    val effectiveWallpaperDim = uiState.settings.effectiveSystemWallpaperDim(isLandscape)
    val isPhotoWallpaper = true
    val homeLabelColor: Color = Color.White
    val homeLabelShadow: Shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 1.5f), blurRadius = 6f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        val cellWidth = maxWidth / cols
        val cellHeight = maxHeight / rows
        val density = LocalDensity.current
        val emptyInteractionSource = remember { MutableInteractionSource() }
        var clockBoundsByItemId by remember { mutableStateOf<Map<Long, Rect>>(emptyMap()) }

        // Background-only touch target so long-pressing/double-tapping widgets/apps/folders never triggers Settings/Lock
        Box(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    interactionSource = emptyInteractionSource,
                    indication = null,
                    onClick = onEmptyTap,
                    onDoubleClick = {
                        if (activeDragItemId == null && resizingWidgetId == null) {
                            onEmptyDoubleTap()
                        }
                    },
                    onLongClick = {
                        if (activeDragItemId == null && resizingWidgetId == null) {
                            onEmptyLongClick()
                        }
                    }
                )
        )

        val occupiedMask = remember(items, activeDragItemId, resizingWidgetId, cols, rows, isLandscape) {
            buildPageOccupancyGrid(
                pageItems = items,
                ignoreItemId = activeDragItemId ?: resizingWidgetId ?: -1L,
                cols = cols,
                rows = rows,
                isLandscape = isLandscape
            )
        }

        AnimatedVisibility(visible = isDragActive, enter = fadeIn(), exit = fadeOut()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width / cols
                val ch = size.height / rows
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val isOcc = occupiedMask[r][c]
                        drawRoundRect(
                            color = if (isOcc) ext.border.copy(alpha = 0.16f) else ext.border.copy(alpha = 0.34f),
                            topLeft = Offset(c * cw + 4f, r * ch + 4f),
                            size = androidx.compose.ui.geometry.Size(cw - 8f, ch - 8f),
                            cornerRadius = CornerRadius(24f, 24f),
                            style = if (isOcc) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = 1.5f, pathEffect = dash)
                        )
                    }
                }
                if (hoverCell != null) {
                    val hc = hoverCell.first.coerceIn(0, (cols - 1).coerceAtLeast(0))
                    val hr = hoverCell.second.coerceIn(0, (rows - 1).coerceAtLeast(0))
                    val hsx = hoverSpan.first.coerceIn(1, (cols - hc).coerceAtLeast(1))
                    val hsy = hoverSpan.second.coerceIn(1, (rows - hr).coerceAtLeast(1))
                    val footColor = if (hoverCellValid) primary else Color(0xFFD97706)
                    drawRoundRect(
                        color = footColor.copy(alpha = 0.22f),
                        topLeft = Offset(hc * cw + 4f, hr * ch + 4f),
                        size = androidx.compose.ui.geometry.Size(hsx * cw - 8f, hsy * ch - 8f),
                        cornerRadius = CornerRadius(26f, 26f)
                    )
                    drawRoundRect(
                        color = footColor.copy(alpha = 0.85f),
                        topLeft = Offset(hc * cw + 4f, hr * ch + 4f),
                        size = androidx.compose.ui.geometry.Size(hsx * cw - 8f, hsy * ch - 8f),
                        cornerRadius = CornerRadius(26f, 26f),
                        style = Stroke(width = 3f)
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = homeLabelColor.copy(alpha = 0.65f),
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Página vacía · Desliza arriba para abrir apps",
                    style = MaterialTheme.typography.bodySmall.copy(shadow = homeLabelShadow),
                    color = homeLabelColor.copy(alpha = 0.85f)
                )
            }
        }

        val orderedItems = remember(items) {
            items.sortedWith(compareBy<HomeItemEntity> { if (it.sendToBack) 0 else 1 }.thenBy { it.id })
        }

        orderedItems.forEach { item ->
            androidx.compose.runtime.key(item.id) {
                val spanX = (if (isLandscape) item.landscapeSpanX else item.portraitSpanX).coerceIn(1, cols.coerceAtLeast(1))
                val spanY = (if (isLandscape) item.landscapeSpanY else item.portraitSpanY).coerceIn(1, rows.coerceAtLeast(1))
                val col = (if (isLandscape) item.landscapeCol else item.portraitCol).coerceIn(0, (cols - spanX).coerceAtLeast(0))
                val row = (if (isLandscape) item.landscapeRow else item.portraitRow).coerceIn(0, (rows - spanY).coerceAtLeast(0))

            val xOffset by animateDpAsState(
                targetValue = cellWidth * col,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                label = "itemX_${item.id}"
            )
            val yOffset by animateDpAsState(
                targetValue = cellHeight * row,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                label = "itemY_${item.id}"
            )

            val isBeingDragged = activeDragItemId == item.id
            val isMergeTarget = hoverMergeItemId == item.id
            var itemPosInRoot by remember(item.id) { mutableStateOf(Offset.Zero) }
            var itemSizePx by remember(item.id) { mutableStateOf(Offset.Zero) }

            val itemWidthDp = cellWidth * spanX
            val itemHeightDp = cellHeight * spanY
            val isWidget = ItemType.isAnyWidget(item.type)
            val isTightCell = cellHeight < 74.dp
            val itemPadV = if (isWidget || !isTightCell) 4.dp else 2.dp
            val tilePadV = if (isTightCell) 1.dp else 2.dp
            val labelSpacerDp = if (isTightCell) 3.dp else 5.dp
            val labelReserveDp = if (uiState.settings.showLabelsHome) {
                with(density) { MaterialTheme.typography.bodySmall.lineHeight.toDp() } *
                    (if (uiState.settings.doubleLineLabels) 2 else 1) + labelSpacerDp + 2.dp
            } else {
                0.dp
            }
            val effectiveIconSize = minOf(
                uiState.settings.effectiveIconSizeHome().dp,
                (cellHeight - itemPadV * 2 - tilePadV * 2 - labelReserveDp).coerceAtLeast(20.dp)
            )
            val maxLabelWidth = (cellWidth - 6.dp).coerceAtLeast(effectiveIconSize + 16.dp)
            val latestItem by rememberUpdatedState(item)
            val isClockItem = item.type == ItemType.WIDGET_CLOCK_DEPTH
            val isItemInteractable = !desktopItemsHidden || isClockItem

            Box(
                modifier = Modifier
                    .zIndex(if (item.sendToBack) 0f else 1f)
                    .offset(x = xOffset, y = yOffset)
                    .size(width = itemWidthDp, height = itemHeightDp)
                    .graphicsLayer {
                        if (isClockItem && !isBeingDragged && resizingWidgetId != item.id && pagerWidthPx > 0f) {
                            translationX = pageScrollOffsetPages * pagerWidthPx
                            alpha = (1f - kotlin.math.abs(pageScrollOffsetPages) * 2.3f).coerceIn(0f, 1f)
                        } else if (!isClockItem) {
                            alpha = desktopItemsAlpha
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = itemPadV)
                    .scale(if (isMergeTarget) 1.12f else 1f)
                    .onGloballyPositioned { coords ->
                        itemPosInRoot = coords.positionInRoot()
                        itemSizePx = Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
                    }
                    .then(
                        if (isItemInteractable) {
                            Modifier.pointerInput(item.id, isLandscape) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startOffset ->
                                        latestOnStartDrag(
                                            latestItem,
                                            itemPosInRoot,
                                            itemSizePx,
                                            itemPosInRoot + startOffset
                                        )
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        latestOnDragDelta(dragAmount)
                                    },
                                    onDragEnd = { latestOnDragEnd() },
                                    onDragCancel = { latestOnDragCancel() }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (isMergeTarget) {
                            Modifier.border(2.dp, primary, RoundedCornerShape(18.dp))
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!isBeingDragged && (isItemInteractable || desktopItemsAlpha > 0.02f)) {
                    when (item.type) {
                        ItemType.APP -> {
                            val app = uiState.resolveApp(item.packageName)
                            if (app != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = isItemInteractable) { onAppClick(app) }
                                        .testTag("home_app_${app.packageName}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppIconTile(
                                        app = app,
                                        shapeType = uiState.effectiveShape(app.packageName, IconZone.HOME),
                                        iconPackKey = uiState.settings.iconPackPackage,
                                        iconSize = effectiveIconSize,
                                        showLabel = uiState.settings.showLabelsHome,
                                        loadIcon = loadIcon,
                                        textColor = homeLabelColor,
                                        labelShadow = homeLabelShadow,
                                        getCachedIcon = getCachedIcon,
                                        maxLabelWidth = maxLabelWidth,
                                        labelSpacerHeight = labelSpacerDp,
                                        tileVerticalPadding = tilePadV,
                                        labelMaxLines = if (uiState.settings.doubleLineLabels) 2 else 1,
                                        badgeCount = uiState.badgeCountFor(app.packageName),
                                        badgeStyle = rememberNotificationBadgeStyle(uiState.settings)
                                    )
                                }
                            }
                        }

                        ItemType.FOLDER -> {
                            val folder = uiState.folders.firstOrNull { it.id == item.folderId }
                            if (folder != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = isItemInteractable) { onFolderClick(folder) }
                                        .testTag("home_folder_${folder.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FolderIconTile(
                                        folder = folder,
                                        apps = uiState.appsInFolder(folder.id),
                                        iconShape = uiState.settings.effectiveShapeHome(),
                                        iconPackKey = uiState.settings.iconPackPackage,
                                        iconSize = effectiveIconSize,
                                        showLabel = uiState.settings.showLabelsHome,
                                        loadIcon = loadIcon,
                                        textColor = homeLabelColor,
                                        labelShadow = homeLabelShadow,
                                        getCachedIcon = getCachedIcon,
                                        maxLabelWidth = maxLabelWidth,
                                        labelSpacerHeight = labelSpacerDp,
                                        tileVerticalPadding = tilePadV,
                                        labelMaxLines = if (uiState.settings.doubleLineLabels) 2 else 1,
                                        badgeCount = uiState.badgeCountForFolder(folder.id),
                                        badgeStyle = rememberNotificationBadgeStyle(uiState.settings)
                                    )
                                }
                            }
                        }

                        ItemType.WIDGET_CLOCK_DEPTH -> {
                            DepthClockWidget(
                                settings = uiState.settings,
                                isLandscape = isLandscape,
                                rootSizePx = rootSizePx,
                                onBoundsChanged = { bounds ->
                                    if (kotlin.math.abs(pageScrollOffsetPages) < 0.01f && clockBoundsByItemId[item.id] != bounds) {
                                        clockBoundsByItemId = clockBoundsByItemId + (item.id to bounds)
                                        onClockWidgetBoundsChanged(bounds, rootSizePx)
                                    }
                                },
                                onDateClick = {
                                    if (resizingWidgetId != null) {
                                        onExitWidgetResize()
                                    } else {
                                        onOpenCalendarApp()
                                    }
                                },
                                onTimeClick = {
                                    if (resizingWidgetId != null) {
                                        onExitWidgetResize()
                                    } else {
                                        onOpenClockApp()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (isClockMaskEditing) 0f else 1f)
                                    .testTag("home_widget_clock_depth")
                            )
                        }

                        ItemType.WIDGET_BLUETOOTH -> {
                            BluetoothBatteryWidget(
                                bluetoothState = uiState.bluetoothState,
                                overrides = uiState.bluetoothOverrides,
                                settings = uiState.settings,
                                isLandscape = isLandscape,
                                onClick = if (isItemInteractable) {
                                    {
                                        if (resizingWidgetId != null) onExitWidgetResize() else onOpenBluetoothConfig()
                                    }
                                } else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("home_widget_bluetooth")
                            )
                        }

                        ItemType.WIDGET_MUSIC_WIDE,
                        ItemType.WIDGET_MUSIC_SHELF,
                        ItemType.WIDGET_MUSIC_SLIM,
                        ItemType.WIDGET_MUSIC_SQUARE,
                        ItemType.WIDGET_MUSIC_COVER,
                        ItemType.WIDGET_MUSIC_CONTROLS,
                        ItemType.WIDGET_MUSIC_INFO,
                        ItemType.WIDGET_MUSIC_TRANSPARENT -> {
                            if (isItemInteractable) {
                                MusicWidgetCard(
                                    mediaState = uiState.mediaState,
                                    widgetType = item.type,
                                    settings = uiState.settings,
                                    isLandscape = isLandscape,
                                    widgetItemId = item.id,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        ItemType.WIDGET_SYSTEM -> {
                            val widgetId = item.appWidgetId
                            if (widgetId != null && isItemInteractable) {
                                SystemWidgetView(
                                    appWidgetId = widgetId,
                                    widgetHostManager = widgetHostManager,
                                    settings = uiState.settings,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        // Interactive Corner-Handle Resize Overlay when a widget is long-pressed
        val resizingItem = resizingWidgetId?.let { id ->
            items.firstOrNull { it.id == id && ItemType.isAnyWidget(it.type) }
        }
        if (resizingItem != null) {
            val density = LocalDensity.current
            val cellWidthPx = with(density) { cellWidth.toPx() }
            val cellHeightPx = with(density) { cellHeight.toPx() }
            if (cellWidthPx <= 1f || cellHeightPx <= 1f) return@BoxWithConstraints

            val baseSpanX = (if (isLandscape) resizingItem.landscapeSpanX else resizingItem.portraitSpanX).coerceIn(1, cols.coerceAtLeast(1))
            val baseSpanY = (if (isLandscape) resizingItem.landscapeSpanY else resizingItem.portraitSpanY).coerceIn(1, rows.coerceAtLeast(1))
            val baseCol = (if (isLandscape) resizingItem.landscapeCol else resizingItem.portraitCol).coerceIn(0, (cols - baseSpanX).coerceAtLeast(0))
            val baseRow = (if (isLandscape) resizingItem.landscapeRow else resizingItem.portraitRow).coerceIn(0, (rows - baseSpanY).coerceAtLeast(0))

            val minSpan = remember(resizingItem.id, resizingItem.type, baseSpanX, baseSpanY, cols, rows, density.density) {
                computeWidgetMinSpan(
                    itemType = resizingItem.type,
                    appWidgetId = resizingItem.appWidgetId,
                    currentSpanX = baseSpanX,
                    currentSpanY = baseSpanY,
                    maxCols = cols,
                    maxRows = rows,
                    widgetHostManager = widgetHostManager,
                    density = density.density
                )
            }
            val minSpanX = minSpan.minSpanX.coerceIn(1, cols.coerceAtLeast(1))
            val minSpanY = minSpan.minSpanY.coerceIn(1, rows.coerceAtLeast(1))

            var dragLeftDelta by remember(resizingItem.id, baseCol, baseSpanX) { mutableStateOf(0f) }
            var dragTopDelta by remember(resizingItem.id, baseRow, baseSpanY) { mutableStateOf(0f) }
            var dragRightDelta by remember(resizingItem.id, baseCol, baseSpanX) { mutableStateOf(0f) }
            var dragBottomDelta by remember(resizingItem.id, baseRow, baseSpanY) { mutableStateOf(0f) }

            val gridWPx = cellWidthPx * cols
            val gridHPx = cellHeightPx * rows

            val minW = (minSpanX * cellWidthPx).coerceAtMost(gridWPx)
            val minH = (minSpanY * cellHeightPx).coerceAtMost(gridHPx)

            val maxLeft = ((baseCol + baseSpanX) * cellWidthPx - minW).coerceIn(0f, (gridWPx - minW).coerceAtLeast(0f))
            val rawLeft = if (minSpan.canResizeHorizontal) {
                (baseCol * cellWidthPx + dragLeftDelta).coerceIn(0f, maxLeft)
            } else {
                (baseCol * cellWidthPx).coerceIn(0f, maxLeft)
            }
            val minRight = (rawLeft + minW).coerceAtMost(gridWPx)
            val rawRight = if (minSpan.canResizeHorizontal) {
                ((baseCol + baseSpanX) * cellWidthPx + dragRightDelta).coerceIn(minRight, gridWPx.coerceAtLeast(minRight))
            } else {
                ((baseCol + baseSpanX) * cellWidthPx).coerceIn(minRight, gridWPx.coerceAtLeast(minRight))
            }

            val maxTop = ((baseRow + baseSpanY) * cellHeightPx - minH).coerceIn(0f, (gridHPx - minH).coerceAtLeast(0f))
            val rawTop = if (minSpan.canResizeVertical) {
                (baseRow * cellHeightPx + dragTopDelta).coerceIn(0f, maxTop)
            } else {
                (baseRow * cellHeightPx).coerceIn(0f, maxTop)
            }
            val minBottom = (rawTop + minH).coerceAtMost(gridHPx)
            val rawBottom = if (minSpan.canResizeVertical) {
                ((baseRow + baseSpanY) * cellHeightPx + dragBottomDelta).coerceIn(minBottom, gridHPx.coerceAtLeast(minBottom))
            } else {
                ((baseRow + baseSpanY) * cellHeightPx).coerceIn(minBottom, gridHPx.coerceAtLeast(minBottom))
            }

            val maxCol = (cols - minSpanX).coerceAtLeast(0)
            val maxRow = (rows - minSpanY).coerceAtLeast(0)
            val previewCol = (rawLeft / cellWidthPx).roundToInt().coerceIn(0, maxCol)
            val previewRow = (rawTop / cellHeightPx).roundToInt().coerceIn(0, maxRow)
            val minRightCol = (previewCol + minSpanX).coerceAtMost(cols)
            val minBottomRow = (previewRow + minSpanY).coerceAtMost(rows)
            val previewRightCol = (rawRight / cellWidthPx).roundToInt().coerceIn(minRightCol, cols.coerceAtLeast(minRightCol))
            val previewBottomRow = (rawBottom / cellHeightPx).roundToInt().coerceIn(minBottomRow, rows.coerceAtLeast(minBottomRow))
            val previewSpanX = (previewRightCol - previewCol).coerceIn(minSpanX.coerceAtMost(cols), cols.coerceAtLeast(1))
            val previewSpanY = (previewBottomRow - previewRow).coerceIn(minSpanY.coerceAtMost(rows), rows.coerceAtLeast(1))

            val resizeTargetFree = isCellBlockFree(
                occupiedMask,
                previewCol,
                previewRow,
                previewSpanX,
                previewSpanY
            )
            val resizeAccent = if (resizeTargetFree) primary else Color(0xFFD97706)

            val commitBounds: () -> Unit = {
                val unchanged = previewCol == baseCol && previewRow == baseRow &&
                    previewSpanX == baseSpanX && previewSpanY == baseSpanY
                if (!unchanged && previewSpanX >= minSpanX && previewSpanY >= minSpanY) {
                    onCommitWidgetBounds(resizingItem.id, previewCol, previewRow, previewSpanX, previewSpanY)
                }
                dragLeftDelta = 0f
                dragTopDelta = 0f
                dragRightDelta = 0f
                dragBottomDelta = 0f
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val latestCommitBounds by rememberUpdatedState(commitBounds)

            val frameLeftDp = with(density) { rawLeft.toDp() }
            val frameTopDp = with(density) { rawTop.toDp() }
            val frameWDp = with(density) { (rawRight - rawLeft).coerceAtLeast(1f).toDp() }
            val frameHDp = with(density) { (rawBottom - rawTop).coerceAtLeast(1f).toDp() }

            // Highlighted snapped target cells
            Box(
                modifier = Modifier
                    .zIndex(18f)
                    .offset(x = cellWidth * previewCol, y = cellHeight * previewRow)
                    .size(width = cellWidth * previewSpanX, height = cellHeight * previewSpanY)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(resizeAccent.copy(alpha = 0.16f))
            )

            // Crisp live resizing frame + 4 draggable corner handles
            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .offset(x = frameLeftDp, y = frameTopDp)
                    .size(width = frameWDp, height = frameHDp)
                    .padding(2.dp)
                    .border(2.dp, resizeAccent, RoundedCornerShape(24.dp))
            ) {
                val handleTouchSize = 48.dp
                val halfHandle = 24.dp
                // Top-Start corner handle
                ResizeCornerHandle(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = -halfHandle, y = -halfHandle)
                        .size(handleTouchSize)
                        .pointerInput(resizingItem.id, baseCol, baseRow, baseSpanX, baseSpanY) {
                            detectDragGestures(
                                onDragEnd = { latestCommitBounds() },
                                onDragCancel = { latestCommitBounds() }
                            ) { change, delta ->
                                change.consume()
                                dragLeftDelta += delta.x
                                dragTopDelta += delta.y
                            }
                        }
                        .testTag("widget_resize_handle_tl")
                )
                // Top-End corner handle
                ResizeCornerHandle(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = halfHandle, y = -halfHandle)
                        .size(handleTouchSize)
                        .pointerInput(resizingItem.id, baseCol, baseRow, baseSpanX, baseSpanY) {
                            detectDragGestures(
                                onDragEnd = { latestCommitBounds() },
                                onDragCancel = { latestCommitBounds() }
                            ) { change, delta ->
                                change.consume()
                                dragRightDelta += delta.x
                                dragTopDelta += delta.y
                            }
                        }
                        .testTag("widget_resize_handle_tr")
                )
                // Bottom-Start corner handle
                ResizeCornerHandle(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = -halfHandle, y = halfHandle)
                        .size(handleTouchSize)
                        .pointerInput(resizingItem.id, baseCol, baseRow, baseSpanX, baseSpanY) {
                            detectDragGestures(
                                onDragEnd = { latestCommitBounds() },
                                onDragCancel = { latestCommitBounds() }
                            ) { change, delta ->
                                change.consume()
                                dragLeftDelta += delta.x
                                dragBottomDelta += delta.y
                            }
                        }
                        .testTag("widget_resize_handle_bl")
                )
                // Bottom-End corner handle
                ResizeCornerHandle(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = halfHandle, y = halfHandle)
                        .size(handleTouchSize)
                        .pointerInput(resizingItem.id, baseCol, baseRow, baseSpanX, baseSpanY) {
                            detectDragGestures(
                                onDragEnd = { latestCommitBounds() },
                                onDragCancel = { latestCommitBounds() }
                            ) { change, delta ->
                                change.consume()
                                dragRightDelta += delta.x
                                dragBottomDelta += delta.y
                            }
                        }
                        .testTag("widget_resize_handle_br")
                )
            }

            // Compact Done pill right below (or above if near bottom) the resizing widget
            val placeAbove = (previewRow + previewSpanY) >= rows && previewRow > 0
            val toolbarTopDp = if (placeAbove) {
                (frameTopDp - 54.dp).coerceAtLeast(4.dp)
            } else {
                (frameTopDp + frameHDp + 8.dp).coerceAtMost(maxHeight - 52.dp)
            }
            val pillHalfWidth = 76.dp.coerceAtMost((maxWidth / 2f - 4.dp).coerceAtLeast(60.dp))
            val toolbarCenterX = (frameLeftDp + frameWDp / 2f).coerceIn(
                pillHalfWidth,
                (maxWidth - pillHalfWidth).coerceAtLeast(pillHalfWidth)
            )

            Box(
                modifier = Modifier
                    .zIndex(25f)
                    .offset(x = (toolbarCenterX - pillHalfWidth).coerceAtLeast(0.dp), y = toolbarTopDp)
                    .width(pillHalfWidth * 2),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ext.elevatedSurface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, ext.border, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onExitWidgetResize)
                        .testTag("widget_resize_done_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${previewSpanX}×${previewSpanY}",
                            style = MaterialTheme.typography.labelLarge,
                            color = primary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = tr("Listo", "Done"),
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("Listo", "Done"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResizeCornerHandle(
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(surface)
                .border(2.5.dp, primary, CircleShape)
        )
    }
}

private fun buildPageOccupancyGrid(
    pageItems: List<HomeItemEntity>,
    ignoreItemId: Long,
    cols: Int,
    rows: Int,
    isLandscape: Boolean
): Array<BooleanArray> {
    val grid = Array(rows.coerceAtLeast(1)) { BooleanArray(cols.coerceAtLeast(1)) }
    for (item in pageItems) {
        if (item.id == ignoreItemId || item.sendToBack) continue
        val sx = (if (isLandscape) item.landscapeSpanX else item.portraitSpanX).coerceIn(1, cols.coerceAtLeast(1))
        val sy = (if (isLandscape) item.landscapeSpanY else item.portraitSpanY).coerceIn(1, rows.coerceAtLeast(1))
        val c = (if (isLandscape) item.landscapeCol else item.portraitCol).coerceIn(0, (cols - sx).coerceAtLeast(0))
        val r = (if (isLandscape) item.landscapeRow else item.portraitRow).coerceIn(0, (rows - sy).coerceAtLeast(0))
        for (rr in r until (r + sy).coerceAtMost(rows)) {
            for (cc in c until (c + sx).coerceAtMost(cols)) {
                grid[rr][cc] = true
            }
        }
    }
    return grid
}

private fun isCellBlockFree(
    occupied: Array<BooleanArray>,
    col: Int,
    row: Int,
    spanX: Int,
    spanY: Int
): Boolean {
    val rows = occupied.size
    val cols = occupied.firstOrNull()?.size ?: 0
    if (col < 0 || row < 0 || col + spanX > cols || row + spanY > rows) return false
    for (rr in row until row + spanY) {
        for (cc in col until col + spanX) {
            if (occupied[rr][cc]) return false
        }
    }
    return true
}

/**
 * Resolves the target top-left grid cell for a dragged item.
 * Uses exact top-left visual cell first, and if grazing a neighbor by <= 1 cell while an
 * adjacent free slot of the same (spanX x spanY) fits right beside it, snaps cleanly into
 * that adjacent free slot so widgets pack flush next to each other effortlessly.
 */
private fun resolveSmartGridDropCell(
    pageItems: List<HomeItemEntity>,
    draggedItemId: Long,
    rawCol: Int,
    rawRow: Int,
    floatCol: Float,
    floatRow: Float,
    spanX: Int,
    spanY: Int,
    cols: Int,
    rows: Int,
    isLandscape: Boolean
): Triple<Int, Int, Boolean> {
    val occupied = buildPageOccupancyGrid(
        pageItems = pageItems,
        ignoreItemId = draggedItemId,
        cols = cols,
        rows = rows,
        isLandscape = isLandscape
    )
    if (isCellBlockFree(occupied, rawCol, rawRow, spanX, spanY)) {
        return Triple(rawCol, rawRow, true)
    }
    val maxC = (cols - spanX).coerceAtLeast(0)
    val maxR = (rows - spanY).coerceAtLeast(0)
    var bestCell: Pair<Int, Int>? = null
    var bestDistSq = Float.MAX_VALUE
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dc == 0 && dr == 0) continue
            val candC = (rawCol + dc).coerceIn(0, maxC)
            val candR = (rawRow + dr).coerceIn(0, maxR)
            if (isCellBlockFree(occupied, candC, candR, spanX, spanY)) {
                val dC = candC - floatCol
                val dR = candR - floatRow
                val distSq = dC * dC + dR * dR
                if (distSq <= 1.25f && distSq < bestDistSq) {
                    bestDistSq = distSq
                    bestCell = candC to candR
                }
            }
        }
    }
    return if (bestCell != null) {
        Triple(bestCell.first, bestCell.second, true)
    } else {
        Triple(rawCol, rawRow, false)
    }
}
