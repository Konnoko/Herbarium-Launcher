package com.example.ui.state

import com.example.data.db.AppOverrideEntity
import com.example.data.db.BluetoothDeviceOverrideEntity
import com.example.data.db.FolderEntity
import com.example.data.db.FolderItemEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.LauncherPageEntity
import com.example.data.preferences.SeedbedSettings
import com.example.service.AppEntry
import com.example.service.BluetoothHubState
import com.example.service.IconPackInfo
import com.example.service.MediaPlaybackState
import com.example.service.SystemWidgetCatalogItem
import com.example.ui.theme.IconShapeType

enum class IconZone {
    HOME,
    DOCK,
    DRAWER
}

enum class StatusToastKind {
    INFO,
    SUCCESS,
    FOLDER,
    DOCK,
    WIDGET,
    WARNING
}

data class StatusToast(
    val id: Long = System.nanoTime(),
    val message: String,
    val kind: StatusToastKind = StatusToastKind.INFO
)

data class ResolvedApp(
    val packageName: String,
    val className: String,
    val label: String,
    val originalLabel: String,
    val customShape: IconShapeType?,
    val isHidden: Boolean,
    val lastLaunchedAt: Long,
    val launchCount: Int
)

data class SeedbedUiState(
    val settings: SeedbedSettings = SeedbedSettings(),
    val pages: List<LauncherPageEntity> = emptyList(),
    val homeItems: List<HomeItemEntity> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val folderItems: List<FolderItemEntity> = emptyList(),
    val appOverrides: Map<String, AppOverrideEntity> = emptyMap(),
    val installedApps: List<AppEntry> = emptyList(),
    val iconPacks: List<IconPackInfo> = emptyList(),
    val availableWidgets: List<SystemWidgetCatalogItem> = emptyList(),
    val mediaState: MediaPlaybackState = MediaPlaybackState(),
    val bluetoothState: BluetoothHubState = BluetoothHubState(),
    val bluetoothOverrides: Map<String, BluetoothDeviceOverrideEntity> = emptyMap(),
    val notificationCounts: Map<String, Int> = emptyMap(),
    val hasUsagePermission: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val statusToast: StatusToast? = null,
    val isLoadingApps: Boolean = true,
    val settingsLoaded: Boolean = false,
    val homeNavigationTick: Int = 0,
    // Precomputed caches for fast 60/120fps scrolling
    val resolvedApps: List<ResolvedApp> = emptyList(),
    val resolvedAppsByPackage: Map<String, ResolvedApp> = emptyMap(),
    val appsByFolderId: Map<Long, List<ResolvedApp>> = emptyMap()
) {
    fun resolveApp(packageName: String?): ResolvedApp? =
        if (packageName == null) null else resolvedAppsByPackage[packageName]

    fun effectiveShape(packageName: String?, zone: IconZone = IconZone.HOME): IconShapeType {
        val custom = packageName?.let { appOverrides[it]?.customShape }
        if (!custom.isNullOrBlank()) return IconShapeType.fromName(custom)
        return when (zone) {
            IconZone.HOME -> settings.effectiveShapeHome()
            IconZone.DOCK -> settings.effectiveShapeDock()
            IconZone.DRAWER -> settings.effectiveShapeDrawer()
        }
    }

    fun pagesForOrientation(isLandscape: Boolean): List<LauncherPageEntity> {
        val mode = if (isLandscape) "LANDSCAPE" else "PORTRAIT"
        val filtered = pages.filter { it.orientationMode == "BOTH" || it.orientationMode == mode }
        return filtered.ifEmpty { pages }
    }

    fun dockItemsForOrientation(isLandscape: Boolean): List<HomeItemEntity> =
        if (isLandscape) {
            homeItems.filter { it.inDockLandscape }.sortedBy { it.dockOrderLandscape }
        } else {
            homeItems.filter { it.inDockPortrait }.sortedBy { it.dockOrderPortrait }
        }

    fun itemsOnPage(pageId: Long, isLandscape: Boolean): List<HomeItemEntity> =
        if (isLandscape) {
            homeItems.filter { it.landscapePageId == pageId && !it.inDockLandscape }
        } else {
            homeItems.filter { it.portraitPageId == pageId && !it.inDockPortrait }
        }

    fun appsInFolder(folderId: Long): List<ResolvedApp> =
        appsByFolderId[folderId].orEmpty()

    fun badgeCountFor(packageName: String?): Int =
        if (!settings.showNotificationBadges || packageName == null) 0 else (notificationCounts[packageName] ?: 0)

    fun badgeCountForFolder(folderId: Long): Int =
        if (!settings.showNotificationBadges) 0 else appsInFolder(folderId).sumOf { notificationCounts[it.packageName] ?: 0 }

    fun withRebuiltCaches(): SeedbedUiState {
        val resolved = installedApps.map { entry ->
            val ov = appOverrides[entry.packageName]
            ResolvedApp(
                packageName = entry.packageName,
                className = entry.className,
                label = ov?.customLabel?.takeIf { it.isNotBlank() } ?: entry.originalLabel,
                originalLabel = entry.originalLabel,
                customShape = ov?.customShape?.let { IconShapeType.fromName(it) },
                isHidden = ov?.isHidden ?: false,
                lastLaunchedAt = maxOf(ov?.lastLaunchedAt ?: 0L, entry.lastSystemUsedAt),
                launchCount = ov?.launchCount ?: 0
            )
        }.sortedBy { it.label.lowercase() }
        val byPkg = resolved.associateBy { it.packageName }
        val byFolder = folderItems
            .groupBy { it.folderId }
            .mapValues { (_, list) ->
                list.sortedBy { it.orderIndex }.mapNotNull { byPkg[it.packageName] }
            }
        return copy(
            resolvedApps = resolved,
            resolvedAppsByPackage = byPkg,
            appsByFolderId = byFolder
        )
    }
}
