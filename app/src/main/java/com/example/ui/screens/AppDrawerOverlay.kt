package com.example.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.db.FolderEntity
import com.example.data.db.FolderLocation
import com.example.ui.components.AppIconTile
import com.example.ui.components.FolderIconTile
import com.example.ui.components.rememberNotificationBadgeStyle
import com.example.ui.i18n.tr
import com.example.ui.state.IconZone
import com.example.ui.state.ResolvedApp
import com.example.ui.state.SeedbedUiState
import com.example.ui.theme.SeedbedThemeDefaults
import kotlin.math.roundToInt

private sealed class DrawerEntry(val key: String, val sortLabel: String) {
    data class Folder(val folder: FolderEntity) : DrawerEntry("folder:${folder.id}", folder.name)
    data class App(val app: ResolvedApp) : DrawerEntry("app:${app.packageName}", app.label)
}

private data class DrawerDragState(
    val draggingKey: String,
    val app: ResolvedApp? = null,
    val folder: FolderEntity? = null,
    val startPointerInRoot: Offset,
    val currentPointerInRoot: Offset,
    val movedDistance: Float = 0f,
    val reorderTargetIndex: Int? = null,
    val hoverTargetAppPackage: String? = null,
    val hoverTargetFolderId: Long? = null,
    val isOverDock: Boolean = false,
    val isDesktopMode: Boolean = false
)

private fun orderDrawerEntries(
    folders: List<FolderEntity>,
    apps: List<ResolvedApp>,
    customOrder: List<String>
): List<DrawerEntry> {
    // apps is already sorted alphabetically by SeedbedUiState.withRebuiltCaches()
    val sortedFolders = folders.sortedBy { it.name.lowercase() }.map { DrawerEntry.Folder(it) }
    val sortedApps = apps.map { DrawerEntry.App(it) }
    if (customOrder.isEmpty()) {
        return sortedFolders + sortedApps
    }
    val entryMap = HashMap<String, DrawerEntry>(sortedFolders.size + sortedApps.size)
    sortedFolders.forEach { entryMap[it.key] = it }
    sortedApps.forEach { entryMap[it.key] = it }

    val ordered = ArrayList<DrawerEntry>(entryMap.size)
    val usedKeys = HashSet<String>(entryMap.size)
    customOrder.forEach { key ->
        val entry = entryMap[key]
        if (entry != null && usedKeys.add(key)) {
            ordered.add(entry)
        }
    }
    // New folders or apps not yet in customOrder are appended alphabetically without disturbing saved positions
    sortedFolders.forEach { entry ->
        if (usedKeys.add(entry.key)) ordered.add(entry)
    }
    sortedApps.forEach { entry ->
        if (usedKeys.add(entry.key)) ordered.add(entry)
    }
    return ordered
}

private fun reorderKeyList(keys: List<String>, fromKey: String, toIndexRaw: Int): List<String> {
    val fromIndex = keys.indexOf(fromKey)
    if (fromIndex < 0) return keys
    val mutable = keys.toMutableList()
    mutable.removeAt(fromIndex)
    val adjustedIndex = (if (fromIndex < toIndexRaw) toIndexRaw - 1 else toIndexRaw)
        .coerceIn(0, mutable.size)
    mutable.add(adjustedIndex, fromKey)
    return mutable
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    visible: Boolean,
    uiState: SeedbedUiState,
    isLandscape: Boolean,
    dockBoundsInRoot: Rect,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    getCachedIcon: (String, String?) -> ImageBitmap? = { _, _ -> null },
    onClose: () -> Unit,
    onLaunchApp: (ResolvedApp) -> Unit,
    onOpenAppActions: (ResolvedApp, Rect) -> Unit,
    onDragAppToDock: (ResolvedApp) -> Unit,
    onDrawerDragOverDockChanged: (Boolean) -> Unit,
    onDesktopDragMove: (ResolvedApp, Offset) -> Unit = { _, _ -> },
    onDesktopDragEnd: (ResolvedApp, Offset) -> Unit = { _, _ -> },
    onDesktopDragCancel: () -> Unit = {},
    onMergeAppsIntoFolder: (source: ResolvedApp, target: ResolvedApp) -> Unit,
    onAddAppToFolder: (app: ResolvedApp, folderId: Long) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onEditFolder: (FolderEntity) -> Unit,
    onSaveDrawerOrder: (List<String>) -> Unit = {},
    onSortDrawerAZ: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var searchQuery by remember { mutableStateOf("") }
    var dragState by remember { mutableStateOf<DrawerDragState?>(null) }
    var pullDismissOffsetPx by remember { mutableFloatStateOf(0f) }
    var gestureConsumedGridScroll by remember { mutableStateOf(false) }
    var reachedTopAtMs by remember { mutableLongStateOf(0L) }
    val gridState = rememberLazyGridState()
    val isGridAtTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0 }
    }
    val badgeStyle = rememberNotificationBadgeStyle(uiState.settings)
    LaunchedEffect(visible) {
        if (!visible) {
            pullDismissOffsetPx = 0f
            gestureConsumedGridScroll = false
            reachedTopAtMs = 0L
        } else if (isGridAtTop) {
            reachedTopAtMs = SystemClock.uptimeMillis()
        }
    }
    LaunchedEffect(isGridAtTop, visible) {
        if (visible && isGridAtTop) {
            if (reachedTopAtMs == 0L) reachedTopAtMs = SystemClock.uptimeMillis()
        } else {
            reachedTopAtMs = 0L
        }
    }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) {
            gridState.scrollToItem(0)
        }
    }

    // Single grid bounds reference (updated only on layout/resize, NEVER on item scroll!)
    var drawerBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var gridBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var desktopBannerBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

    // Keep fresh references for pointerInput without restarting gesture coroutines on rotation/recomposition
    val latestDockBounds by rememberUpdatedState(dockBoundsInRoot)
    val latestDrawerBounds by rememberUpdatedState(drawerBoundsInRoot)
    val latestGridBounds by rememberUpdatedState(gridBoundsInRoot)
    val latestDesktopBannerBounds by rememberUpdatedState(desktopBannerBoundsInRoot)
    val latestOnDragAppToDock by rememberUpdatedState(onDragAppToDock)
    val latestOnDrawerDragOverDock by rememberUpdatedState(onDrawerDragOverDockChanged)
    val latestOnDesktopDragMove by rememberUpdatedState(onDesktopDragMove)
    val latestOnDesktopDragEnd by rememberUpdatedState(onDesktopDragEnd)
    val latestOnDesktopDragCancel by rememberUpdatedState(onDesktopDragCancel)
    val latestOnMergeAppsIntoFolder by rememberUpdatedState(onMergeAppsIntoFolder)
    val latestOnAddAppToFolder by rememberUpdatedState(onAddAppToFolder)
    val latestOnOpenAppActions by rememberUpdatedState(onOpenAppActions)
    val latestOnEditFolder by rememberUpdatedState(onEditFolder)
    val latestOnSaveDrawerOrder by rememberUpdatedState(onSaveDrawerOrder)
    val latestOnClose by rememberUpdatedState(onClose)
    val latestSearchQuery by rememberUpdatedState(searchQuery)

    val drawerFolders = remember(uiState.folders) {
        uiState.folders.filter { it.location == FolderLocation.DRAWER }
    }

    val drawerFolderAppPackages = remember(drawerFolders, uiState.folderItems) {
        val ids = drawerFolders.mapTo(HashSet(drawerFolders.size)) { it.id }
        val pkgs = HashSet<String>()
        for (item in uiState.folderItems) {
            if (item.folderId in ids) pkgs.add(item.packageName)
        }
        pkgs
    }

    val visibleUnfolderedApps = remember(uiState.resolvedApps, drawerFolderAppPackages) {
        uiState.resolvedApps.filter { !it.isHidden && it.packageName !in drawerFolderAppPackages }
    }

    val orderedEntries = remember(
        drawerFolders,
        visibleUnfolderedApps,
        uiState.settings.drawerCustomOrder
    ) {
        orderDrawerEntries(
            folders = drawerFolders,
            apps = visibleUnfolderedApps,
            customOrder = uiState.settings.drawerCustomOrder
        )
    }

    // Hidden apps NEVER appear unless the user explicitly searches for them.
    val displayedEntries = remember(orderedEntries, uiState.resolvedApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            orderedEntries
        } else {
            uiState.resolvedApps.filter {
                it.label.lowercase().contains(q) ||
                    it.originalLabel.lowercase().contains(q) ||
                    it.packageName.lowercase().contains(q)
            }.map { DrawerEntry.App(it) }
        }
    }
    val latestDisplayedEntries by rememberUpdatedState(displayedEntries)
    val latestOrderedEntries by rememberUpdatedState(orderedEntries)

    val columns = if (isLandscape) (uiState.settings.drawerColumns + 2).coerceAtMost(7) else uiState.settings.drawerColumns

    val drawerAlphaState = animateFloatAsState(
        targetValue = when {
            dragState?.isDesktopMode == true -> 0f
            dragState?.isOverDock == true -> 0.16f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "drawerFadeForDockDrag"
    )

    val animatedPullOffsetState = animateFloatAsState(
        targetValue = pullDismissOffsetPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "drawerPullDismiss"
    )
    val isPulling by remember {
        derivedStateOf { pullDismissOffsetPx > 0.5f || animatedPullOffsetState.value > 0.5f }
    }

    val dismissNestedScroll = remember(gridState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullDismissOffsetPx > 0f && available.y < 0f) {
                    val consumed = available.y.coerceAtLeast(-pullDismissOffsetPx)
                    pullDismissOffsetPx = (pullDismissOffsetPx + consumed).coerceAtLeast(0f)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Track if the grid scrolled during this gesture so fast scrolls arriving at the top
                // NEVER shrink/offset the drawer immediately.
                if (consumed.y != 0f) {
                    gestureConsumedGridScroll = true
                }
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f) {
                    val settledAtTop = reachedTopAtMs > 0L && (SystemClock.uptimeMillis() - reachedTopAtMs) >= 20L
                    if (settledAtTop && !gestureConsumedGridScroll && source == NestedScrollSource.UserInput) {
                        pullDismissOffsetPx = (pullDismissOffsetPx + available.y * 0.65f).coerceAtMost(280f)
                        return Offset(0f, available.y)
                    }
                    // Within 20ms of reaching top, or during the arrival gesture / fling leftover:
                    // consume silently so the drawer stays pinned full-screen.
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDismissOffsetPx > 140f) {
                    latestOnClose()
                }
                pullDismissOffsetPx = 0f
                gestureConsumedGridScroll = false
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                pullDismissOffsetPx = 0f
                gestureConsumedGridScroll = false
                return Velocity.Zero
            }
        }
    }

    fun itemBoundsInRoot(key: String): Rect? {
        val info = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return null
        val origin = latestGridBounds.topLeft
        val left = origin.x + info.offset.x.toFloat()
        val top = origin.y + info.offset.y.toFloat()
        return Rect(left, top, left + info.size.width.toFloat(), top + info.size.height.toFloat())
    }

    // Helper computing reorder insertion index (or merge/add target for apps) using visibleItemsInfo
    fun computeDropTarget(
        draggingKey: String,
        isFolderDrag: Boolean,
        pointer: Offset
    ): Triple<Int?, Long?, String?> {
        val entries = latestDisplayedEntries
        if (entries.isEmpty()) return Triple(null, null, null)
        val origin = latestGridBounds.topLeft
        val visible = gridState.layoutInfo.visibleItemsInfo

        // Check direct hit over another visible item first
        for (info in visible) {
            val entry = entries.getOrNull(info.index) ?: continue
            if (entry.key == draggingKey) continue
            val left = origin.x + info.offset.x.toFloat()
            val top = origin.y + info.offset.y.toFloat()
            val bounds = Rect(left, top, left + info.size.width.toFloat(), top + info.size.height.toFloat())
            if (bounds.contains(pointer)) {
                val relX = if (bounds.width > 1f) (pointer.x - bounds.left) / bounds.width else 0.5f
                if (isFolderDrag) {
                    val insertIdx = if (relX < 0.5f) info.index else info.index + 1
                    return Triple(insertIdx, null, null)
                } else {
                    // For app drags: center ~56% merges into folder / adds to folder; left/right edges reorder!
                    return if (relX < 0.22f) {
                        Triple(info.index, null, null)
                    } else if (relX > 0.78f) {
                        Triple(info.index + 1, null, null)
                    } else {
                        when (entry) {
                            is DrawerEntry.Folder -> Triple(null, entry.folder.id, null)
                            is DrawerEntry.App -> Triple(null, null, entry.app.packageName)
                        }
                    }
                }
            }
        }

        // Check horizontal gaps between visible items in the same row for smooth reordering
        var bestIdx: Int? = null
        var bestDist = Float.MAX_VALUE
        for (info in visible) {
            if (info.index !in entries.indices) continue
            val left = origin.x + info.offset.x.toFloat()
            val top = origin.y + info.offset.y.toFloat()
            val right = left + info.size.width.toFloat()
            val bottom = top + info.size.height.toFloat()
            if (pointer.y in (top - 18f)..(bottom + 18f)) {
                val dLeft = kotlin.math.abs(pointer.x - left)
                val dRight = kotlin.math.abs(pointer.x - right)
                if (dLeft < bestDist) {
                    bestDist = dLeft
                    bestIdx = info.index
                }
                if (dRight < bestDist) {
                    bestDist = dRight
                    bestIdx = info.index + 1
                }
            }
        }
        return Triple(bestIdx, null, null)
    }

    if (visible) {
        BackHandler {
            if (searchQuery.isNotEmpty()) {
                searchQuery = ""
            } else {
                onClose()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                initialOffsetY = { (it * 0.22f).toInt() },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { (it * 0.25f).toInt() }
            ) + fadeOut()
        ) {
            val pullShape = remember { RoundedCornerShape(28.dp) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { drawerBoundsInRoot = it.boundsInRoot() }
                    .graphicsLayer {
                        val pullPx = animatedPullOffsetState.value
                        translationY = pullPx
                        alpha = drawerAlphaState.value
                    }
                    .background(ext.canvas.copy(alpha = 0.96f))
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .nestedScroll(dismissNestedScroll)
                    .testTag("app_drawer_overlay")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Minimal top header: pull-down handle + compact A/Z sort pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pointerInput(Unit) {
                                var accum = 0f
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        accum = 0f
                                        pullDismissOffsetPx = 0f
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        accum += dragAmount
                                        if (accum > 0f) {
                                            pullDismissOffsetPx = accum.coerceAtMost(420f)
                                        }
                                    },
                                    onDragEnd = {
                                        if (accum > 100f) {
                                            pullDismissOffsetPx = 0f
                                            latestOnClose()
                                        } else {
                                            pullDismissOffsetPx = 0f
                                        }
                                    },
                                    onDragCancel = { pullDismissOffsetPx = 0f }
                                )
                            }
                            .padding(horizontal = 14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ext.mutedText.copy(alpha = 0.38f))
                                .clickable(onClick = onClose)
                        )
                    }

                    // Unified Apps & Folders Grid supporting drag-to-reorder for both!
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .onGloballyPositioned { gridBoundsInRoot = it.boundsInRoot() }
                            .testTag("drawer_apps_grid")
                    ) {
                        if (displayedEntries.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 56.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = ext.mutedText.copy(alpha = 0.55f),
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Text(
                                        text = if (searchQuery.isNotBlank()) {
                                            tr(
                                                "Sin resultados para \"$searchQuery\"",
                                                "No results for \"$searchQuery\""
                                            )
                                        } else {
                                            tr("No se encontraron aplicaciones", "No apps found")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.mutedText
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = displayedEntries,
                                key = { _, entry -> entry.key },
                                contentType = { _, entry ->
                                    if (entry is DrawerEntry.Folder) "folder" else "app"
                                }
                            ) { index, entry ->
                                val isBeingDragged = dragState?.draggingKey == entry.key
                                val showLeftBar = dragState?.reorderTargetIndex == index &&
                                    !isBeingDragged &&
                                    dragState?.hoverTargetAppPackage == null &&
                                    dragState?.hoverTargetFolderId == null
                                val showRightBar = dragState?.reorderTargetIndex == index + 1 &&
                                    index == displayedEntries.lastIndex &&
                                    !isBeingDragged &&
                                    dragState?.hoverTargetAppPackage == null &&
                                    dragState?.hoverTargetFolderId == null

                                val isHoverTarget = when (entry) {
                                    is DrawerEntry.Folder -> dragState?.hoverTargetFolderId == entry.folder.id
                                    is DrawerEntry.App -> dragState?.hoverTargetAppPackage == entry.app.packageName
                                }

                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Crisp vertical reorder insertion bars
                                    if (showLeftBar) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .width(3.dp)
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                                .zIndex(5f)
                                        )
                                    }
                                    if (showRightBar) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .width(3.dp)
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                                .zIndex(5f)
                                        )
                                    }

                                    when (entry) {
                                        is DrawerEntry.Folder -> {
                                            val folder = entry.folder
                                            Box(
                                                modifier = Modifier
                                                    .then(
                                                        if (isHoverTarget) {
                                                            Modifier
                                                                .scale(1.12f)
                                                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                                        } else Modifier
                                                    )
                                                    .then(if (isBeingDragged) Modifier.alpha(0.28f) else Modifier)
                                                    .clickable { onFolderClick(folder) }
                                                    .pointerInput(entry.key) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = { start ->
                                                                if (latestSearchQuery.isNotBlank()) return@detectDragGesturesAfterLongPress
                                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                val myBounds = itemBoundsInRoot(entry.key) ?: Rect.Zero
                                                                val ptr = Offset(myBounds.left + start.x, myBounds.top + start.y)
                                                                dragState = DrawerDragState(
                                                                    draggingKey = entry.key,
                                                                    folder = folder,
                                                                    startPointerInRoot = ptr,
                                                                    currentPointerInRoot = ptr
                                                                )
                                                            },
                                                            onDrag = { change, amount ->
                                                                change.consume()
                                                                val cur = dragState ?: return@detectDragGesturesAfterLongPress
                                                                if (cur.folder == null) return@detectDragGesturesAfterLongPress
                                                                val nextPtr = cur.currentPointerInRoot + amount
                                                                val dist = (nextPtr - cur.startPointerInRoot).getDistance()
                                                                val (reorderIdx, _, _) = if (dist > 20f) {
                                                                    computeDropTarget(cur.draggingKey, isFolderDrag = true, pointer = nextPtr)
                                                                } else Triple(null, null, null)

                                                                dragState = cur.copy(
                                                                    currentPointerInRoot = nextPtr,
                                                                    movedDistance = maxOf(cur.movedDistance, dist),
                                                                    reorderTargetIndex = reorderIdx
                                                                )
                                                            },
                                                            onDragEnd = {
                                                                val cur = dragState
                                                                dragState = null
                                                                if (cur != null && cur.folder != null) {
                                                                    val targetIdx = cur.reorderTargetIndex
                                                                    if (targetIdx != null && cur.movedDistance >= 28f) {
                                                                        val keys = latestOrderedEntries.map { it.key }
                                                                        val reordered = reorderKeyList(keys, cur.draggingKey, targetIdx)
                                                                        if (reordered != keys) {
                                                                            // Note: preserves drawerSortAZ state as requested!
                                                                            latestOnSaveDrawerOrder(reordered)
                                                                        }
                                                                    } else if (cur.movedDistance < 28f) {
                                                                        latestOnEditFolder(cur.folder)
                                                                    }
                                                                }
                                                            },
                                                            onDragCancel = { dragState = null }
                                                        )
                                                    }
                                                    .padding(vertical = 4.dp)
                                                    .testTag("drawer_folder_${folder.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                FolderIconTile(
                                                    folder = folder,
                                                    apps = uiState.appsInFolder(folder.id),
                                                    iconShape = uiState.settings.effectiveShapeDrawer(),
                                                    iconPackKey = uiState.settings.iconPackPackage,
                                                    iconSize = uiState.settings.effectiveIconSizeDrawer().dp,
                                                    showLabel = true,
                                                    loadIcon = loadIcon,
                                                    getCachedIcon = getCachedIcon,
                                                    maxLabelWidth = 96.dp,
                                                    labelSpacerHeight = 4.dp,
                                                    labelMaxLines = if (uiState.settings.doubleLineLabels) 2 else 1,
                                                    badgeCount = uiState.badgeCountForFolder(folder.id),
                                                    badgeStyle = badgeStyle
                                                )
                                            }
                                        }

                                        is DrawerEntry.App -> {
                                            val app = entry.app
                                            Box(
                                                modifier = Modifier
                                                    .then(
                                                        if (isHoverTarget) {
                                                            Modifier
                                                                .scale(1.12f)
                                                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                                        } else Modifier
                                                    )
                                                    .then(if (isBeingDragged) Modifier.alpha(0.28f) else Modifier)
                                                    .clickable { onLaunchApp(app) }
                                                    .pointerInput(entry.key) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = { start ->
                                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                val myBounds = itemBoundsInRoot(entry.key) ?: Rect.Zero
                                                                val ptr = Offset(myBounds.left + start.x, myBounds.top + start.y)
                                                                dragState = DrawerDragState(
                                                                    draggingKey = entry.key,
                                                                    app = app,
                                                                    startPointerInRoot = ptr,
                                                                    currentPointerInRoot = ptr
                                                                )
                                                            },
                                                            onDrag = { change, amount ->
                                                                change.consume()
                                                                val cur = dragState ?: return@detectDragGesturesAfterLongPress
                                                                val curApp = cur.app ?: return@detectDragGesturesAfterLongPress
                                                                val nextPtr = cur.currentPointerInRoot + amount
                                                                val dist = (nextPtr - cur.startPointerInRoot).getDistance()

                                                                val topTriggerPx = latestDrawerBounds.top + with(density) { 108.dp.toPx() }
                                                                val sideMarginPx = with(density) { 18.dp.toPx() }
                                                                val inBanner = !latestDesktopBannerBounds.isEmpty &&
                                                                    latestDesktopBannerBounds.inflate(28f).contains(nextPtr)
                                                                val nearSideEdge = dist > 40f && !latestDrawerBounds.isEmpty &&
                                                                    (nextPtr.x <= latestDrawerBounds.left + sideMarginPx ||
                                                                        nextPtr.x >= latestDrawerBounds.right - sideMarginPx)
                                                                val enteredDesktopZone = dist > 26f &&
                                                                    (cur.isDesktopMode || inBanner || nextPtr.y <= topTriggerPx || nearSideEdge)

                                                                val overDock = !enteredDesktopZone &&
                                                                    latestDockBounds.inflate(36f).contains(nextPtr)

                                                                val (reorderIdx, targetFolderId, targetAppPkg) =
                                                                    if (!enteredDesktopZone && !overDock && dist > 24f && latestSearchQuery.isBlank()) {
                                                                        computeDropTarget(cur.draggingKey, isFolderDrag = false, pointer = nextPtr)
                                                                    } else Triple(null, null, null)

                                                                dragState = cur.copy(
                                                                    currentPointerInRoot = nextPtr,
                                                                    movedDistance = maxOf(cur.movedDistance, dist),
                                                                    reorderTargetIndex = if (enteredDesktopZone || overDock) null else reorderIdx,
                                                                    hoverTargetFolderId = if (enteredDesktopZone || overDock) null else targetFolderId,
                                                                    hoverTargetAppPackage = if (enteredDesktopZone || overDock) null else targetAppPkg,
                                                                    isOverDock = overDock,
                                                                    isDesktopMode = enteredDesktopZone
                                                                )
                                                                if (enteredDesktopZone) {
                                                                    latestOnDrawerDragOverDock(false)
                                                                    latestOnDesktopDragMove(curApp, nextPtr)
                                                                } else {
                                                                    latestOnDrawerDragOverDock(overDock)
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                val cur = dragState
                                                                latestOnDrawerDragOverDock(false)
                                                                dragState = null
                                                                val curApp = cur?.app ?: return@detectDragGesturesAfterLongPress
                                                                when {
                                                                    cur.isDesktopMode -> {
                                                                        latestOnDesktopDragEnd(curApp, cur.currentPointerInRoot)
                                                                        latestOnClose()
                                                                    }
                                                                    cur.isOverDock -> {
                                                                        latestOnDragAppToDock(curApp)
                                                                        latestOnClose()
                                                                    }
                                                                    cur.hoverTargetFolderId != null -> {
                                                                        latestOnAddAppToFolder(curApp, cur.hoverTargetFolderId)
                                                                    }
                                                                    cur.hoverTargetAppPackage != null -> {
                                                                        val target = latestDisplayedEntries
                                                                            .filterIsInstance<DrawerEntry.App>()
                                                                            .firstOrNull { it.app.packageName == cur.hoverTargetAppPackage }
                                                                            ?.app
                                                                        if (target != null) {
                                                                            latestOnMergeAppsIntoFolder(curApp, target)
                                                                        }
                                                                    }
                                                                    cur.reorderTargetIndex != null && cur.movedDistance >= 28f && latestSearchQuery.isBlank() -> {
                                                                        val keys = latestOrderedEntries.map { it.key }
                                                                        val reordered = reorderKeyList(keys, cur.draggingKey, cur.reorderTargetIndex)
                                                                        if (reordered != keys) {
                                                                            // Preserves drawerSortAZ state while respecting manual placement!
                                                                            latestOnSaveDrawerOrder(reordered)
                                                                        }
                                                                    }
                                                                    cur.movedDistance < 28f -> {
                                                                        val anchor = itemBoundsInRoot(cur.draggingKey)
                                                                            ?: Rect(
                                                                                cur.startPointerInRoot.x - 40f,
                                                                                cur.startPointerInRoot.y - 40f,
                                                                                cur.startPointerInRoot.x + 40f,
                                                                                cur.startPointerInRoot.y + 40f
                                                                            )
                                                                        latestOnOpenAppActions(curApp, anchor)
                                                                    }
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                latestOnDrawerDragOverDock(false)
                                                                if (dragState?.isDesktopMode == true) {
                                                                    latestOnDesktopDragCancel()
                                                                }
                                                                dragState = null
                                                            }
                                                        )
                                                    }
                                                    .padding(vertical = 4.dp)
                                                    .testTag("drawer_app_${app.packageName}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AppIconTile(
                                                    app = app,
                                                    shapeType = uiState.effectiveShape(app.packageName, IconZone.DRAWER),
                                                    iconPackKey = uiState.settings.iconPackPackage,
                                                    iconSize = uiState.settings.effectiveIconSizeDrawer().dp,
                                                    showLabel = true,
                                                    loadIcon = loadIcon,
                                                    getCachedIcon = getCachedIcon,
                                                    labelMaxLines = if (uiState.settings.doubleLineLabels) 2 else 1,
                                                    badgeCount = uiState.badgeCountFor(app.packageName),
                                                    badgeStyle = badgeStyle
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Instant Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                tr("Buscar...", "Search..."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = ext.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = tr("Limpiar búsqueda", "Clear search"),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                val azActive = uiState.settings.drawerSortAZ
                                val azShape = RoundedCornerShape(10.dp)
                                Surface(
                                    shape = azShape,
                                    color = if (azActive) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        ext.canvas.copy(alpha = 0.7f)
                                    },
                                    contentColor = if (azActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .clip(azShape)
                                        .border(
                                            width = 0.75.dp,
                                            color = if (azActive) MaterialTheme.colorScheme.primary else ext.border,
                                            shape = azShape
                                        )
                                        .clickable {
                                            val sortedKeys = ArrayList<String>(drawerFolders.size + visibleUnfolderedApps.size).apply {
                                                drawerFolders.sortedBy { it.name.lowercase() }.forEach { add("folder:${it.id}") }
                                                visibleUnfolderedApps.forEach { add("app:${it.packageName}") }
                                            }
                                            onSortDrawerAZ(sortedKeys)
                                        }
                                        .testTag("drawer_sort_az_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SortByAlpha,
                                            contentDescription = tr("Ordenar A/Z", "Sort A/Z"),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "A/Z",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ext.elevatedSurface,
                            unfocusedContainerColor = ext.elevatedSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ext.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("drawer_search_input")
                    )
                }
            }
        }

        // Floating hint pill & ghost icon when dragging inside the drawer
        dragState?.let { drag ->
            if (drag.movedDistance > 20f && !drag.isDesktopMode) {
                val highlighted = drag.isOverDock ||
                    drag.hoverTargetFolderId != null ||
                    drag.hoverTargetAppPackage != null ||
                    drag.reorderTargetIndex != null

                val hintText = when {
                    drag.folder != null && drag.reorderTargetIndex != null ->
                        tr("Suelta para mover \"${drag.folder.name}\"", "Drop to move \"${drag.folder.name}\"")
                    drag.folder != null ->
                        tr("Arrastra entre iconos para reordenar", "Drag between icons to reorder")
                    drag.isOverDock ->
                        tr(
                            "Suelta para añadir \"${drag.app?.label.orEmpty()}\" al dock",
                            "Drop to add \"${drag.app?.label.orEmpty()}\" to dock"
                        )
                    drag.hoverTargetFolderId != null ->
                        tr("Suelta para añadir a la carpeta", "Drop to add to folder")
                    drag.hoverTargetAppPackage != null ->
                        tr("Suelta para crear carpeta", "Drop to create folder")
                    drag.reorderTargetIndex != null ->
                        tr("Suelta para reordenar", "Drop to reorder")
                    else ->
                        tr("Arrastra arriba para el escritorio o al borde para ordenar", "Drag up for desktop or to an edge to reorder")
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (highlighted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        ext.elevatedSurface.copy(alpha = 0.96f)
                    },
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 18.dp)
                        .zIndex(98f)
                        .onGloballyPositioned { desktopBannerBoundsInRoot = it.boundsInRoot() }
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (highlighted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .zIndex(99f)
                        .offset {
                            IntOffset(
                                (drag.currentPointerInRoot.x - 84f).roundToInt(),
                                (drag.currentPointerInRoot.y - 84f).roundToInt()
                            )
                        }
                        .scale(1.12f)
                ) {
                    if (drag.folder != null) {
                        FolderIconTile(
                            folder = drag.folder,
                            apps = uiState.appsInFolder(drag.folder.id),
                            iconShape = uiState.settings.effectiveShapeDrawer(),
                            iconPackKey = uiState.settings.iconPackPackage,
                            iconSize = uiState.settings.effectiveIconSizeDrawer().dp,
                            showLabel = false,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon
                        )
                    } else if (drag.app != null) {
                        AppIconTile(
                            app = drag.app,
                            shapeType = uiState.effectiveShape(drag.app.packageName, IconZone.DRAWER),
                            iconPackKey = uiState.settings.iconPackPackage,
                            iconSize = uiState.settings.effectiveIconSizeDrawer().dp,
                            showLabel = false,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon
                        )
                    }
                }
            }
        }
    }
}
