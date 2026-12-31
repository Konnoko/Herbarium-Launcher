package com.example.ui.state

import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppOverrideEntity
import com.example.data.db.BluetoothDeviceOverrideEntity
import com.example.data.db.FolderEntity
import com.example.data.db.FolderItemEntity
import com.example.data.db.FolderLocation
import com.example.data.db.HomeItemEntity
import com.example.data.db.ItemType
import com.example.data.db.LauncherPageEntity
import com.example.data.db.PageOrientation
import com.example.data.db.SeedbedDatabase
import com.example.data.preferences.SeedbedPreferences
import com.example.data.preferences.SeedbedSettings
import com.example.service.BluetoothDeviceKind
import com.example.service.BluetoothMonitor
import com.example.service.IconPackManager
import com.example.service.InstalledAppsRepository
import com.example.service.MediaSessionHub
import com.example.service.NotificationBadgeHub
import com.example.service.SeedbedWidgetHostManager
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SeedbedViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val dao = SeedbedDatabase.getInstance(context).seedbedDao()
    val preferences = SeedbedPreferences(context)
    val iconPackManager = IconPackManager(context)
    val appsRepository = InstalledAppsRepository(context, iconPackManager)
    val widgetHostManager = SeedbedWidgetHostManager(context)
    val bluetoothMonitor = BluetoothMonitor(context)

    private val _uiState = MutableStateFlow(SeedbedUiState())
    val uiState: StateFlow<SeedbedUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null
    private var lastAppsRefreshAtMs: Long = 0L
    private var iconPacksScannedOnce: Boolean = false

    init {
        observeDatabaseAndPrefs()
        observeAppsAndMedia()
        refreshSystemState()
    }

    private fun observeDatabaseAndPrefs() {
        viewModelScope.launch {
            combine(
                preferences.settingsFlow,
                dao.observePages(),
                dao.observeHomeItems(),
                dao.observeFolders(),
                dao.observeFolderItems()
            ) { settings, pages, homeItems, folders, folderItems ->
                Tuple5(settings, pages, homeItems, folders, folderItems)
            }.combine(
                combine(dao.observeAppOverrides(), dao.observeBluetoothOverrides()) { ovs, btOvs ->
                    ovs to btOvs
                }
            ) { t, (overrides, btOverrides) ->
                val ovMap = overrides.associateBy { it.packageName }
                val btMap = btOverrides.associateBy { it.address }
                Triple(t, ovMap, btMap)
            }.catch {
                _uiState.update { it.copy(settingsLoaded = true) }
            }.collectLatest { (t, ovMap, btMap) ->
                val packChanged = _uiState.value.settings.iconPackPackage != t.settings.iconPackPackage
                if (packChanged) {
                    iconPackManager.loadIconPack(t.settings.iconPackPackage)
                    appsRepository.clearIconCache(t.settings.iconPackPackage)
                }
                _uiState.update { cur ->
                    val needsCacheRebuild = cur.folderItems != t.folderItems || cur.appOverrides != ovMap
                    val next = cur.copy(
                        settings = t.settings,
                        pages = t.pages,
                        homeItems = t.homeItems,
                        folders = t.folders,
                        folderItems = t.folderItems,
                        appOverrides = ovMap,
                        bluetoothOverrides = btMap,
                        settingsLoaded = true
                    )
                    if (needsCacheRebuild) next.withRebuiltCaches() else next
                }
            }
        }
    }

    private fun observeAppsAndMedia() {
        viewModelScope.launch {
            // Load initial icon pack before loading icons
            val initialSettings = preferences.settingsFlow.first()
            iconPackManager.loadIconPack(initialSettings.iconPackPackage)
            appsRepository.clearIconCache(initialSettings.iconPackPackage)
            loadInstalledAppsAndSeedIfNeeded()
        }

        viewModelScope.launch {
            appsRepository.observePackageChanges().collectLatest {
                loadInstalledAppsAndSeedIfNeeded()
                refreshIconPacks()
                refreshAvailableWidgets()
            }
        }

        viewModelScope.launch {
            MediaSessionHub.state.collectLatest { media ->
                _uiState.update { it.copy(mediaState = media) }
            }
        }

        viewModelScope.launch {
            bluetoothMonitor.state.collectLatest { bt ->
                _uiState.update { it.copy(bluetoothState = bt) }
            }
        }

        viewModelScope.launch {
            NotificationBadgeHub.counts.collectLatest { counts ->
                _uiState.update { it.copy(notificationCounts = counts) }
            }
        }

        // Poll Bluetooth battery percentage once every hour (connect/reconnect refreshes immediately via receiver)
        viewModelScope.launch {
            while (true) {
                delay(BluetoothMonitor.BATTERY_POLL_INTERVAL_MS)
                bluetoothMonitor.refresh(forceBatteryPoll = true)
            }
        }
    }

    override fun onCleared() {
        bluetoothMonitor.detach()
        super.onCleared()
    }

    fun refreshSystemState() {
        MediaSessionHub.attach(context)
        bluetoothMonitor.attach()
        viewModelScope.launch {
            val (hasUsage, isDefault) = withContext(Dispatchers.IO) {
                appsRepository.hasUsageStatsPermission() to checkIsDefaultLauncher()
            }
            _uiState.update { it.copy(hasUsagePermission = hasUsage, isDefaultLauncher = isDefault) }

            val now = System.currentTimeMillis()
            if (_uiState.value.installedApps.isNotEmpty() && now - lastAppsRefreshAtMs >= 20_000L) {
                lastAppsRefreshAtMs = now
                val refreshed = appsRepository.loadInstalledApps()
                _uiState.update { it.copy(installedApps = refreshed).withRebuiltCaches() }
                cleanupEmptyFolders(refreshed.map { it.packageName }.toSet())
            }
            if (!iconPacksScannedOnce) {
                iconPacksScannedOnce = true
                delay(2500L)
                refreshIconPacks()
            }
        }
    }

    fun refreshBluetooth() {
        bluetoothMonitor.attach()
        bluetoothMonitor.refresh()
    }

    fun saveBluetoothOverride(
        address: String,
        customName: String?,
        customType: BluetoothDeviceKind?,
        syncSystemAlias: Boolean = true
    ) {
        viewModelScope.launch {
            val cleanName = customName?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanName == null && customType == null) {
                dao.deleteBluetoothOverride(address)
            } else {
                dao.upsertBluetoothOverride(
                    BluetoothDeviceOverrideEntity(
                        address = address,
                        customName = cleanName,
                        customType = customType?.name
                    )
                )
            }
            if (syncSystemAlias && cleanName != null) {
                bluetoothMonitor.trySetSystemAlias(address, cleanName)
            }
            bluetoothMonitor.refresh()
            showToast(tr("Dispositivo actualizado", "Device updated"), StatusToastKind.SUCCESS)
        }
    }

    fun resetBluetoothOverride(address: String) {
        viewModelScope.launch {
            dao.deleteBluetoothOverride(address)
            bluetoothMonitor.refresh()
            showToast(tr("Nombre e icono restaurados", "Name & icon restored"), StatusToastKind.INFO)
        }
    }

    fun pinBluetoothDevice(address: String?) {
        viewModelScope.launch {
            preferences.update { it.copy(pinnedBluetoothAddress = address) }
            showToast(
                if (address == null) {
                    tr("Mostrando dispositivo activo", "Showing active device")
                } else {
                    tr("Dispositivo fijado en el widget", "Device pinned to widget")
                },
                StatusToastKind.WIDGET
            )
        }
    }

    private fun checkIsDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolved = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            val packs = iconPackManager.getInstalledIconPacks()
            _uiState.update { it.copy(iconPacks = packs) }
        }
    }

    fun refreshAvailableWidgets() {
        viewModelScope.launch {
            val widgets = widgetHostManager.loadAvailableWidgets()
            _uiState.update { it.copy(availableWidgets = widgets) }
        }
    }

    private suspend fun loadInstalledAppsAndSeedIfNeeded() {
        val apps = appsRepository.loadInstalledApps()
        lastAppsRefreshAtMs = System.currentTimeMillis()
        _uiState.update { it.copy(installedApps = apps, isLoadingApps = false).withRebuiltCaches() }
        val settings = preferences.settingsFlow.first()
        val existingPages = dao.getPagesOnce()
        if (!settings.isSeeded || existingPages.isEmpty()) {
            seedInitialLayout(apps, language = settings.appLanguage)
            preferences.update { it.copy(isSeeded = true) }
        } else {
            syncDockOrientationsIfNeeded()
            repairOverlappingItems(settings)
            cleanupEmptyFolders(apps.map { it.packageName }.toSet())
        }
        // Defer & stagger icon pre-warming so cold start and first menu interactions stay responsive
        viewModelScope.launch {
            delay(1500L)
            appsRepository.prewarmIcons(apps, settings.iconPackPackage, maxCount = 36)
        }
    }

    /**
     * Migrates any legacy dock rows created before dual-orientation dock syncing so icons added
     * in Portrait immediately appear in Landscape too (and vice versa), while preserving order,
     * dimensions, and coordinates independently per orientation.
     */
    private suspend fun syncDockOrientationsIfNeeded() {
        val allItems = dao.getHomeItemsOnce()
        val missingInLand = allItems.filter { it.inDockPortrait && !it.inDockLandscape }
            .sortedBy { it.dockOrderPortrait }
        val missingInPort = allItems.filter { it.inDockLandscape && !it.inDockPortrait }
            .sortedBy { it.dockOrderLandscape }
        if (missingInLand.isEmpty() && missingInPort.isEmpty()) return

        val maxLandOrder = allItems.filter { it.inDockLandscape }.maxOfOrNull { it.dockOrderLandscape } ?: -1
        val maxPortOrder = allItems.filter { it.inDockPortrait }.maxOfOrNull { it.dockOrderPortrait } ?: -1
        val updates = mutableListOf<HomeItemEntity>()
        missingInLand.forEachIndexed { idx, item ->
            updates.add(item.copy(inDockLandscape = true, dockOrderLandscape = maxLandOrder + 1 + idx))
        }
        missingInPort.forEachIndexed { idx, item ->
            updates.add(item.copy(inDockPortrait = true, dockOrderPortrait = maxPortOrder + 1 + idx))
        }
        dao.updateHomeItems(updates)
    }

    fun repairOverlapsForRotation() {
        viewModelScope.launch {
            repairOverlappingItems(_uiState.value.settings)
        }
    }

    private suspend fun repairOverlappingItems(
        settings: SeedbedSettings,
        pinnedItemId: Long? = null,
        onlyOrientationIsLandscape: Boolean? = null
    ) {
        val pages = dao.getPagesOnce().toMutableList()
        val allItems = dao.getHomeItemsOnce().toMutableList()
        val orientations = if (onlyOrientationIsLandscape != null) {
            listOf(onlyOrientationIsLandscape)
        } else {
            listOf(false, true)
        }
        for (isLand in orientations) {
            val cols = if (isLand) settings.homeColsLandscape else settings.homeColsPortrait
            val rows = if (isLand) settings.homeRowsLandscape else settings.homeRowsPortrait
            val mode = if (isLand) PageOrientation.LANDSCAPE else PageOrientation.PORTRAIT
            val orientationPages = pages
                .filter { it.orientationMode == PageOrientation.BOTH || it.orientationMode == mode }
                .toMutableList()
            if (orientationPages.isEmpty()) continue
            val occupiedByPage = orientationPages.associate { p ->
                p.id to Array(rows) { BooleanArray(cols) }
            }.toMutableMap()

            // Place pinned item (e.g. just-moved/resized widget) first, then widgets, folders, apps
            val ordered = allItems.sortedWith(
                compareByDescending<HomeItemEntity> { item ->
                    when {
                        pinnedItemId != null && item.id == pinnedItemId -> 3
                        ItemType.isAnyWidget(item.type) -> 2
                        item.type == ItemType.FOLDER -> 1
                        else -> 0
                    }
                }.thenBy { it.id }
            )
            ordered.forEach { item ->
                val inDock = if (isLand) item.inDockLandscape else item.inDockPortrait
                val pageId = if (isLand) item.landscapePageId else item.portraitPageId
                if (inDock || pageId == null) return@forEach
                val occ = occupiedByPage[pageId] ?: return@forEach
                val origSx = if (isLand) item.landscapeSpanX else item.portraitSpanX
                val origSy = if (isLand) item.landscapeSpanY else item.portraitSpanY
                val origC = if (isLand) item.landscapeCol else item.portraitCol
                val origR = if (isLand) item.landscapeRow else item.portraitRow

                val sx = origSx.coerceIn(1, cols)
                val sy = origSy.coerceIn(1, rows)
                val c = origC.coerceIn(0, (cols - sx).coerceAtLeast(0))
                val r = origR.coerceIn(0, (rows - sy).coerceAtLeast(0))

                // Background widgets sit behind icons/widgets: never block cells or get displaced
                if (item.sendToBack) {
                    if (c != origC || r != origR || sx != origSx || sy != origSy) {
                        val updated = if (isLand) {
                            item.copy(
                                landscapeCol = c,
                                landscapeRow = r,
                                landscapeSpanX = sx,
                                landscapeSpanY = sy
                            )
                        } else {
                            item.copy(
                                portraitCol = c,
                                portraitRow = r,
                                portraitSpanX = sx,
                                portraitSpanY = sy
                            )
                        }
                        val idx = allItems.indexOfFirst { it.id == item.id }
                        if (idx >= 0) allItems[idx] = updated
                        dao.updateHomeItem(updated)
                    }
                    return@forEach
                }

                var collides = false
                for (rr in r until r + sy) {
                    for (cc in c until c + sx) {
                        if (occ[rr][cc]) {
                            collides = true
                            break
                        }
                    }
                    if (collides) break
                }

                val targetPos: Pair<Long, Pair<Int, Int>> = if (!collides) {
                    pageId to (c to r)
                } else {
                    var found: Pair<Long, Pair<Int, Int>>? = null
                    val searchOrder = listOf(pageId) + orientationPages.map { it.id }.filter { it != pageId }
                    for (pid in searchOrder) {
                        val grid = occupiedByPage[pid] ?: continue
                        if (pid == pageId) {
                            // Prefer the nearest free slot to the item's original cell on the same page
                            var bestDist = Int.MAX_VALUE
                            for (rr in 0..(rows - sy)) {
                                for (cc in 0..(cols - sx)) {
                                    var fits = true
                                    for (r2 in rr until rr + sy) {
                                        for (c2 in cc until cc + sx) {
                                            if (grid[r2][c2]) {
                                                fits = false
                                                break
                                            }
                                        }
                                        if (!fits) break
                                    }
                                    if (fits) {
                                        val dist = kotlin.math.abs(rr - r) + kotlin.math.abs(cc - c)
                                        if (dist < bestDist) {
                                            bestDist = dist
                                            found = pid to (cc to rr)
                                        }
                                    }
                                }
                            }
                        } else {
                            for (rr in 0..(rows - sy)) {
                                for (cc in 0..(cols - sx)) {
                                    var fits = true
                                    for (r2 in rr until rr + sy) {
                                        for (c2 in cc until cc + sx) {
                                            if (grid[r2][c2]) {
                                                fits = false
                                                break
                                            }
                                        }
                                        if (!fits) break
                                    }
                                    if (fits) {
                                        found = pid to (cc to rr)
                                        break
                                    }
                                }
                                if (found != null) break
                            }
                        }
                        if (found != null) break
                    }
                    found ?: run {
                        val nextOrder = (pages.maxOfOrNull { it.orderIndex } ?: -1) + 1
                        val newPage = LauncherPageEntity(
                            title = "Página ${pages.size + 1}",
                            orderIndex = nextOrder,
                            orientationMode = if (settings.independentHomeLayouts) mode else PageOrientation.BOTH
                        )
                        val newPageId = dao.insertPage(newPage)
                        val savedPage = newPage.copy(id = newPageId)
                        pages.add(savedPage)
                        orientationPages.add(savedPage)
                        occupiedByPage[newPageId] = Array(rows) { BooleanArray(cols) }
                        newPageId to (0 to 0)
                    }
                }

                val (finalPageId, cr) = targetPos
                val grid = occupiedByPage[finalPageId]!!
                for (rr in cr.second until cr.second + sy) {
                    for (cc in cr.first until cr.first + sx) {
                        grid[rr][cc] = true
                    }
                }
                if (finalPageId != pageId || cr.first != origC || cr.second != origR || sx != origSx || sy != origSy) {
                    val updated = if (isLand) {
                        item.copy(
                            landscapePageId = finalPageId,
                            landscapeCol = cr.first,
                            landscapeRow = cr.second,
                            landscapeSpanX = sx,
                            landscapeSpanY = sy
                        )
                    } else {
                        item.copy(
                            portraitPageId = finalPageId,
                            portraitCol = cr.first,
                            portraitRow = cr.second,
                            portraitSpanX = sx,
                            portraitSpanY = sy
                        )
                    }
                    val idx = allItems.indexOfFirst { it.id == item.id }
                    if (idx >= 0) allItems[idx] = updated
                    dao.updateHomeItem(updated)
                }
            }
        }
    }

    private suspend fun seedInitialLayout(
        apps: List<com.example.service.AppEntry>,
        selectedDockPackages: List<String>? = null,
        selectedHomePackages: List<String>? = null,
        independentLayouts: Boolean = false,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val orientationMode = if (independentLayouts) PageOrientation.PORTRAIT else PageOrientation.BOTH
        val page1Title = language.tr("Inicio", "Home")
        val page2Title = language.tr("Página 2", "Page 2")
        val p1 = dao.insertPage(
            LauncherPageEntity(title = page1Title, orderIndex = 0, orientationMode = orientationMode)
        )
        val p2 = dao.insertPage(
            LauncherPageEntity(title = page2Title, orderIndex = 1, orientationMode = orientationMode)
        )

        val l1: Long
        val l2: Long
        if (independentLayouts) {
            l1 = dao.insertPage(
                LauncherPageEntity(title = page1Title, orderIndex = 0, orientationMode = PageOrientation.LANDSCAPE)
            )
            l2 = dao.insertPage(
                LauncherPageEntity(title = page2Title, orderIndex = 1, orientationMode = PageOrientation.LANDSCAPE)
            )
        } else {
            l1 = p1
            l2 = p2
        }

        // Default Page 1 widgets: Depth Clock at top + Music player (cover art + media controls) right below
        dao.insertHomeItem(
            HomeItemEntity(
                type = ItemType.WIDGET_CLOCK_DEPTH,
                portraitPageId = p1,
                portraitCol = 0,
                portraitRow = 0,
                portraitSpanX = 4,
                portraitSpanY = 2,
                landscapePageId = l1,
                landscapeCol = 0,
                landscapeRow = 0,
                landscapeSpanX = 3,
                landscapeSpanY = 2,
                sendToBack = true
            )
        )
        dao.insertHomeItem(
            HomeItemEntity(
                type = ItemType.WIDGET_MUSIC_WIDE,
                portraitPageId = p1,
                portraitCol = 0,
                portraitRow = 2,
                portraitSpanX = 4,
                portraitSpanY = 2,
                landscapePageId = l1,
                landscapeCol = 3,
                landscapeRow = 0,
                landscapeSpanX = 4,
                landscapeSpanY = 2
            )
        )

        // Default Page 2 widget: Bluetooth battery widget pinned at the bottom
        dao.insertHomeItem(
            HomeItemEntity(
                type = ItemType.WIDGET_BLUETOOTH,
                portraitPageId = p2,
                portraitCol = 0,
                portraitRow = 5,
                portraitSpanX = 2,
                portraitSpanY = 1,
                landscapePageId = l2,
                landscapeCol = 0,
                landscapeRow = 3,
                landscapeSpanX = 2,
                landscapeSpanY = 1
            )
        )

        val appsByPkg = apps.associateBy { it.packageName }

        fun pickApp(keywords: List<String>, used: Set<String>): com.example.service.AppEntry? {
            return apps.firstOrNull { app ->
                app.packageName !in used && keywords.any { kw ->
                    app.packageName.contains(kw, ignoreCase = true) ||
                        app.originalLabel.contains(kw, ignoreCase = true)
                }
            }
        }

        val used = mutableSetOf<String>()
        val dockApps = if (selectedDockPackages != null) {
            selectedDockPackages.mapNotNull { appsByPkg[it] }.distinctBy { it.packageName }.take(6).also { chosen ->
                chosen.forEach { used.add(it.packageName) }
            }
        } else {
            buildList {
                listOf(
                    listOf("dialer", "phone", "teléfono", "call"),
                    listOf("messaging", "messages", "mms", "mensajes", "whatsapp"),
                    listOf("chrome", "browser", "navegador", "firefox"),
                    listOf("camera", "cámara", "cam")
                ).forEach { kw ->
                    pickApp(kw, used)?.let {
                        add(it)
                        used.add(it.packageName)
                    }
                }
                for (app in apps) {
                    if (size >= 4) break
                    if (app.packageName !in used) {
                        add(app)
                        used.add(app.packageName)
                    }
                }
            }
        }

        dockApps.forEachIndexed { idx, app ->
            dao.insertHomeItem(
                HomeItemEntity(
                    type = ItemType.APP,
                    portraitPageId = null,
                    landscapePageId = null,
                    inDockPortrait = true,
                    dockOrderPortrait = idx,
                    inDockLandscape = true,
                    dockOrderLandscape = idx,
                    packageName = app.packageName,
                    className = app.className
                )
            )
        }

        val homeApps = if (selectedHomePackages != null) {
            selectedHomePackages.mapNotNull { appsByPkg[it] }
                .distinctBy { it.packageName }
                .filter { it.packageName !in used }
                .take(28)
        } else {
            apps.filter { it.packageName !in used }.take(8)
        }

        // Fill Page 1 free rows first (portrait rows 4..5 = 8 slots; landscape rows 2..3 = 14 slots), then overflow to Page 2 above BT widget
        homeApps.forEachIndexed { idx, app ->
            val onPage1P = idx < 8
            val pPage = if (onPage1P) p1 else p2
            val pCol = if (onPage1P) idx % 4 else (idx - 8) % 4
            val pRow = if (onPage1P) 4 + (idx / 4) else ((idx - 8) / 4).coerceAtMost(4)

            val onPage1L = idx < 14
            val lPage = if (onPage1L) l1 else l2
            val lCol = if (onPage1L) idx % 7 else (idx - 14) % 7
            val lRow = if (onPage1L) 2 + (idx / 7) else ((idx - 14) / 7).coerceAtMost(2)

            dao.insertHomeItem(
                HomeItemEntity(
                    type = ItemType.APP,
                    portraitPageId = pPage,
                    portraitCol = pCol,
                    portraitRow = pRow,
                    landscapePageId = lPage,
                    landscapeCol = lCol,
                    landscapeRow = lRow,
                    packageName = app.packageName,
                    className = app.className
                )
            )
        }
    }

    fun completeOnboarding(
        language: AppLanguage,
        themeMode: ThemeMode,
        independentLayouts: Boolean,
        separateWallpaper: Boolean,
        dockPackages: List<String>,
        homePackages: List<String>
    ) {
        viewModelScope.launch {
            val apps = _uiState.value.installedApps.ifEmpty { appsRepository.loadInstalledApps() }
            dao.deleteAllFolderItems()
            dao.deleteAllFolders()
            dao.deleteAllHomeItems()
            dao.deleteAllPages()
            seedInitialLayout(
                apps = apps,
                selectedDockPackages = dockPackages,
                selectedHomePackages = homePackages,
                independentLayouts = independentLayouts,
                language = language
            )
            preferences.update { cur ->
                cur.copy(
                    appLanguage = language,
                    themeMode = themeMode,
                    independentHomeLayouts = independentLayouts,
                    separateLandscapeWallpaper = separateWallpaper,
                    defaultHomePagePortraitId = 0L,
                    defaultHomePageLandscapeId = 0L,
                    isSeeded = true,
                    onboardingCompleted = true
                )
            }
            refreshSystemState()
        }
    }

    fun getCachedAppIcon(packageName: String, className: String?): ImageBitmap? {
        return appsRepository.getCachedIcon(
            packageName = packageName,
            className = className,
            activePackKey = _uiState.value.settings.iconPackPackage
        )
    }

    suspend fun getAppIcon(packageName: String, className: String?): ImageBitmap? {
        return appsRepository.getAppIcon(
            packageName = packageName,
            className = className,
            activePackKey = _uiState.value.settings.iconPackPackage
        )
    }

    private fun tr(es: String, en: String): String =
        _uiState.value.settings.appLanguage.tr(es, en)

    fun showToast(message: String, kind: StatusToastKind = StatusToastKind.INFO) {
        if (!_uiState.value.settings.showActionToasts) return
        toastJob?.cancel()
        _uiState.update { it.copy(statusToast = StatusToast(message = message, kind = kind)) }
        toastJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(statusToast = null) }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(statusToast = null) }
    }

    fun triggerReturnToDefaultHome() {
        dismissToast()
        _uiState.update { it.copy(homeNavigationTick = it.homeNavigationTick + 1) }
    }

    fun updateSettings(transform: (SeedbedSettings) -> SeedbedSettings) {
        viewModelScope.launch {
            preferences.update(transform)
        }
    }

    fun setDefaultHomePage(page: LauncherPageEntity, isLandscape: Boolean) {
        viewModelScope.launch {
            preferences.update { cur ->
                if (cur.independentHomeLayouts) {
                    if (isLandscape) cur.copy(defaultHomePageLandscapeId = page.id)
                    else cur.copy(defaultHomePagePortraitId = page.id)
                } else {
                    cur.copy(
                        defaultHomePagePortraitId = page.id,
                        defaultHomePageLandscapeId = page.id
                    )
                }
            }
            val independent = _uiState.value.settings.independentHomeLayouts
            val suffix = if (independent) {
                if (isLandscape) tr(" (horizontal)", " (landscape)") else tr(" (vertical)", " (portrait)")
            } else ""
            showToast(
                tr(
                    "\"${page.title}\" será tu pantalla predeterminada$suffix",
                    "\"${page.title}\" set as your default screen$suffix"
                ),
                StatusToastKind.SUCCESS
            )
        }
    }

    fun restartApp(packageName: String, className: String? = null) {
        val ok = appsRepository.restartApp(packageName, className)
        val label = _uiState.value.resolveApp(packageName)?.label ?: tr("la app", "app")
        showToast(
            if (ok) tr("Reiniciando $label...", "Restarting $label...") else tr("No se pudo reiniciar $label", "Could not restart $label"),
            if (ok) StatusToastKind.INFO else StatusToastKind.WARNING
        )
    }

    fun launchApp(packageName: String, className: String? = null) {
        val launched = appsRepository.launchApp(packageName, className)
        if (launched) {
            viewModelScope.launch {
                val existing = dao.getAppOverride(packageName)
                val updated = (existing ?: AppOverrideEntity(packageName = packageName)).copy(
                    launchCount = (existing?.launchCount ?: 0) + 1,
                    lastLaunchedAt = System.currentTimeMillis()
                )
                dao.upsertAppOverride(updated)
            }
        } else {
            showToast(tr("No se pudo abrir la aplicación", "Could not open app"), StatusToastKind.WARNING)
        }
    }

    // ---- Pages Management ----

    fun addPage(title: String, orientationMode: String = PageOrientation.BOTH) {
        viewModelScope.launch {
            val pages = dao.getPagesOnce()
            val clean = title.trim().ifBlank { "${tr("Página", "Page")} ${pages.size + 1}" }
            dao.insertPage(
                LauncherPageEntity(
                    title = clean,
                    orderIndex = (pages.maxOfOrNull { it.orderIndex } ?: -1) + 1,
                    orientationMode = orientationMode
                )
            )
            showToast(tr("Página \"$clean\" añadida", "Page \"$clean\" added"), StatusToastKind.SUCCESS)
        }
    }

    fun renamePage(page: LauncherPageEntity, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.updatePage(page.copy(title = clean))
            showToast(tr("Página renombrada", "Page renamed"), StatusToastKind.INFO)
        }
    }

    fun deletePageForOrientation(page: LauncherPageEntity, isLandscape: Boolean) {
        viewModelScope.launch {
            val settings = _uiState.value.settings
            val independent = settings.independentHomeLayouts
            val mode = if (isLandscape) PageOrientation.LANDSCAPE else PageOrientation.PORTRAIT
            val items = dao.getHomeItemsOnce()

            items.forEach { item ->
                val clearPortrait = (!isLandscape || (!independent && page.orientationMode == PageOrientation.BOTH)) &&
                    item.portraitPageId == page.id && !item.inDockPortrait
                val clearLandscape = (isLandscape || (!independent && page.orientationMode == PageOrientation.BOTH)) &&
                    item.landscapePageId == page.id && !item.inDockLandscape

                if (clearPortrait || clearLandscape) {
                    val updated = item.copy(
                        portraitPageId = if (clearPortrait) null else item.portraitPageId,
                        landscapePageId = if (clearLandscape) null else item.landscapePageId
                    )
                    val stillReferenced = updated.portraitPageId != null || updated.landscapePageId != null ||
                        updated.inDockPortrait || updated.inDockLandscape
                    if (!stillReferenced) {
                        if (updated.type == ItemType.WIDGET_SYSTEM && updated.appWidgetId != null) {
                            widgetHostManager.deleteWidgetId(updated.appWidgetId)
                        }
                        dao.deleteHomeItem(updated)
                    } else {
                        dao.updateHomeItem(updated)
                    }
                }
            }

            if (independent && page.orientationMode == PageOrientation.BOTH) {
                val keepMode = if (isLandscape) PageOrientation.PORTRAIT else PageOrientation.LANDSCAPE
                dao.updatePage(page.copy(orientationMode = keepMode))
                preferences.update { cur ->
                    if (isLandscape && cur.defaultHomePageLandscapeId == page.id) {
                        cur.copy(defaultHomePageLandscapeId = 0L)
                    } else if (!isLandscape && cur.defaultHomePagePortraitId == page.id) {
                        cur.copy(defaultHomePagePortraitId = 0L)
                    } else cur
                }
            } else {
                dao.deletePage(page)
                preferences.update { cur ->
                    cur.copy(
                        defaultHomePagePortraitId = if (cur.defaultHomePagePortraitId == page.id) 0L else cur.defaultHomePagePortraitId,
                        defaultHomePageLandscapeId = if (cur.defaultHomePageLandscapeId == page.id) 0L else cur.defaultHomePageLandscapeId
                    )
                }
            }

            val remaining = dao.getPagesOnce()
            val remainingForOrientation = remaining.filter {
                it.orientationMode == PageOrientation.BOTH || it.orientationMode == mode
            }
            if (remainingForOrientation.isEmpty()) {
                val nextOrder = (remaining.maxOfOrNull { it.orderIndex } ?: -1) + 1
                val newOrientation = if (independent) {
                    mode
                } else if (remaining.isEmpty()) {
                    PageOrientation.BOTH
                } else {
                    mode
                }
                dao.insertPage(
                    LauncherPageEntity(
                        title = tr("Página 1", "Page 1"),
                        orderIndex = nextOrder,
                        orientationMode = newOrientation
                    )
                )
                showToast(
                    tr("Última página borrada · Nueva página vacía creada", "Last page deleted · New empty page created"),
                    StatusToastKind.INFO
                )
            } else {
                showToast(tr("Página \"${page.title}\" eliminada", "Page \"${page.title}\" deleted"), StatusToastKind.INFO)
            }
        }
    }

    fun movePage(page: LauncherPageEntity, direction: Int) {
        viewModelScope.launch {
            val ordered = dao.getPagesOnce().toMutableList()
            val idx = ordered.indexOfFirst { it.id == page.id }
            val targetIdx = idx + direction
            if (idx !in ordered.indices || targetIdx !in ordered.indices) return@launch
            val temp = ordered[idx]
            ordered[idx] = ordered[targetIdx]
            ordered[targetIdx] = temp
            ordered.forEachIndexed { i, p ->
                dao.updatePage(p.copy(orderIndex = i))
            }
        }
    }

    // ---- Free Cell Lookup ----

    private fun findFreeCell(
        items: List<HomeItemEntity>,
        pageId: Long,
        spanX: Int,
        spanY: Int,
        cols: Int,
        rows: Int,
        isLandscape: Boolean,
        ignoreItemId: Long = -1L
    ): Pair<Int, Int>? {
        val occupied = Array(rows) { BooleanArray(cols) }
        items.filter { it.id != ignoreItemId && !it.sendToBack }.forEach { item ->
            val onPage = if (isLandscape) {
                item.landscapePageId == pageId && !item.inDockLandscape
            } else {
                item.portraitPageId == pageId && !item.inDockPortrait
            }
            if (!onPage) return@forEach
            val c = if (isLandscape) item.landscapeCol else item.portraitCol
            val r = if (isLandscape) item.landscapeRow else item.portraitRow
            val sx = if (isLandscape) item.landscapeSpanX else item.portraitSpanX
            val sy = if (isLandscape) item.landscapeSpanY else item.portraitSpanY
            for (rr in r until (r + sy).coerceAtMost(rows)) {
                for (cc in c until (c + sx).coerceAtMost(cols)) {
                    if (rr in 0 until rows && cc in 0 until cols) occupied[rr][cc] = true
                }
            }
        }
        val clampedSx = spanX.coerceAtMost(cols)
        val clampedSy = spanY.coerceAtMost(rows)
        for (r in 0..(rows - clampedSy)) {
            for (c in 0..(cols - clampedSx)) {
                var fits = true
                for (rr in r until r + clampedSy) {
                    for (cc in c until c + clampedSx) {
                        if (occupied[rr][cc]) {
                            fits = false
                            break
                        }
                    }
                    if (!fits) break
                }
                if (fits) return c to r
            }
        }
        return null
    }

    private suspend fun findFreeCellAcrossPagesOrCreate(
        items: List<HomeItemEntity>,
        preferredPageId: Long,
        spanX: Int,
        spanY: Int,
        cols: Int,
        rows: Int,
        isLandscape: Boolean,
        independentMode: Boolean = false
    ): Pair<Long, Pair<Int, Int>> {
        val pages = dao.getPagesOnce()
        val mode = if (isLandscape) PageOrientation.LANDSCAPE else PageOrientation.PORTRAIT
        val orientationPages = pages.filter { it.orientationMode == PageOrientation.BOTH || it.orientationMode == mode }
        val searchOrder = buildList {
            if (orientationPages.any { it.id == preferredPageId }) add(preferredPageId)
            orientationPages.forEach { p -> if (p.id != preferredPageId) add(p.id) }
        }
        for (pid in searchOrder) {
            findFreeCell(items, pid, spanX, spanY, cols, rows, isLandscape)?.let { cell ->
                return pid to cell
            }
        }
        val nextOrder = (pages.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val newPageId = dao.insertPage(
            LauncherPageEntity(
                title = "Página ${pages.size + 1}",
                orderIndex = nextOrder,
                orientationMode = if (independentMode) mode else PageOrientation.BOTH
            )
        )
        return newPageId to (0 to 0)
    }

    // ---- Drag & Drop Home / Dock Actions ----

    fun moveHomeItemToGrid(
        itemId: Long,
        targetPageId: Long,
        targetCol: Int,
        targetRow: Int,
        isLandscape: Boolean
    ) {
        viewModelScope.launch {
            val item = dao.getHomeItemById(itemId) ?: return@launch
            val settings = _uiState.value.settings
            val cols = if (isLandscape) settings.homeColsLandscape else settings.homeColsPortrait
            val rows = if (isLandscape) settings.homeRowsLandscape else settings.homeRowsPortrait
            val sx = (if (isLandscape) item.landscapeSpanX else item.portraitSpanX).coerceIn(1, cols)
            val sy = (if (isLandscape) item.landscapeSpanY else item.portraitSpanY).coerceIn(1, rows)
            val clampedCol = targetCol.coerceIn(0, (cols - sx).coerceAtLeast(0))
            val clampedRow = targetRow.coerceIn(0, (rows - sy).coerceAtLeast(0))

            val updated = if (isLandscape) {
                item.copy(
                    landscapePageId = targetPageId,
                    landscapeCol = clampedCol,
                    landscapeRow = clampedRow,
                    inDockLandscape = false
                )
            } else {
                item.copy(
                    portraitPageId = targetPageId,
                    portraitCol = clampedCol,
                    portraitRow = clampedRow,
                    inDockPortrait = false
                )
            }
            dao.updateHomeItem(updated)
            repairOverlappingItems(settings, pinnedItemId = itemId, onlyOrientationIsLandscape = isLandscape)
            val pageName = _uiState.value.pages.firstOrNull { it.id == targetPageId }?.title ?: tr("Inicio", "Home")
            showToast(
                tr(
                    "Movido a $pageName · (${clampedCol + 1}, ${clampedRow + 1})",
                    "Moved to $pageName · (${clampedCol + 1}, ${clampedRow + 1})"
                ),
                StatusToastKind.SUCCESS
            )
        }
    }

    fun addAppToHome(
        packageName: String,
        className: String,
        preferredPageId: Long?,
        isLandscape: Boolean
    ) {
        viewModelScope.launch {
            val state = _uiState.value
            val independent = state.settings.independentHomeLayouts
            val pages = state.pagesForOrientation(isLandscape)
            val targetPage = pages.firstOrNull { it.id == preferredPageId } ?: pages.firstOrNull() ?: return@launch
            val cols = if (isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
            val rows = if (isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
            val allItems = dao.getHomeItemsOnce()
            val (actualPageId, free) = findFreeCellAcrossPagesOrCreate(
                allItems, targetPage.id, 1, 1, cols, rows, isLandscape, independentMode = independent
            )

            val item = if (independent) {
                if (isLandscape) {
                    HomeItemEntity(
                        type = ItemType.APP,
                        landscapePageId = actualPageId,
                        landscapeCol = free.first,
                        landscapeRow = free.second,
                        portraitPageId = null,
                        packageName = packageName,
                        className = className
                    )
                } else {
                    HomeItemEntity(
                        type = ItemType.APP,
                        portraitPageId = actualPageId,
                        portraitCol = free.first,
                        portraitRow = free.second,
                        landscapePageId = null,
                        packageName = packageName,
                        className = className
                    )
                }
            } else {
                val otherPages = state.pagesForOrientation(!isLandscape)
                val preferredOtherPage = otherPages.firstOrNull { it.id == actualPageId }?.id
                    ?: otherPages.firstOrNull()?.id
                    ?: actualPageId
                val otherCols = if (!isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
                val otherRows = if (!isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
                val (otherPageId, otherFree) = findFreeCellAcrossPagesOrCreate(
                    allItems, preferredOtherPage, 1, 1, otherCols, otherRows, !isLandscape, independentMode = false
                )

                if (isLandscape) {
                    HomeItemEntity(
                        type = ItemType.APP,
                        landscapePageId = actualPageId,
                        landscapeCol = free.first,
                        landscapeRow = free.second,
                        portraitPageId = otherPageId,
                        portraitCol = otherFree.first,
                        portraitRow = otherFree.second,
                        packageName = packageName,
                        className = className
                    )
                } else {
                    HomeItemEntity(
                        type = ItemType.APP,
                        portraitPageId = actualPageId,
                        portraitCol = free.first,
                        portraitRow = free.second,
                        landscapePageId = otherPageId,
                        landscapeCol = otherFree.first,
                        landscapeRow = otherFree.second,
                        packageName = packageName,
                        className = className
                    )
                }
            }
            dao.insertHomeItem(item)
            val label = state.resolveApp(packageName)?.label ?: packageName
            val pageName = dao.getPagesOnce().firstOrNull { it.id == actualPageId }?.title ?: targetPage.title
            showToast(tr("\"$label\" añadido a $pageName", "\"$label\" added to $pageName"), StatusToastKind.SUCCESS)
        }
    }

    /**
     * Places an app dragged from the Drawer at an exact cell on the Home grid,
     * falling back to the nearest free slot if the target cell is occupied.
     */
    fun addAppToHomeAt(
        packageName: String,
        className: String,
        targetPageId: Long,
        targetCol: Int,
        targetRow: Int,
        isLandscape: Boolean
    ) {
        viewModelScope.launch {
            val state = _uiState.value
            val independent = state.settings.independentHomeLayouts
            val cols = if (isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
            val rows = if (isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
            val col = targetCol.coerceIn(0, (cols - 1).coerceAtLeast(0))
            val row = targetRow.coerceIn(0, (rows - 1).coerceAtLeast(0))
            val allItems = dao.getHomeItemsOnce()

            val item = if (independent) {
                if (isLandscape) {
                    HomeItemEntity(
                        type = ItemType.APP,
                        landscapePageId = targetPageId,
                        landscapeCol = col,
                        landscapeRow = row,
                        portraitPageId = null,
                        packageName = packageName,
                        className = className
                    )
                } else {
                    HomeItemEntity(
                        type = ItemType.APP,
                        portraitPageId = targetPageId,
                        portraitCol = col,
                        portraitRow = row,
                        landscapePageId = null,
                        packageName = packageName,
                        className = className
                    )
                }
            } else {
                val otherPages = state.pagesForOrientation(!isLandscape)
                val preferredOtherPage = otherPages.firstOrNull { it.id == targetPageId }?.id
                    ?: otherPages.firstOrNull()?.id
                    ?: targetPageId
                val otherCols = if (!isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
                val otherRows = if (!isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
                val (otherPageId, otherFree) = findFreeCellAcrossPagesOrCreate(
                    allItems, preferredOtherPage, 1, 1, otherCols, otherRows, !isLandscape, independentMode = false
                )
                if (isLandscape) {
                    HomeItemEntity(
                        type = ItemType.APP,
                        landscapePageId = targetPageId,
                        landscapeCol = col,
                        landscapeRow = row,
                        portraitPageId = otherPageId,
                        portraitCol = otherFree.first,
                        portraitRow = otherFree.second,
                        packageName = packageName,
                        className = className
                    )
                } else {
                    HomeItemEntity(
                        type = ItemType.APP,
                        portraitPageId = targetPageId,
                        portraitCol = col,
                        portraitRow = row,
                        landscapePageId = otherPageId,
                        landscapeCol = otherFree.first,
                        landscapeRow = otherFree.second,
                        packageName = packageName,
                        className = className
                    )
                }
            }
            val newId = dao.insertHomeItem(item)
            repairOverlappingItems(state.settings, pinnedItemId = newId, onlyOrientationIsLandscape = isLandscape)
            val label = state.resolveApp(packageName)?.label ?: packageName
            val pageName = state.pages.firstOrNull { it.id == targetPageId }?.title ?: tr("Inicio", "Home")
            showToast(tr("\"$label\" añadido a $pageName", "\"$label\" added to $pageName"), StatusToastKind.SUCCESS)
        }
    }

    /**
     * Drops an app dragged from the Drawer directly onto an existing Home app or folder
     * to merge them into a folder.
     */
    fun mergeDrawerAppWithHomeItem(
        packageName: String,
        className: String?,
        targetHomeItemId: Long,
        isLandscape: Boolean
    ) {
        viewModelScope.launch {
            val target = dao.getHomeItemById(targetHomeItemId) ?: return@launch
            val independent = _uiState.value.settings.independentHomeLayouts
            if (target.type == ItemType.FOLDER && target.folderId != null) {
                val existing = dao.getFolderItemsOnce(target.folderId)
                if (existing.none { it.packageName == packageName }) {
                    dao.insertFolderItem(
                        FolderItemEntity(
                            folderId = target.folderId,
                            packageName = packageName,
                            className = className,
                            orderIndex = existing.size
                        )
                    )
                }
                val folderName = _uiState.value.folders.firstOrNull { it.id == target.folderId }?.name ?: tr("Carpeta", "Folder")
                showToast(tr("Añadido a \"$folderName\"", "Added to \"$folderName\""), StatusToastKind.FOLDER)
            } else if (target.type == ItemType.APP && target.packageName != null && target.packageName != packageName) {
                val folderId = dao.insertFolder(
                    FolderEntity(
                        name = tr("Nueva carpeta", "New folder"),
                        location = FolderLocation.HOME,
                        backdropBrightness = 0.25f,
                        gridColumns = 3,
                        gridRows = 3,
                        colorTag = "sage"
                    )
                )
                dao.insertFolderItem(
                    FolderItemEntity(
                        folderId = folderId,
                        packageName = target.packageName,
                        className = target.className,
                        orderIndex = 0
                    )
                )
                dao.insertFolderItem(
                    FolderItemEntity(
                        folderId = folderId,
                        packageName = packageName,
                        className = className,
                        orderIndex = 1
                    )
                )
                val targetHasOtherSide = if (isLandscape) {
                    target.portraitPageId != null || target.inDockPortrait
                } else {
                    target.landscapePageId != null || target.inDockLandscape
                }
                if (independent && targetHasOtherSide) {
                    val keptApp = if (isLandscape) {
                        target.copy(landscapePageId = null, inDockLandscape = false)
                    } else {
                        target.copy(portraitPageId = null, inDockPortrait = false)
                    }
                    dao.updateHomeItem(keptApp)
                    dao.insertHomeItem(
                        if (isLandscape) {
                            HomeItemEntity(
                                type = ItemType.FOLDER,
                                landscapePageId = target.landscapePageId,
                                landscapeCol = target.landscapeCol,
                                landscapeRow = target.landscapeRow,
                                folderId = folderId
                            )
                        } else {
                            HomeItemEntity(
                                type = ItemType.FOLDER,
                                portraitPageId = target.portraitPageId,
                                portraitCol = target.portraitCol,
                                portraitRow = target.portraitRow,
                                folderId = folderId
                            )
                        }
                    )
                } else {
                    dao.updateHomeItem(
                        target.copy(
                            type = ItemType.FOLDER,
                            packageName = null,
                            className = null,
                            folderId = folderId
                        )
                    )
                }
                showToast(tr("Carpeta creada", "Folder created"), StatusToastKind.FOLDER)
            }
        }
    }

    /**
     * Adds an app directly to the dynamic dock WITHOUT replacing existing icons.
     * Automatically grows the dock by adding a new slot!
     */
    fun addAppToDock(
        packageName: String,
        className: String?,
        isLandscape: Boolean,
        insertIndex: Int? = null
    ) {
        viewModelScope.launch {
            val allItems = dao.getHomeItemsOnce()
            val portraitDock = allItems.filter { it.inDockPortrait }.sortedBy { it.dockOrderPortrait }.toMutableList()
            val landscapeDock = allItems.filter { it.inDockLandscape }.sortedBy { it.dockOrderLandscape }.toMutableList()
            val activeDock = if (isLandscape) landscapeDock else portraitDock

            val existingItem = allItems.firstOrNull {
                it.type == ItemType.APP && it.packageName == packageName && (it.inDockPortrait || it.inDockLandscape)
            }
            if (existingItem != null) {
                val alreadyInActive = if (isLandscape) existingItem.inDockLandscape else existingItem.inDockPortrait
                if (alreadyInActive) {
                    if (insertIndex != null) {
                        reorderDockItem(existingItem.id, insertIndex, isLandscape)
                    } else {
                        showToast(tr("Ya está en el dock", "Already in dock"), StatusToastKind.DOCK)
                    }
                    return@launch
                }
                val order = (insertIndex ?: activeDock.size).coerceIn(0, activeDock.size)
                val updated = existingItem.copy(
                    inDockPortrait = true,
                    dockOrderPortrait = if (!isLandscape) order else if (existingItem.inDockPortrait) existingItem.dockOrderPortrait else portraitDock.size,
                    inDockLandscape = true,
                    dockOrderLandscape = if (isLandscape) order else if (existingItem.inDockLandscape) existingItem.dockOrderLandscape else landscapeDock.size
                )
                activeDock.add(order, updated)
                val batch = activeDock.mapIndexed { i, it ->
                    val base = if (it.id == updated.id) updated else it
                    if (isLandscape) base.copy(dockOrderLandscape = i) else base.copy(dockOrderPortrait = i)
                }
                dao.updateHomeItems(batch)
                val label = _uiState.value.resolveApp(packageName)?.label ?: "App"
                showToast(tr("Nuevo espacio en dock · \"$label\"", "New dock slot · \"$label\""), StatusToastKind.DOCK)
                return@launch
            }

            val order = (insertIndex ?: activeDock.size).coerceIn(0, activeDock.size)
            val otherOrder = if (isLandscape) portraitDock.size else landscapeDock.size
            // Add to BOTH portrait and landscape docks so icons are always remembered on rotation,
            // while keeping order, dimensions, and coordinates independent per orientation.
            val newItem = HomeItemEntity(
                type = ItemType.APP,
                inDockPortrait = true,
                dockOrderPortrait = if (!isLandscape) order else otherOrder,
                inDockLandscape = true,
                dockOrderLandscape = if (isLandscape) order else otherOrder,
                packageName = packageName,
                className = className
            )
            val newId = dao.insertHomeItem(newItem)
            val inserted = dao.getHomeItemById(newId)
            if (inserted != null) {
                activeDock.add(order, inserted)
                val batch = activeDock.mapIndexed { i, it ->
                    if (isLandscape) it.copy(dockOrderLandscape = i) else it.copy(dockOrderPortrait = i)
                }
                dao.updateHomeItems(batch)
            }
            val label = _uiState.value.resolveApp(packageName)?.label ?: "App"
            showToast(tr("Nuevo espacio en dock · \"$label\"", "New dock slot · \"$label\""), StatusToastKind.DOCK)
        }
    }

    /**
     * Moves an existing home screen item (app or folder) into the dock as a NEW slot
     * without replacing any existing icon. Persists in both orientations so icons aren't lost on rotation.
     */
    fun moveHomeItemToDock(itemId: Long, isLandscape: Boolean, insertIndex: Int? = null) {
        viewModelScope.launch {
            val allItems = dao.getHomeItemsOnce()
            val item = allItems.firstOrNull { it.id == itemId } ?: return@launch
            if (item.type != ItemType.APP && item.type != ItemType.FOLDER) {
                showToast(tr("Los widgets no pueden ir al dock", "Widgets can't be placed in the dock"), StatusToastKind.WARNING)
                return@launch
            }
            val portraitDock = allItems.filter { it.inDockPortrait }.sortedBy { it.dockOrderPortrait }.toMutableList()
            val landscapeDock = allItems.filter { it.inDockLandscape }.sortedBy { it.dockOrderLandscape }.toMutableList()
            val currentDock = if (isLandscape) landscapeDock else portraitDock
            val alreadyInDock = currentDock.indexOfFirst { it.id == itemId }
            if (alreadyInDock >= 0) {
                if (insertIndex != null) {
                    reorderDockItem(itemId, insertIndex, isLandscape)
                }
                return@launch
            }
            val targetIdx = (insertIndex ?: currentDock.size).coerceIn(0, currentDock.size)
            val otherIdx = if (isLandscape) portraitDock.size else landscapeDock.size
            val updated = item.copy(
                inDockPortrait = true,
                dockOrderPortrait = if (!isLandscape) targetIdx else if (item.inDockPortrait) item.dockOrderPortrait else otherIdx,
                inDockLandscape = true,
                dockOrderLandscape = if (isLandscape) targetIdx else if (item.inDockLandscape) item.dockOrderLandscape else otherIdx
            )
            currentDock.add(targetIdx, updated)
            val batch = currentDock.mapIndexed { i, dItem ->
                val base = if (dItem.id == updated.id) updated else dItem
                if (isLandscape) base.copy(dockOrderLandscape = i) else base.copy(dockOrderPortrait = i)
            }
            dao.updateHomeItems(batch)
            showToast(tr("Añadido al dock (${currentDock.size} iconos)", "Added to dock (${currentDock.size} icons)"), StatusToastKind.DOCK)
        }
    }

    fun reorderDockItem(itemId: Long, newIndex: Int, isLandscape: Boolean) {
        viewModelScope.launch {
            val currentDock = _uiState.value.dockItemsForOrientation(isLandscape).toMutableList()
            val oldIdx = currentDock.indexOfFirst { it.id == itemId }
            if (oldIdx < 0) return@launch
            val moved = currentDock.removeAt(oldIdx)
            val target = newIndex.coerceIn(0, currentDock.size)
            if (target == oldIdx) return@launch
            currentDock.add(target, moved)
            val batch = currentDock.mapIndexed { i, dItem ->
                if (isLandscape) dItem.copy(dockOrderLandscape = i) else dItem.copy(dockOrderPortrait = i)
            }
            dao.updateHomeItems(batch)
        }
    }

    fun removeItemFromDock(itemId: Long, isLandscape: Boolean) {
        viewModelScope.launch {
            val item = dao.getHomeItemById(itemId) ?: return@launch
            val updated = item.copy(inDockLandscape = false, inDockPortrait = false)
            val stillReferenced = updated.portraitPageId != null || updated.landscapePageId != null
            if (stillReferenced) {
                dao.updateHomeItem(updated)
            } else {
                dao.deleteHomeItem(updated)
            }
            showToast(tr("Quitado del dock", "Removed from dock"), StatusToastKind.INFO)
        }
    }

    fun removeHomeItem(itemId: Long, isLandscape: Boolean) {
        viewModelScope.launch {
            val item = dao.getHomeItemById(itemId) ?: return@launch
            val independent = _uiState.value.settings.independentHomeLayouts

            if (!independent && item.type == ItemType.WIDGET_SYSTEM && item.appWidgetId != null) {
                widgetHostManager.deleteWidgetId(item.appWidgetId)
                dao.deleteHomeItem(item)
                showToast(tr("Widget eliminado", "Widget removed"), StatusToastKind.INFO)
                return@launch
            }
            if (!independent && ItemType.isBuiltInWidget(item.type)) {
                dao.deleteHomeItem(item)
                if (item.type == ItemType.WIDGET_MUSIC_TRANSPARENT) {
                    updateSettings { it.withoutTransparentMusicConfig(item.id) }
                }
                val msg = when (item.type) {
                    ItemType.WIDGET_CLOCK_DEPTH -> tr("Widget de hora eliminado", "Clock widget removed")
                    ItemType.WIDGET_BLUETOOTH -> tr("Widget Bluetooth eliminado", "Bluetooth widget removed")
                    else -> tr("Widget de música eliminado", "Music widget removed")
                }
                showToast(msg, StatusToastKind.INFO)
                return@launch
            }

            val updated = if (isLandscape) {
                item.copy(landscapePageId = null, inDockLandscape = false)
            } else {
                item.copy(portraitPageId = null, inDockPortrait = false)
            }
            val stillReferenced = updated.portraitPageId != null || updated.landscapePageId != null ||
                updated.inDockPortrait || updated.inDockLandscape

            if (!stillReferenced) {
                if (item.type == ItemType.WIDGET_SYSTEM && item.appWidgetId != null) {
                    widgetHostManager.deleteWidgetId(item.appWidgetId)
                }
                if (item.type == ItemType.WIDGET_MUSIC_TRANSPARENT) {
                    updateSettings { it.withoutTransparentMusicConfig(item.id) }
                }
                dao.deleteHomeItem(updated)
            } else {
                dao.updateHomeItem(updated)
            }

            val msg = when (item.type) {
                ItemType.WIDGET_SYSTEM -> tr("Widget eliminado", "Widget removed")
                ItemType.WIDGET_CLOCK_DEPTH -> tr("Widget de hora eliminado", "Clock widget removed")
                ItemType.WIDGET_BLUETOOTH -> tr("Widget Bluetooth eliminado", "Bluetooth widget removed")
                else -> if (ItemType.isMusicWidget(item.type)) {
                    tr("Widget de música eliminado", "Music widget removed")
                } else {
                    tr("Eliminado de la pantalla", "Removed from screen")
                }
            }
            showToast(msg, StatusToastKind.INFO)
        }
    }

    fun mergeItemsIntoFolder(sourceItemId: Long, targetItemId: Long, isLandscape: Boolean) {
        if (sourceItemId == targetItemId) return
        viewModelScope.launch {
            val source = dao.getHomeItemById(sourceItemId) ?: return@launch
            val target = dao.getHomeItemById(targetItemId) ?: return@launch
            if (source.type != ItemType.APP || source.packageName == null) return@launch
            val independent = _uiState.value.settings.independentHomeLayouts

            suspend fun clearOrDeleteSource() {
                if (independent) {
                    val trimmed = if (isLandscape) {
                        source.copy(landscapePageId = null, inDockLandscape = false)
                    } else {
                        source.copy(portraitPageId = null, inDockPortrait = false)
                    }
                    val keep = trimmed.portraitPageId != null || trimmed.landscapePageId != null ||
                        trimmed.inDockPortrait || trimmed.inDockLandscape
                    if (keep) dao.updateHomeItem(trimmed) else dao.deleteHomeItem(source)
                } else {
                    dao.deleteHomeItem(source)
                }
            }

            if (target.type == ItemType.FOLDER && target.folderId != null) {
                val existing = dao.getFolderItemsOnce(target.folderId)
                if (existing.none { it.packageName == source.packageName }) {
                    dao.insertFolderItem(
                        FolderItemEntity(
                            folderId = target.folderId,
                            packageName = source.packageName,
                            className = source.className,
                            orderIndex = existing.size
                        )
                    )
                }
                clearOrDeleteSource()
                val folderName = _uiState.value.folders.firstOrNull { it.id == target.folderId }?.name ?: tr("Carpeta", "Folder")
                showToast(tr("Añadido a \"$folderName\"", "Added to \"$folderName\""), StatusToastKind.FOLDER)
            } else if (target.type == ItemType.APP && target.packageName != null) {
                val folderId = dao.insertFolder(
                    FolderEntity(
                        name = tr("Nueva carpeta", "New folder"),
                        location = FolderLocation.HOME,
                        backdropBrightness = 0.25f,
                        gridColumns = 3,
                        gridRows = 3,
                        colorTag = "sage"
                    )
                )
                dao.insertFolderItem(
                    FolderItemEntity(
                        folderId = folderId,
                        packageName = target.packageName,
                        className = target.className,
                        orderIndex = 0
                    )
                )
                dao.insertFolderItem(
                    FolderItemEntity(
                        folderId = folderId,
                        packageName = source.packageName,
                        className = source.className,
                        orderIndex = 1
                    )
                )
                val targetHasOtherSide = if (isLandscape) {
                    target.portraitPageId != null || target.inDockPortrait
                } else {
                    target.landscapePageId != null || target.inDockLandscape
                }
                if (independent && targetHasOtherSide) {
                    val keptApp = if (isLandscape) {
                        target.copy(landscapePageId = null, inDockLandscape = false)
                    } else {
                        target.copy(portraitPageId = null, inDockPortrait = false)
                    }
                    dao.updateHomeItem(keptApp)
                    val newFolderItem = if (isLandscape) {
                        HomeItemEntity(
                            type = ItemType.FOLDER,
                            landscapePageId = target.landscapePageId,
                            landscapeCol = target.landscapeCol,
                            landscapeRow = target.landscapeRow,
                            folderId = folderId
                        )
                    } else {
                        HomeItemEntity(
                            type = ItemType.FOLDER,
                            portraitPageId = target.portraitPageId,
                            portraitCol = target.portraitCol,
                            portraitRow = target.portraitRow,
                            folderId = folderId
                        )
                    }
                    dao.insertHomeItem(newFolderItem)
                } else {
                    dao.updateHomeItem(
                        target.copy(
                            type = ItemType.FOLDER,
                            packageName = null,
                            className = null,
                            folderId = folderId
                        )
                    )
                }
                clearOrDeleteSource()
                showToast(tr("Carpeta creada", "Folder created"), StatusToastKind.FOLDER)
            }
        }
    }

    // ---- Widgets ----

    fun addMusicWidget(musicWidgetType: String, pageId: Long, isLandscape: Boolean) {
        viewModelScope.launch {
            val state = _uiState.value
            val independent = state.settings.independentHomeLayouts
            val cols = if (isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
            val rows = if (isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
            val (prefX, prefY, label) = when (musicWidgetType) {
                ItemType.WIDGET_CLOCK_DEPTH -> Triple(4, 2, tr("Widget de hora profunda añadido", "Depth clock widget added"))
                ItemType.WIDGET_BLUETOOTH -> Triple(2, 1, tr("Widget Bluetooth añadido", "Bluetooth widget added"))
                ItemType.WIDGET_MUSIC_WIDE -> Triple(4, 2, tr("Widget horizontal añadido", "Wide music widget added"))
                ItemType.WIDGET_MUSIC_SHELF -> Triple(4, 2, tr("Estante musical añadido", "Music shelf added"))
                ItemType.WIDGET_MUSIC_SLIM -> Triple(4, 1, tr("Barra de música añadida", "Music bar added"))
                ItemType.WIDGET_MUSIC_COVER -> Triple(2, 2, tr("Carátula de música añadida", "Music cover added"))
                ItemType.WIDGET_MUSIC_CONTROLS -> Triple(3, 1, tr("Controles de música añadidos", "Music controls added"))
                ItemType.WIDGET_MUSIC_INFO -> Triple(3, 1, tr("Widget de carátula e info añadido", "Cover & info widget added"))
                ItemType.WIDGET_MUSIC_TRANSPARENT -> Triple(3, 1, tr("Widget transparente añadido", "Transparent widget added"))
                else -> Triple(2, 2, tr("Widget cuadrado añadido", "Square widget added"))
            }
            val defaultSendToBack = musicWidgetType == ItemType.WIDGET_CLOCK_DEPTH
            val spanX = minOf(prefX, cols)
            val spanY = minOf(prefY, rows)
            val allItems = dao.getHomeItemsOnce()
            val (actualPageId, free) = findFreeCellAcrossPagesOrCreate(
                allItems, pageId, spanX, spanY, cols, rows, isLandscape, independentMode = independent
            )

            val item = if (independent) {
                if (isLandscape) {
                    HomeItemEntity(
                        type = musicWidgetType,
                        landscapePageId = actualPageId,
                        landscapeCol = free.first,
                        landscapeRow = free.second,
                        landscapeSpanX = spanX,
                        landscapeSpanY = spanY,
                        portraitPageId = null,
                        sendToBack = defaultSendToBack
                    )
                } else {
                    HomeItemEntity(
                        type = musicWidgetType,
                        portraitPageId = actualPageId,
                        portraitCol = free.first,
                        portraitRow = free.second,
                        portraitSpanX = spanX,
                        portraitSpanY = spanY,
                        landscapePageId = null,
                        sendToBack = defaultSendToBack
                    )
                }
            } else {
                val otherPages = state.pagesForOrientation(!isLandscape)
                val preferredOtherPage = otherPages.firstOrNull { it.id == actualPageId }?.id
                    ?: otherPages.firstOrNull()?.id
                    ?: actualPageId
                val otherCols = if (!isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
                val otherRows = if (!isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
                val otherSpanX = minOf(prefX, otherCols)
                val otherSpanY = minOf(prefY, otherRows)
                val (otherPageId, otherFree) = findFreeCellAcrossPagesOrCreate(
                    allItems, preferredOtherPage, otherSpanX, otherSpanY, otherCols, otherRows, !isLandscape, independentMode = false
                )

                if (isLandscape) {
                    HomeItemEntity(
                        type = musicWidgetType,
                        landscapePageId = actualPageId,
                        landscapeCol = free.first,
                        landscapeRow = free.second,
                        landscapeSpanX = spanX,
                        landscapeSpanY = spanY,
                        portraitPageId = otherPageId,
                        portraitCol = otherFree.first,
                        portraitRow = otherFree.second,
                        portraitSpanX = otherSpanX,
                        portraitSpanY = otherSpanY,
                        sendToBack = defaultSendToBack
                    )
                } else {
                    HomeItemEntity(
                        type = musicWidgetType,
                        portraitPageId = actualPageId,
                        portraitCol = free.first,
                        portraitRow = free.second,
                        portraitSpanX = spanX,
                        portraitSpanY = spanY,
                        landscapePageId = otherPageId,
                        landscapeCol = otherFree.first,
                        landscapeRow = otherFree.second,
                        landscapeSpanX = otherSpanX,
                        landscapeSpanY = otherSpanY,
                        sendToBack = defaultSendToBack
                    )
                }
            }
            dao.insertHomeItem(item)
            showToast(label, StatusToastKind.WIDGET)
        }
    }

    fun changeMusicWidgetType(
        itemId: Long,
        newType: String,
        spanX: Int,
        spanY: Int,
        isLandscape: Boolean,
        transparentConfig: com.example.data.preferences.TransparentMusicConfig? = null
    ) {
        viewModelScope.launch {
            val item = dao.getHomeItemById(itemId) ?: return@launch
            val state = _uiState.value
            val cols = if (isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
            val rows = if (isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
            val sx = spanX.coerceIn(1, cols)
            val sy = spanY.coerceIn(1, rows)
            val hasOtherOrientation = if (isLandscape) item.portraitPageId != null else item.landscapePageId != null

            val targetItemId: Long
            if (state.settings.independentHomeLayouts && hasOtherOrientation) {
                val keptOther = if (isLandscape) item.copy(landscapePageId = null) else item.copy(portraitPageId = null)
                dao.updateHomeItem(keptOther)
                val splitItem = if (isLandscape) {
                    HomeItemEntity(
                        type = newType,
                        landscapePageId = item.landscapePageId,
                        landscapeCol = item.landscapeCol.coerceAtMost((cols - sx).coerceAtLeast(0)),
                        landscapeRow = item.landscapeRow.coerceAtMost((rows - sy).coerceAtLeast(0)),
                        landscapeSpanX = sx,
                        landscapeSpanY = sy
                    )
                } else {
                    HomeItemEntity(
                        type = newType,
                        portraitPageId = item.portraitPageId,
                        portraitCol = item.portraitCol.coerceAtMost((cols - sx).coerceAtLeast(0)),
                        portraitRow = item.portraitRow.coerceAtMost((rows - sy).coerceAtLeast(0)),
                        portraitSpanX = sx,
                        portraitSpanY = sy
                    )
                }
                targetItemId = dao.insertHomeItem(splitItem)
            } else {
                val updated = if (isLandscape) {
                    item.copy(
                        type = newType,
                        landscapeSpanX = sx,
                        landscapeSpanY = sy,
                        landscapeCol = item.landscapeCol.coerceAtMost((cols - sx).coerceAtLeast(0)),
                        landscapeRow = item.landscapeRow.coerceAtMost((rows - sy).coerceAtLeast(0))
                    )
                } else {
                    item.copy(
                        type = newType,
                        portraitSpanX = sx,
                        portraitSpanY = sy,
                        portraitCol = item.portraitCol.coerceAtMost((cols - sx).coerceAtLeast(0)),
                        portraitRow = item.portraitRow.coerceAtMost((rows - sy).coerceAtLeast(0))
                    )
                }
                dao.updateHomeItem(updated)
                targetItemId = itemId
            }
            if (newType == ItemType.WIDGET_MUSIC_TRANSPARENT && transparentConfig != null) {
                updateSettings { s -> s.withTransparentMusicConfig(targetItemId) { transparentConfig } }
            }
            repairOverlappingItems(state.settings, pinnedItemId = targetItemId, onlyOrientationIsLandscape = isLandscape)
            showToast(tr("Widget actualizado", "Widget updated"), StatusToastKind.WIDGET)
        }
    }

    fun addSystemWidget(
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        spanX: Int,
        spanY: Int,
        pageId: Long,
        isLandscape: Boolean
    ) {
        viewModelScope.launch {
            val state = _uiState.value
            val independent = state.settings.independentHomeLayouts
            val cols = if (isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
            val rows = if (isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
            val sx = spanX.coerceIn(1, cols)
            val sy = spanY.coerceIn(1, rows)
            val allItems = dao.getHomeItemsOnce()
            val (actualPageId, free) = findFreeCellAcrossPagesOrCreate(
                allItems, pageId, sx, sy, cols, rows, isLandscape, independentMode = independent
            )

            val item = if (independent) {
                if (isLandscape) {
                    HomeItemEntity(
                        type = ItemType.WIDGET_SYSTEM,
                        landscapePageId = actualPageId,
                        landscapeCol = free.first,
                        landscapeRow = free.second,
                        landscapeSpanX = sx,
                        landscapeSpanY = sy,
                        portraitPageId = null,
                        appWidgetId = appWidgetId
                    )
                } else {
                    HomeItemEntity(
                        type = ItemType.WIDGET_SYSTEM,
                        portraitPageId = actualPageId,
                        portraitCol = free.first,
                        portraitRow = free.second,
                        portraitSpanX = sx,
                        portraitSpanY = sy,
                        landscapePageId = null,
                        appWidgetId = appWidgetId
                    )
                }
            } else {
                val otherPages = state.pagesForOrientation(!isLandscape)
                val preferredOtherPage = otherPages.firstOrNull { it.id == actualPageId }?.id
                    ?: otherPages.firstOrNull()?.id
                    ?: actualPageId
                val otherCols = if (!isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait
                val otherRows = if (!isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait
                val otherSx = sx.coerceIn(1, otherCols)
                val otherSy = sy.coerceIn(1, otherRows)
                val (otherPageId, otherFree) = findFreeCellAcrossPagesOrCreate(
                    allItems, preferredOtherPage, otherSx, otherSy, otherCols, otherRows, !isLandscape, independentMode = false
                )

                if (isLandscape) {
                    HomeItemEntity(
                        type = ItemType.WIDGET_SYSTEM,
                        landscapePageId = actualPageId,
                        landscapeCol = free.first,
                        landscapeRow = free.second,
                        landscapeSpanX = sx,
                        landscapeSpanY = sy,
                        portraitPageId = otherPageId,
                        portraitCol = otherFree.first,
                        portraitRow = otherFree.second,
                        portraitSpanX = otherSx,
                        portraitSpanY = otherSy,
                        appWidgetId = appWidgetId
                    )
                } else {
                    HomeItemEntity(
                        type = ItemType.WIDGET_SYSTEM,
                        portraitPageId = actualPageId,
                        portraitCol = free.first,
                        portraitRow = free.second,
                        portraitSpanX = sx,
                        portraitSpanY = sy,
                        landscapePageId = otherPageId,
                        landscapeCol = otherFree.first,
                        landscapeRow = otherFree.second,
                        landscapeSpanX = otherSx,
                        landscapeSpanY = otherSy,
                        appWidgetId = appWidgetId
                    )
                }
            }
            dao.insertHomeItem(item)
            val name = runCatching { info.loadLabel(context.packageManager) }.getOrDefault("Widget")
            showToast(tr("Widget \"$name\" añadido", "Widget \"$name\" added"), StatusToastKind.WIDGET)
        }
    }

    fun resizeWidgetItem(itemId: Long, spanX: Int, spanY: Int, isLandscape: Boolean) {
        viewModelScope.launch {
            val item = dao.getHomeItemById(itemId) ?: return@launch
            val state = _uiState.value
            val cols = (if (isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait).coerceAtLeast(1)
            val rows = (if (isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait).coerceAtLeast(1)
            val curSx = if (isLandscape) item.landscapeSpanX else item.portraitSpanX
            val curSy = if (isLandscape) item.landscapeSpanY else item.portraitSpanY
            val minSpan = com.example.service.computeWidgetMinSpan(
                itemType = item.type,
                appWidgetId = item.appWidgetId,
                currentSpanX = curSx,
                currentSpanY = curSy,
                maxCols = cols,
                maxRows = rows,
                widgetHostManager = widgetHostManager,
                density = context.resources.displayMetrics.density
            )
            val minX = minSpan.minSpanX.coerceIn(1, cols)
            val minY = minSpan.minSpanY.coerceIn(1, rows)
            val sx = spanX.coerceIn(minX, cols)
            val sy = spanY.coerceIn(minY, rows)
            val updated = if (isLandscape) {
                item.copy(
                    landscapeSpanX = sx,
                    landscapeSpanY = sy,
                    landscapeCol = item.landscapeCol.coerceIn(0, (cols - sx).coerceAtLeast(0)),
                    landscapeRow = item.landscapeRow.coerceIn(0, (rows - sy).coerceAtLeast(0))
                )
            } else {
                item.copy(
                    portraitSpanX = sx,
                    portraitSpanY = sy,
                    portraitCol = item.portraitCol.coerceIn(0, (cols - sx).coerceAtLeast(0)),
                    portraitRow = item.portraitRow.coerceIn(0, (rows - sy).coerceAtLeast(0))
                )
            }
            dao.updateHomeItem(updated)
            repairOverlappingItems(state.settings, pinnedItemId = itemId, onlyOrientationIsLandscape = isLandscape)
            showToast(tr("Tamaño ajustado: ${sx}×${sy}", "Size updated: ${sx}×${sy}"), StatusToastKind.WIDGET)
        }
    }

    fun updateWidgetBounds(
        itemId: Long,
        col: Int,
        row: Int,
        spanX: Int,
        spanY: Int,
        isLandscape: Boolean
    ) {
        viewModelScope.launch {
            val item = dao.getHomeItemById(itemId) ?: return@launch
            val state = _uiState.value
            val cols = (if (isLandscape) state.settings.homeColsLandscape else state.settings.homeColsPortrait).coerceAtLeast(1)
            val rows = (if (isLandscape) state.settings.homeRowsLandscape else state.settings.homeRowsPortrait).coerceAtLeast(1)
            val curSx = if (isLandscape) item.landscapeSpanX else item.portraitSpanX
            val curSy = if (isLandscape) item.landscapeSpanY else item.portraitSpanY
            val minSpan = com.example.service.computeWidgetMinSpan(
                itemType = item.type,
                appWidgetId = item.appWidgetId,
                currentSpanX = curSx,
                currentSpanY = curSy,
                maxCols = cols,
                maxRows = rows,
                widgetHostManager = widgetHostManager,
                density = context.resources.displayMetrics.density
            )
            val minX = minSpan.minSpanX.coerceIn(1, cols)
            val minY = minSpan.minSpanY.coerceIn(1, rows)
            val sx = spanX.coerceIn(minX, cols)
            val sy = spanY.coerceIn(minY, rows)
            val c = col.coerceIn(0, (cols - sx).coerceAtLeast(0))
            val r = row.coerceIn(0, (rows - sy).coerceAtLeast(0))
            val updated = if (isLandscape) {
                item.copy(
                    landscapeCol = c,
                    landscapeRow = r,
                    landscapeSpanX = sx,
                    landscapeSpanY = sy
                )
            } else {
                item.copy(
                    portraitCol = c,
                    portraitRow = r,
                    portraitSpanX = sx,
                    portraitSpanY = sy
                )
            }
            dao.updateHomeItem(updated)
            repairOverlappingItems(state.settings, pinnedItemId = itemId, onlyOrientationIsLandscape = isLandscape)
        }
    }

    fun toggleWidgetSendToBack(itemId: Long) {
        viewModelScope.launch {
            val item = dao.getHomeItemById(itemId) ?: return@launch
            if (!ItemType.isAnyWidget(item.type)) return@launch
            val next = !item.sendToBack
            dao.updateItemSendToBack(itemId, next)
            showToast(
                if (next) tr("Widget enviado al fondo", "Widget sent to back") else tr("Widget traído al frente", "Widget brought to front"),
                StatusToastKind.WIDGET
            )
        }
    }

    // ---- Folders Management ----

    fun updateFolder(folder: FolderEntity) {
        viewModelScope.launch {
            dao.updateFolder(folder)
            showToast(tr("Carpeta actualizada", "Folder updated"), StatusToastKind.FOLDER)
        }
    }

    fun toggleDockSeparatorFolder(folderId: Long) {
        viewModelScope.launch {
            preferences.update { cur ->
                val exists = folderId in cur.dockSeparatorFolderIds
                val nextIds = if (exists) {
                    cur.dockSeparatorFolderIds - folderId
                } else {
                    (cur.dockSeparatorFolderIds + folderId).distinct()
                }
                cur.copy(
                    dockSeparatorEnabled = if (nextIds.isNotEmpty()) true else cur.dockSeparatorEnabled,
                    dockSeparatorFolderIds = nextIds
                )
            }
        }
    }

    fun createDockSeparatorFolder(
        name: String,
        colorTag: String = "sage",
        fillBackground: Boolean = false
    ) {
        val clean = name.trim().ifEmpty { "Dock" }
        viewModelScope.launch {
            val folderId = dao.insertFolder(
                FolderEntity(
                    name = clean,
                    location = FolderLocation.DOCK,
                    backdropBrightness = 0.25f,
                    gridColumns = 3,
                    gridRows = 3,
                    colorTag = colorTag,
                    fillBackground = fillBackground,
                    orderIndex = _uiState.value.folders.count { it.location == FolderLocation.DOCK }
                )
            )
            preferences.update { cur ->
                cur.copy(
                    dockSeparatorEnabled = true,
                    dockSeparatorFolderIds = (cur.dockSeparatorFolderIds + folderId).distinct()
                )
            }
            showToast(tr("Carpeta \"$clean\" añadida al dock", "Folder \"$clean\" added to dock"), StatusToastKind.FOLDER)
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            val homeItem = dao.getHomeItemByFolderId(folderId)
            if (homeItem != null) dao.deleteHomeItem(homeItem)
            dao.deleteFolderById(folderId)
            preferences.update { cur ->
                if (folderId in cur.dockSeparatorFolderIds) {
                    cur.copy(dockSeparatorFolderIds = cur.dockSeparatorFolderIds.filter { it != folderId })
                } else cur
            }
            showToast(tr("Carpeta eliminada", "Folder removed"), StatusToastKind.INFO)
        }
    }

    fun addAppToFolder(folderId: Long, packageName: String, className: String?) {
        viewModelScope.launch {
            val existing = dao.getFolderItemsOnce(folderId)
            if (existing.any { it.packageName == packageName }) return@launch
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    packageName = packageName,
                    className = className,
                    orderIndex = existing.size
                )
            )
            val folderName = _uiState.value.folders.firstOrNull { it.id == folderId }?.name ?: tr("Carpeta", "Folder")
            showToast(tr("Añadido a \"$folderName\"", "Added to \"$folderName\""), StatusToastKind.FOLDER)
        }
    }

    fun mergeDrawerAppsIntoFolder(
        sourcePackage: String,
        sourceClassName: String?,
        targetPackage: String,
        targetClassName: String?
    ) {
        if (sourcePackage == targetPackage) return
        viewModelScope.launch {
            val folderId = dao.insertFolder(
                FolderEntity(
                    name = tr("Nueva carpeta", "New folder"),
                    location = FolderLocation.DRAWER,
                    backdropBrightness = 0.25f,
                    gridColumns = 3,
                    gridRows = 3,
                    colorTag = "sage",
                    orderIndex = _uiState.value.folders.count { it.location == FolderLocation.DRAWER }
                )
            )
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    packageName = targetPackage,
                    className = targetClassName,
                    orderIndex = 0
                )
            )
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    packageName = sourcePackage,
                    className = sourceClassName,
                    orderIndex = 1
                )
            )
            showToast(tr("Carpeta creada en el cajón", "Folder created in drawer"), StatusToastKind.FOLDER)
        }
    }

    fun removeAppFromFolder(folderId: Long, packageName: String) {
        viewModelScope.launch {
            dao.removeAppFromFolder(folderId, packageName)
            val installedPkgs = _uiState.value.installedApps.map { it.packageName }.toSet()
            val remaining = dao.getFolderItemsOnce(folderId)
            val stillValid = if (installedPkgs.isEmpty()) remaining else remaining.filter { it.packageName in installedPkgs }
            if (stillValid.isEmpty()) {
                dao.deleteHomeItemsByFolderId(folderId)
                dao.deleteFolderById(folderId)
                preferences.update { cur ->
                    if (folderId in cur.dockSeparatorFolderIds) {
                        cur.copy(dockSeparatorFolderIds = cur.dockSeparatorFolderIds.filter { it != folderId })
                    } else cur
                }
                showToast(tr("Carpeta vacía eliminada", "Empty folder removed"), StatusToastKind.INFO)
            }
        }
    }

    private suspend fun cleanupEmptyFolders(installedPackages: Set<String>? = null) {
        val folders = dao.observeFolders().first()
        if (folders.isEmpty()) return
        val dockPinnedIds = _uiState.value.settings.dockSeparatorFolderIds.toSet()
        val allFolderItems = dao.observeFolderItems().first().groupBy { it.folderId }
        val validSet = installedPackages ?: _uiState.value.installedApps.map { it.packageName }.toSet()
        for (folder in folders) {
            if (folder.location == FolderLocation.DOCK || folder.id in dockPinnedIds) continue
            val items = allFolderItems[folder.id].orEmpty()
            val hasAnyValidApp = if (validSet.isEmpty()) items.isNotEmpty() else items.any { it.packageName in validSet }
            if (!hasAnyValidApp) {
                dao.deleteHomeItemsByFolderId(folder.id)
                dao.deleteFolderById(folder.id)
            }
        }
    }

    // ---- Icon Editor & Hidden Apps ----

    fun updateAppOverride(
        packageName: String,
        customLabel: String?,
        customShape: IconShapeType?,
        isHidden: Boolean
    ) {
        viewModelScope.launch {
            val existing = dao.getAppOverride(packageName)
            val updated = (existing ?: AppOverrideEntity(packageName = packageName)).copy(
                customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                customShape = customShape?.name,
                isHidden = isHidden
            )
            dao.upsertAppOverride(updated)
            showToast(tr("Icono actualizado", "Icon updated"), StatusToastKind.SUCCESS)
        }
    }

    fun toggleAppHidden(packageName: String) {
        viewModelScope.launch {
            val existing = dao.getAppOverride(packageName)
            val nextHidden = !(existing?.isHidden ?: false)
            val updated = (existing ?: AppOverrideEntity(packageName = packageName)).copy(
                isHidden = nextHidden
            )
            dao.upsertAppOverride(updated)
            showToast(
                if (nextHidden) tr("Aplicación ocultada", "App hidden") else tr("Aplicación visible de nuevo", "App visible again"),
                StatusToastKind.INFO
            )
        }
    }

    fun setIconPack(packageName: String?) {
        viewModelScope.launch {
            iconPackManager.loadIconPack(packageName)
            appsRepository.clearIconCache(packageName)
            preferences.update { it.copy(iconPackPackage = packageName) }
            val name = _uiState.value.iconPacks.firstOrNull { it.packageName == packageName }?.label
                ?: tr("Predeterminados", "Default")
            showToast(tr("Iconos: $name", "Icons: $name"), StatusToastKind.SUCCESS)
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val settings: A,
    val pages: B,
    val homeItems: C,
    val folders: D,
    val folderItems: E
)
