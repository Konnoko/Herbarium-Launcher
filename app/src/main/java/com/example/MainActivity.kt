package com.example

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.PageOrientation
import com.example.data.preferences.ActionToastPosition
import com.example.data.preferences.ResumeBlurMode
import com.example.data.preferences.ScreenOrientationMode
import com.example.data.preferences.WallpaperMode
import com.example.service.SeedbedAccessibilityService
import com.example.ui.components.AppIconTile
import com.example.ui.components.FloatingIconContextMenu
import com.example.ui.components.FloatingIconMenuRequest
import com.example.ui.components.FloatingWidgetContextMenu
import com.example.ui.components.FloatingWidgetMenuRequest
import com.example.ui.components.HerbariumLaunchOverlay
import com.example.ui.components.IconMenuSource
import com.example.ui.components.StatusPillToast
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.screens.AppDrawerOverlay
import com.example.ui.screens.BluetoothDevicesSheet
import com.example.ui.screens.ClockMaskEditorOverlay
import com.example.ui.screens.DepthClockConfigSheet
import com.example.ui.screens.FolderEditorSheet
import com.example.ui.screens.FolderOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IconEditorSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.WidgetPickerSheet
import com.example.ui.screens.WidgetResizeSheet
import com.example.ui.state.IconZone
import com.example.ui.state.ResolvedApp
import com.example.ui.state.SeedbedViewModel
import com.example.ui.state.StatusToastKind
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.SeedbedTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.rememberWallpaperAccentPalette
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val viewModel: SeedbedViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFormat(PixelFormat.TRANSLUCENT)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            if (Build.VERSION.SDK_INT < 35) {
                @Suppress("DEPRECATION")
                window.isStatusBarContrastEnforced = false
            }
        }
        setContent {
            SeedbedLauncherRoot(
                viewModel = viewModel,
                activity = this,
                homeButtonResumeTrigger = homeButtonResumeTrigger.intValue
            )
        }
    }

    private val homeButtonResumeTrigger = androidx.compose.runtime.mutableIntStateOf(0)

    override fun onStart() {
        super.onStart()
        viewModel.widgetHostManager.startListening()
    }

    override fun onResume() {
        super.onResume()
        ensureWallpaperWindowAttached()
        viewModel.refreshSystemState()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            ensureWallpaperWindowAttached()
        }
    }

    private fun ensureWallpaperWindowAttached() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.decorView.post {
            window.decorView.requestApplyInsets()
            window.decorView.invalidate()
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetHostManager.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Standard launcher behavior when Home button is pressed: return to user's default Home Screen
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            homeButtonResumeTrigger.intValue += 1
            viewModel.triggerReturnToDefaultHome()
        }
    }
}

private data class PendingSystemWidget(
    val appWidgetId: Int,
    val info: AppWidgetProviderInfo,
    val spanX: Int,
    val spanY: Int,
    val pageId: Long,
    val isLandscape: Boolean
)

@Composable
private fun SeedbedLauncherRoot(
    viewModel: SeedbedViewModel,
    activity: Activity,
    homeButtonResumeTrigger: Int = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.settings.orientationMode) {
        val target = when (uiState.settings.orientationMode) {
            ScreenOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ScreenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ScreenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        if (activity.requestedOrientation != target) {
            activity.requestedOrientation = target
        }
    }

    // Keep transparent window + wallpaper surface active without calling setFormat repeatedly (avoids black surface recreation)
    LaunchedEffect(
        uiState.settings.wallpaperMode,
        uiState.settings.landscapeWallpaperMode,
        uiState.settings.separateLandscapeWallpaper,
        uiState.settings.themeMode
    ) {
        val window = activity.window
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            if (Build.VERSION.SDK_INT < 35) {
                @Suppress("DEPRECATION")
                window.isStatusBarContrastEnforced = false
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
    }

    val isDark = when (uiState.settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val accentPalette = rememberWallpaperAccentPalette(
            settings = uiState.settings,
            isLandscape = isLandscape,
            isDark = isDark
        )

        SeedbedTheme(
            themeMode = uiState.settings.themeMode,
            accentOverride = accentPalette,
            language = uiState.settings.appLanguage
        ) {
            LaunchedEffect(uiState.settings.hideStatusBar) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                controller.systemBarsBehavior =
                    androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (uiState.settings.hideStatusBar) {
                    controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                }
            }

            var showLaunchOverlay by remember { mutableStateOf(false) }
            var revealBlurTarget by remember { mutableStateOf(false) }
            var wasOnboardingActive by remember { mutableStateOf(false) }
            var checkedFirstLaunchOverlay by remember { mutableStateOf(false) }

            var wasStopped by remember { mutableStateOf(false) }
            var resumeBlurTrigger by remember { mutableStateOf(0) }
            var lastBlurTimeMs by remember { mutableStateOf(0L) }
            val latestResumeBlurMode by androidx.compose.runtime.rememberUpdatedState(
                uiState.settings.resumeBlurMode
            )
            val latestOnboardingCompleted by androidx.compose.runtime.rememberUpdatedState(
                uiState.settings.onboardingCompleted
            )
            val fireResumeBlur: () -> Unit = {
                val now = android.os.SystemClock.uptimeMillis()
                if (latestOnboardingCompleted &&
                    latestResumeBlurMode != ResumeBlurMode.OFF &&
                    now - lastBlurTimeMs > 250L
                ) {
                    lastBlurTimeMs = now
                    resumeBlurTrigger += 1
                }
            }

            LaunchedEffect(homeButtonResumeTrigger) {
                if (homeButtonResumeTrigger > 0) {
                    fireResumeBlur()
                }
            }

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE ||
                        event == androidx.lifecycle.Lifecycle.Event.ON_STOP
                    ) {
                        revealBlurTarget = false
                        wasStopped = true
                    } else if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        revealBlurTarget = false
                        if (uiState.settings.onboardingCompleted) {
                            showLaunchOverlay = false
                        }
                        if (wasStopped) {
                            wasStopped = false
                            fireResumeBlur()
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(uiState.settingsLoaded) {
                if (uiState.settingsLoaded && !checkedFirstLaunchOverlay) {
                    checkedFirstLaunchOverlay = true
                    if (!uiState.settings.onboardingCompleted && !uiState.settings.hasShownLaunchOverlay) {
                        showLaunchOverlay = true
                        revealBlurTarget = true
                        viewModel.updateSettings { it.copy(hasShownLaunchOverlay = true) }
                    }
                }
            }

            // Also apply a smooth blur-to-clear reveal right after finishing the initial setup guide
            LaunchedEffect(uiState.settingsLoaded, uiState.settings.onboardingCompleted) {
                if (uiState.settingsLoaded) {
                    if (!uiState.settings.onboardingCompleted) {
                        wasOnboardingActive = true
                    } else if (wasOnboardingActive) {
                        wasOnboardingActive = false
                        try {
                            revealBlurTarget = true
                            kotlinx.coroutines.delay(16L)
                        } finally {
                            revealBlurTarget = false
                        }
                    }
                }
            }

            // Resume blur: never runs during onboarding; supports CONTENT_ONLY (keeps wallpaper crisp) or FULL (blurs everything together)
            val resumeBlurMode = uiState.settings.resumeBlurMode
            val resumeBlurProgress = remember { Animatable(1f) }
            LaunchedEffect(resumeBlurTrigger, resumeBlurMode, uiState.settings.onboardingCompleted) {
                if (!uiState.settings.onboardingCompleted || resumeBlurMode == ResumeBlurMode.OFF) {
                    resumeBlurProgress.snapTo(1f)
                    return@LaunchedEffect
                }
                if (resumeBlurTrigger <= 0) return@LaunchedEffect
                resumeBlurProgress.snapTo(0f)
                kotlinx.coroutines.delay(90L)
                resumeBlurProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 620,
                        easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    )
                )
            }
            val resumeProgress = resumeBlurProgress.value.coerceIn(0f, 1f)
            val isResumeBlurring = uiState.settings.onboardingCompleted &&
                resumeBlurMode != ResumeBlurMode.OFF &&
                resumeProgress < 0.999f
            val resumeBlurDp = if (isResumeBlurring) ((1f - resumeProgress) * 26f).dp else 0.dp
            val resumeScale = if (isResumeBlurring) 1f + (1f - resumeProgress) * 0.025f else 1f
            val fullResumeBlurDp = if (resumeBlurMode == ResumeBlurMode.FULL) resumeBlurDp else 0.dp
            val fullResumeScale = if (resumeBlurMode == ResumeBlurMode.FULL) resumeScale else 1f
            val contentResumeBlurDp = if (resumeBlurMode == ResumeBlurMode.CONTENT_ONLY) resumeBlurDp else 0.dp
            val contentResumeScale = if (resumeBlurMode == ResumeBlurMode.CONTENT_ONLY) resumeScale else 1f
            val contentBlurMod = if (contentResumeBlurDp > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier
                    .blur(contentResumeBlurDp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                    .graphicsLayer {
                        scaleX = contentResumeScale
                        scaleY = contentResumeScale
                    }
            } else if (contentResumeBlurDp > 0.5.dp) {
                Modifier.graphicsLayer {
                    scaleX = contentResumeScale
                    scaleY = contentResumeScale
                    alpha = (0.35f + 0.65f * resumeProgress).coerceIn(0.35f, 1f)
                }
            } else {
                Modifier
            }

            val revealBlurDp by animateDpAsState(
                targetValue = if (revealBlurTarget) 24.dp else 0.dp,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                label = "post_launch_blur"
            )
            val revealScale by animateFloatAsState(
                targetValue = if (revealBlurTarget) 1.035f else 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                label = "post_launch_scale"
            )

            val combinedBlurDp = maxOf(revealBlurDp, fullResumeBlurDp)
            val combinedScale = maxOf(revealScale, fullResumeScale)

            Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (combinedBlurDp > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(combinedBlurDp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        } else Modifier
                    )
                    .graphicsLayer {
                        scaleX = combinedScale
                        scaleY = combinedScale
                    }
            ) {

            LaunchedEffect(
                isLandscape,
                uiState.settings.homeColsPortrait,
                uiState.settings.homeRowsPortrait,
                uiState.settings.homeColsLandscape,
                uiState.settings.homeRowsLandscape
            ) {
                viewModel.repairOverlapsForRotation()
            }

            var isDrawerOpen by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var showClockConfig by remember { mutableStateOf(false) }
            var showClockMaskEditor by remember { mutableStateOf(false) }
            var showClockAutoPreview by remember { mutableStateOf(false) }
            var clockMaskBounds by remember { mutableStateOf(Rect.Zero) }
            var clockMaskRootSize by remember { mutableStateOf(IntSize.Zero) }
            var clockEditorZoom by remember { mutableFloatStateOf(1f) }
            var clockEditorPan by remember { mutableStateOf(Offset.Zero) }
            var showBluetoothConfig by remember { mutableStateOf(false) }
            var widgetPickerTargetPageId by remember { mutableStateOf<Long?>(null) }
            var activeFolderId by remember { mutableStateOf<Long?>(null) }
            var editingFolder by remember { mutableStateOf<FolderEntity?>(null) }
            var editingAppPackage by remember { mutableStateOf<String?>(null) }
            var floatingIconMenu by remember { mutableStateOf<FloatingIconMenuRequest?>(null) }
            var floatingWidgetMenu by remember { mutableStateOf<FloatingWidgetMenuRequest?>(null) }
            var inlineResizeWidgetRequestId by remember { mutableStateOf<Long?>(null) }
            var resizingWidgetItem by remember { mutableStateOf<HomeItemEntity?>(null) }
            var currentPageId by remember { mutableLongStateOf(0L) }
            var dockBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
            var drawerDragOverDock by remember { mutableStateOf(false) }
            var drawerDragApp by remember { mutableStateOf<ResolvedApp?>(null) }
            var drawerDragPointer by remember { mutableStateOf<Offset?>(null) }
            var drawerDropPageId by remember { mutableStateOf<Long?>(null) }
            var drawerDropCol by remember { mutableIntStateOf(0) }
            var drawerDropRow by remember { mutableIntStateOf(0) }
            var drawerDropMergeItemId by remember { mutableStateOf<Long?>(null) }

            val clearDrawerDesktopDrag: () -> Unit = {
                drawerDragApp = null
                drawerDragPointer = null
                drawerDropPageId = null
                drawerDropCol = 0
                drawerDropRow = 0
                drawerDropMergeItemId = null
            }

            // Close overlays when returning to the default Home Screen via Home button
            LaunchedEffect(uiState.homeNavigationTick) {
                if (uiState.homeNavigationTick > 0) {
                    isDrawerOpen = false
                    activeFolderId = null
                    showSettings = false
                    showClockConfig = false
                    showClockMaskEditor = false
                    showClockAutoPreview = false
                    showBluetoothConfig = false
                    floatingIconMenu = null
                    floatingWidgetMenu = null
                    resizingWidgetItem = null
                    widgetPickerTargetPageId = null
                    editingFolder = null
                    editingAppPackage = null
                    clockEditorZoom = 1f
                    clockEditorPan = Offset.Zero
                }
            }

            // Reset mask editor cleanly if orientation switches between portrait & landscape
            LaunchedEffect(isLandscape) {
                if (showClockMaskEditor) {
                    showClockMaskEditor = false
                    clockEditorZoom = 1f
                    clockEditorPan = Offset.Zero
                }
            }

            // Close the folder overlay automatically if the folder is auto-deleted when emptied
            LaunchedEffect(activeFolderId, uiState.folders) {
                val id = activeFolderId
                if (id != null && uiState.folders.none { it.id == id }) {
                    activeFolderId = null
                }
            }

            val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    viewModel.refreshBluetooth()
                } else {
                    viewModel.showToast(
                        uiState.settings.appLanguage.tr("Permiso Bluetooth denegado", "Bluetooth permission denied"),
                        StatusToastKind.WARNING
                    )
                }
            }

            if (!uiState.settingsLoaded) {
                // Keep empty stage underneath while HerbariumLaunchOverlay plays on startup
            } else if (!uiState.settings.onboardingCompleted) {
                OnboardingScreen(
                    uiState = uiState,
                    onPreviewLanguage = { lang ->
                        viewModel.updateSettings { it.copy(appLanguage = lang) }
                    },
                    onPreviewTheme = { mode ->
                        viewModel.updateSettings { it.copy(themeMode = mode) }
                    },
                    onUpdateSettings = viewModel::updateSettings,
                    onRequestBluetoothPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            viewModel.refreshBluetooth()
                        }
                    },
                    onRefreshPermissions = {
                        viewModel.refreshSystemState()
                        viewModel.refreshBluetooth()
                    },
                    loadIcon = viewModel::getAppIcon,
                    getCachedIcon = viewModel::getCachedAppIcon,
                    onComplete = { language, themeMode, independentLayouts, separateWallpaper, dockPackages, homePackages ->
                        viewModel.completeOnboarding(
                            language = language,
                            themeMode = themeMode,
                            independentLayouts = independentLayouts,
                            separateWallpaper = separateWallpaper,
                            dockPackages = dockPackages,
                            homePackages = homePackages
                        )
                    }
                )
            } else {

            // Pending real Android system widget bind/configure flow
            var pendingWidget by remember { mutableStateOf<PendingSystemWidget?>(null) }

            val configureWidgetLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val pending = pendingWidget
                pendingWidget = null
                if (pending != null) {
                    if (result.resultCode == Activity.RESULT_OK) {
                        viewModel.addSystemWidget(
                            appWidgetId = pending.appWidgetId,
                            info = pending.info,
                            spanX = pending.spanX,
                            spanY = pending.spanY,
                            pageId = pending.pageId,
                            isLandscape = pending.isLandscape
                        )
                    } else {
                        viewModel.widgetHostManager.deleteWidgetId(pending.appWidgetId)
                    }
                }
            }

            val bindWidgetLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val pending = pendingWidget ?: return@rememberLauncherForActivityResult
                if (result.resultCode == Activity.RESULT_OK) {
                    if (pending.info.configure != null) {
                        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                            component = pending.info.configure
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
                        }
                        runCatching { configureWidgetLauncher.launch(cfgIntent) }
                            .onFailure {
                                viewModel.addSystemWidget(
                                    pending.appWidgetId,
                                    pending.info,
                                    pending.spanX,
                                    pending.spanY,
                                    pending.pageId,
                                    pending.isLandscape
                                )
                                pendingWidget = null
                            }
                    } else {
                        viewModel.addSystemWidget(
                            pending.appWidgetId,
                            pending.info,
                            pending.spanX,
                            pending.spanY,
                            pending.pageId,
                            pending.isLandscape
                        )
                        pendingWidget = null
                    }
                } else {
                    viewModel.widgetHostManager.deleteWidgetId(pending.appWidgetId)
                    pendingWidget = null
                }
            }

            // Root Home Launcher never closes on back press
            BackHandler(
                enabled = !isDrawerOpen && activeFolderId == null && !showSettings &&
                    !showClockConfig && !showClockMaskEditor && !showBluetoothConfig &&
                    floatingIconMenu == null && floatingWidgetMenu == null
            ) {
                // Intentionally consume back press on the Home Screen like a real launcher
            }

            val activeFolder = activeFolderId?.let { id -> uiState.folders.firstOrNull { it.id == id } }

            val zoomActive = showClockMaskEditor && (clockEditorZoom > 1.001f || clockEditorPan != Offset.Zero)
            val zoomPivotX = if (!clockMaskBounds.isEmpty && clockMaskRootSize.width > 0) {
                (clockMaskBounds.center.x / clockMaskRootSize.width.toFloat()).coerceIn(0f, 1f)
            } else 0.5f
            val zoomPivotY = if (!clockMaskBounds.isEmpty && clockMaskRootSize.height > 0) {
                (clockMaskBounds.center.y / clockMaskRootSize.height.toFloat()).coerceIn(0f, 1f)
            } else 0.35f

            Box(modifier = Modifier.fillMaxSize()) {
                // Zoomable desktop stage: scales BOTH WallpaperBackdrop AND HomeScreen together in 1:1 lockstep with the clock mask editor!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .graphicsLayer {
                            if (zoomActive) {
                                transformOrigin = TransformOrigin(zoomPivotX, zoomPivotY)
                                scaleX = clockEditorZoom
                                scaleY = clockEditorZoom
                                translationX = clockEditorPan.x
                                translationY = clockEditorPan.y
                            }
                        }
                ) {
                    // 1. Minimalist Notion Wallpaper / Custom Photo / Live System Wallpaper (independent per orientation + blur transition)
                    WallpaperBackdrop(
                    mode = uiState.settings.effectiveWallpaperMode(isLandscape),
                    wallpaperTone = uiState.settings.effectiveWallpaperTone(isLandscape),
                    toneIntensity = uiState.settings.effectiveSystemWallpaperDim(isLandscape),
                    customWallpaperPath = uiState.settings.effectiveCustomWallpaperPath(isLandscape),
                    customWallpaperVersion = uiState.settings.effectiveCustomWallpaperVersion(isLandscape),
                    enableBlurTransition = uiState.settings.wallpaperBlurTransition,
                    preloadOtherPath = if (uiState.settings.separateLandscapeWallpaper) {
                        uiState.settings.effectiveCustomWallpaperPath(!isLandscape)
                    } else null,
                    preloadOtherVersion = if (uiState.settings.separateLandscapeWallpaper) {
                        uiState.settings.effectiveCustomWallpaperVersion(!isLandscape)
                    } else 0L,
                    resumeBlurTrigger = 0
                )

                // 2. Advanced Home Screen + Dynamic Dock (blurred separately when ResumeBlurMode.CONTENT_ONLY)
                Box(modifier = Modifier.fillMaxSize().then(contentBlurMod)) {
                HomeScreen(
                    uiState = uiState,
                    isLandscape = isLandscape,
                    widgetHostManager = viewModel.widgetHostManager,
                    loadIcon = viewModel::getAppIcon,
                    onOpenDrawer = { isDrawerOpen = true },
                    onOpenSettings = { showSettings = true },
                    onAppClick = { app -> viewModel.launchApp(app.packageName, app.className) },
                    onFolderClick = { folder -> activeFolderId = folder.id },
                    onShowFloatingAppMenu = { item, app, bounds, fromDock ->
                        floatingIconMenu = FloatingIconMenuRequest(
                            app = app,
                            anchorBoundsInRoot = bounds,
                            source = if (fromDock) IconMenuSource.DOCK else IconMenuSource.HOME,
                            itemId = item.id
                        )
                    },
                    onShowFloatingWidgetMenu = { item, bounds ->
                        floatingWidgetMenu = FloatingWidgetMenuRequest(
                            item = item,
                            anchorBoundsInRoot = bounds
                        )
                    },
                    onEditFolder = { folder -> editingFolder = folder },
                    externalResizeWidgetId = inlineResizeWidgetRequestId,
                    onExternalResizeConsumed = { inlineResizeWidgetRequestId = null },
                    onClockWidgetBoundsChanged = { bounds, rootSize ->
                        if (!showClockMaskEditor) {
                            clockMaskBounds = bounds
                            clockMaskRootSize = rootSize
                        }
                    },
                    onOpenClockApp = {
                        val clockCfg = uiState.settings.effectiveClockConfig(isLandscape)
                        val opened = viewModel.appsRepository.openClockApp(clockCfg.tapAppPackage)
                        if (!opened) {
                            viewModel.showToast(
                                uiState.settings.appLanguage.tr("No se encontró app de reloj", "No clock app found"),
                                StatusToastKind.WARNING
                            )
                        }
                    },
                    onOpenCalendarApp = {
                        val clockCfg = uiState.settings.effectiveClockConfig(isLandscape)
                        val opened = viewModel.appsRepository.openCalendarApp(clockCfg.dateTapAppPackage)
                        if (!opened) {
                            viewModel.showToast(
                                uiState.settings.appLanguage.tr("No se encontró app de calendario", "No calendar app found"),
                                StatusToastKind.WARNING
                            )
                        }
                    },
                    isClockMaskEditing = showClockMaskEditor,
                    onOpenBluetoothConfig = { showBluetoothConfig = true },
                    onUpdateWidgetBounds = { itemId, col, row, sx, sy ->
                        viewModel.updateWidgetBounds(itemId, col, row, sx, sy, isLandscape)
                    },
                    onMoveItemToGrid = { itemId, pageId, col, row ->
                        viewModel.moveHomeItemToGrid(itemId, pageId, col, row, isLandscape)
                    },
                    onMoveItemToDock = { itemId, insertIdx ->
                        viewModel.moveHomeItemToDock(itemId, isLandscape, insertIdx)
                    },
                    onMergeIntoFolder = { srcId, tgtId ->
                        viewModel.mergeItemsIntoFolder(srcId, tgtId, isLandscape)
                    },
                    onRemoveItem = { itemId ->
                        viewModel.removeHomeItem(itemId, isLandscape)
                    },
                    onQuickAddPage = {
                        val orientation = if (uiState.settings.independentHomeLayouts) {
                            if (isLandscape) PageOrientation.LANDSCAPE else PageOrientation.PORTRAIT
                        } else {
                            PageOrientation.BOTH
                        }
                        val orientationCount = uiState.pagesForOrientation(isLandscape).size
                        val num = orientationCount + 1
                        val pageLabel = uiState.settings.appLanguage.tr("Página", "Page")
                        viewModel.addPage("$pageLabel $num", orientation)
                    },
                    onDockBoundsChanged = { dockBoundsInRoot = it },
                    externalDrawerDragOverDock = drawerDragOverDock,
                    externalDrawerDragPointer = drawerDragPointer,
                    onExternalDrawerDropTargetChanged = { pageId, col, row, mergeItemId ->
                        drawerDropPageId = pageId
                        drawerDropCol = col
                        drawerDropRow = row
                        drawerDropMergeItemId = mergeItemId
                    },
                    currentPageChanged = { currentPageId = it },
                    onDoubleTapLock = {
                        if (uiState.settings.doubleTapToLock) {
                            val locked = SeedbedAccessibilityService.lockScreen()
                            if (!locked) {
                                viewModel.showToast(
                                    uiState.settings.appLanguage.tr(
                                        "Activa Herbarium en Accesibilidad para bloquear",
                                        "Enable Herbarium in Accessibility to lock"
                                    ),
                                    StatusToastKind.INFO
                                )
                                SeedbedAccessibilityService.openAccessibilitySettings(activity)
                            }
                        }
                    },
                    onSwipeDownNotifications = {
                        if (uiState.settings.swipeDownNotifications) {
                            SeedbedAccessibilityService.expandNotifications(activity)
                        }
                    },
                    getCachedIcon = viewModel::getCachedAppIcon,
                    onReorderDockItem = { itemId, newIndex ->
                        viewModel.reorderDockItem(itemId, newIndex, isLandscape)
                    },
                    onOpenWidgets = {
                        val orientationPages = uiState.pagesForOrientation(isLandscape)
                        val fallbackPage = orientationPages.firstOrNull { it.id == currentPageId }?.id
                            ?: orientationPages.firstOrNull()?.id
                        if (fallbackPage != null) {
                            viewModel.refreshAvailableWidgets()
                            widgetPickerTargetPageId = fallbackPage
                        }
                    },
                    onSetDefaultHomePage = { page ->
                        viewModel.setDefaultHomePage(page, isLandscape)
                    }
                )
                }
                }

                // 3. Fast App Drawer Overlay (with direct drag-to-dock & drag-to-desktop!)
                AppDrawerOverlay(
                    visible = isDrawerOpen,
                    uiState = uiState,
                    isLandscape = isLandscape,
                    dockBoundsInRoot = dockBoundsInRoot,
                    loadIcon = viewModel::getAppIcon,
                    getCachedIcon = viewModel::getCachedAppIcon,
                    onClose = {
                        isDrawerOpen = false
                        clearDrawerDesktopDrag()
                    },
                    onLaunchApp = { app ->
                        isDrawerOpen = false
                        viewModel.launchApp(app.packageName, app.className)
                    },
                    onOpenAppActions = { app, bounds ->
                        floatingIconMenu = FloatingIconMenuRequest(
                            app = app,
                            anchorBoundsInRoot = bounds,
                            source = IconMenuSource.DRAWER
                        )
                    },
                    onDragAppToDock = { app ->
                        viewModel.addAppToDock(app.packageName, app.className, isLandscape)
                    },
                    onDrawerDragOverDockChanged = { over -> drawerDragOverDock = over },
                    onDesktopDragMove = { app, ptr ->
                        drawerDragApp = app
                        drawerDragPointer = ptr
                    },
                    onDesktopDragEnd = { app, _ ->
                        val mergeId = drawerDropMergeItemId
                        val targetPage = drawerDropPageId ?: currentPageId.takeIf { it > 0L }
                        val targetCol = drawerDropCol
                        val targetRow = drawerDropRow
                        clearDrawerDesktopDrag()
                        when {
                            mergeId != null -> {
                                viewModel.mergeDrawerAppWithHomeItem(
                                    packageName = app.packageName,
                                    className = app.className,
                                    targetHomeItemId = mergeId,
                                    isLandscape = isLandscape
                                )
                            }
                            targetPage != null -> {
                                viewModel.addAppToHomeAt(
                                    packageName = app.packageName,
                                    className = app.className,
                                    targetPageId = targetPage,
                                    targetCol = targetCol,
                                    targetRow = targetRow,
                                    isLandscape = isLandscape
                                )
                            }
                            else -> {
                                viewModel.addAppToHome(
                                    app.packageName,
                                    app.className,
                                    null,
                                    isLandscape
                                )
                            }
                        }
                    },
                    onDesktopDragCancel = {
                        clearDrawerDesktopDrag()
                    },
                    onMergeAppsIntoFolder = { src, tgt ->
                        viewModel.mergeDrawerAppsIntoFolder(
                            sourcePackage = src.packageName,
                            sourceClassName = src.className,
                            targetPackage = tgt.packageName,
                            targetClassName = tgt.className
                        )
                    },
                    onAddAppToFolder = { app, folderId ->
                        viewModel.addAppToFolder(folderId, app.packageName, app.className)
                    },
                    onFolderClick = { folder -> activeFolderId = folder.id },
                    onEditFolder = { folder -> editingFolder = folder },
                    onSaveDrawerOrder = { keys ->
                        viewModel.updateSettings { it.copy(drawerCustomOrder = keys) }
                    },
                    onSortDrawerAZ = { sortedKeys ->
                        viewModel.updateSettings {
                            it.copy(drawerSortAZ = true, drawerCustomOrder = sortedKeys)
                        }
                        viewModel.showToast(
                            uiState.settings.appLanguage.tr("Ordenado A/Z", "Sorted A/Z"),
                            StatusToastKind.INFO
                        )
                    }
                )

                // 4. Opened Folder Overlay (custom backdrop brightness & internal grid)
                FolderOverlay(
                    folder = activeFolder,
                    uiState = uiState,
                    loadIcon = viewModel::getAppIcon,
                    onDismiss = { activeFolderId = null },
                    onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.className) },
                    onRemoveAppFromFolder = { folderId, pkg -> viewModel.removeAppFromFolder(folderId, pkg) },
                    onAddAppToFolder = { folderId, pkg, cls -> viewModel.addAppToFolder(folderId, pkg, cls) },
                    onOpenFolderSettings = { folder -> editingFolder = folder }
                )

                // 5. Floating Action Status Pill Toast (top or emerging from behind the dock)
                val toastPosition = uiState.settings.actionToastPosition
                val visibleToast = if (uiState.settings.showActionToasts) uiState.statusToast else null
                val dockClearanceDp = if (isLandscape) {
                    (uiState.settings.dockHeightLandscape + uiState.settings.dockBottomOffsetLandscape + 2f).dp
                } else {
                    (uiState.settings.dockHeightPortrait + uiState.settings.dockBottomOffsetPortrait + 2f).dp
                }
                StatusPillToast(
                    toast = visibleToast,
                    onDismiss = viewModel::dismissToast,
                    position = toastPosition,
                    isLandscape = isLandscape,
                    modifier = if (toastPosition == ActionToastPosition.BOTTOM_DOCK) {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = dockClearanceDp)
                    } else {
                        Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 12.dp)
                    }
                )

                // 6. Floating Icon Context Menu anchored next to any long-pressed icon (HS / Dock / Drawer)
                FloatingIconContextMenu(
                    request = floatingIconMenu,
                    iconShape = floatingIconMenu?.let { req ->
                        val zone = when (req.source) {
                            IconMenuSource.DOCK -> IconZone.DOCK
                            IconMenuSource.DRAWER -> IconZone.DRAWER
                            IconMenuSource.HOME -> IconZone.HOME
                        }
                        uiState.effectiveShape(req.app.packageName, zone)
                    } ?: uiState.settings.effectiveShapeHome(),
                    iconPackKey = uiState.settings.iconPackPackage,
                    loadIcon = viewModel::getAppIcon,
                    onRestart = { app -> viewModel.restartApp(app.packageName, app.className) },
                    onEditIcon = { app -> editingAppPackage = app.packageName },
                    onToggleHidden = { app -> viewModel.toggleAppHidden(app.packageName) },
                    onUninstall = { app -> viewModel.appsRepository.requestUninstall(app.packageName) },
                    onAppInfo = { app -> viewModel.appsRepository.openAppInfo(app.packageName) },
                    onRemoveFromHome = { id -> viewModel.removeHomeItem(id, isLandscape) },
                    onRemoveFromDock = { id -> viewModel.removeItemFromDock(id, isLandscape) },
                    onAddToHome = { app ->
                        viewModel.addAppToHome(app.packageName, app.className, currentPageId.takeIf { it > 0L }, isLandscape)
                        isDrawerOpen = false
                    },
                    onAddToDock = { app ->
                        viewModel.addAppToDock(app.packageName, app.className, isLandscape)
                    },
                    onDismiss = { floatingIconMenu = null }
                )

                // 6b. Floating Widget Context Menu with descriptive labels matching icon menu
                FloatingWidgetContextMenu(
                    request = floatingWidgetMenu,
                    isLandscape = isLandscape,
                    onOpenClockMaskEditor = {
                        if (clockMaskBounds.isEmpty) {
                            floatingWidgetMenu?.anchorBoundsInRoot?.let { clockMaskBounds = it }
                        }
                        clockEditorZoom = 1f
                        clockEditorPan = Offset.Zero
                        showClockMaskEditor = true
                    },
                    onOpenClockConfig = { showClockConfig = true },
                    onOpenBluetoothConfig = { showBluetoothConfig = true },
                    onOpenWidgetStyleSheet = { item -> resizingWidgetItem = item },
                    onStartInlineResize = { item -> inlineResizeWidgetRequestId = item.id },
                    onToggleSendToBack = viewModel::toggleWidgetSendToBack,
                    onRemoveWidget = { itemId -> viewModel.removeHomeItem(itemId, isLandscape) },
                    onDismiss = { floatingWidgetMenu = null }
                )

                // 7. Floating drag ghost when dropping an app from the drawer onto the desktop
                val draggedApp = drawerDragApp
                val draggedPtr = drawerDragPointer
                if (draggedApp != null && draggedPtr != null) {
                    Box(
                        modifier = Modifier
                            .zIndex(99f)
                            .offset {
                                IntOffset(
                                    (draggedPtr.x - 84f).roundToInt(),
                                    (draggedPtr.y - 84f).roundToInt()
                                )
                            }
                            .scale(1.12f)
                    ) {
                        AppIconTile(
                            app = draggedApp,
                            shapeType = uiState.effectiveShape(draggedApp.packageName, IconZone.HOME),
                            iconPackKey = uiState.settings.iconPackPackage,
                            iconSize = uiState.settings.effectiveIconSizeHome().dp,
                            showLabel = false,
                            loadIcon = viewModel::getAppIcon,
                            getCachedIcon = viewModel::getCachedAppIcon
                        )
                    }
                }

                // 8. Real-time transparent Depth Clock Mask Editor overlay right over the live desktop
                if (showClockMaskEditor) {
                    ClockMaskEditorOverlay(
                        settings = uiState.settings,
                        isLandscape = isLandscape,
                        widgetBoundsInRoot = clockMaskBounds,
                        rootSizePx = clockMaskRootSize,
                        zoom = clockEditorZoom,
                        pan = clockEditorPan,
                        onZoomPanChanged = { z, p ->
                            clockEditorZoom = z
                            clockEditorPan = p
                        },
                        onUpdateSettings = viewModel::updateSettings,
                        onOpenClockSettings = {
                            clockEditorZoom = 1f
                            clockEditorPan = Offset.Zero
                            showClockMaskEditor = false
                            showClockConfig = true
                        },
                        onDismiss = {
                            clockEditorZoom = 1f
                            clockEditorPan = Offset.Zero
                            showClockMaskEditor = false
                        }
                    )
                }

                // 8b. Dedicated Desktop Wallpaper Depth Auto-Preview window
                if (showClockAutoPreview) {
                    com.example.ui.screens.DepthClockAutoPreviewDialog(
                        settings = uiState.settings,
                        isLandscape = isLandscape,
                        widgetBoundsInRoot = clockMaskBounds,
                        rootSizePx = clockMaskRootSize,
                        onUpdateSettings = viewModel::updateSettings,
                        onOpenManualEditor = {
                            clockEditorZoom = 1f
                            clockEditorPan = Offset.Zero
                            showClockMaskEditor = true
                        },
                        onDismiss = { showClockAutoPreview = false }
                    )
                }
            }

            // ---- Bottom Sheets & Editors ----

            widgetPickerTargetPageId?.let { targetPageId ->
                WidgetPickerSheet(
                    availableSystemWidgets = uiState.availableWidgets,
                    onAddMusicWidget = { musicWidgetType ->
                        viewModel.addMusicWidget(musicWidgetType, targetPageId, isLandscape)
                    },
                    onPickSystemWidget = { catalogItem ->
                        val widgetId = viewModel.widgetHostManager.allocateWidgetId()
                        val pending = PendingSystemWidget(
                            appWidgetId = widgetId,
                            info = catalogItem.providerInfo,
                            spanX = catalogItem.spanX,
                            spanY = catalogItem.spanY,
                            pageId = targetPageId,
                            isLandscape = isLandscape
                        )
                        val bound = viewModel.widgetHostManager.tryBindWidget(widgetId, catalogItem.providerInfo)
                        if (bound) {
                            if (catalogItem.providerInfo.configure != null) {
                                pendingWidget = pending
                                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                                    component = catalogItem.providerInfo.configure
                                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                                }
                                runCatching { configureWidgetLauncher.launch(cfgIntent) }
                                    .onFailure {
                                        viewModel.addSystemWidget(widgetId, catalogItem.providerInfo, pending.spanX, pending.spanY, targetPageId, isLandscape)
                                        pendingWidget = null
                                    }
                            } else {
                                viewModel.addSystemWidget(widgetId, catalogItem.providerInfo, pending.spanX, pending.spanY, targetPageId, isLandscape)
                            }
                        } else {
                            pendingWidget = pending
                            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, catalogItem.providerInfo.provider)
                            }
                            runCatching { bindWidgetLauncher.launch(bindIntent) }
                                .onFailure {
                                    viewModel.widgetHostManager.deleteWidgetId(widgetId)
                                    pendingWidget = null
                                    viewModel.showToast(
                                        uiState.settings.appLanguage.tr("No se pudo vincular el widget", "Could not bind widget"),
                                        StatusToastKind.WARNING
                                    )
                                }
                        }
                    },
                    onRefreshWidgets = { viewModel.refreshAvailableWidgets() },
                    onDismiss = { widgetPickerTargetPageId = null }
                )
            }

            resizingWidgetItem?.let { item ->
                val maxCols = if (isLandscape) uiState.settings.homeColsLandscape else uiState.settings.homeColsPortrait
                val maxRows = if (isLandscape) uiState.settings.homeRowsLandscape else uiState.settings.homeRowsPortrait
                WidgetResizeSheet(
                    item = item,
                    isLandscape = isLandscape,
                    maxCols = maxCols,
                    maxRows = maxRows,
                    widgetHostManager = viewModel.widgetHostManager,
                    initialTransparentConfig = uiState.settings.transparentMusicConfigFor(item.id),
                    onSaveSize = { sx, sy -> viewModel.resizeWidgetItem(item.id, sx, sy, isLandscape) },
                    onChangeMusicType = { newType, sx, sy, transparentConfig ->
                        viewModel.changeMusicWidgetType(item.id, newType, sx, sy, isLandscape, transparentConfig)
                    },
                    onDelete = { viewModel.removeHomeItem(item.id, isLandscape) },
                    onDismiss = { resizingWidgetItem = null }
                )
            }

            editingFolder?.let { folder ->
                FolderEditorSheet(
                    folder = folder,
                    onSave = { updated -> viewModel.updateFolder(updated) },
                    onDelete = { id ->
                        if (activeFolderId == id) activeFolderId = null
                        viewModel.deleteFolder(id)
                    },
                    onDismiss = { editingFolder = null }
                )
            }

            editingAppPackage?.let { pkg ->
                val resolved = uiState.resolveApp(pkg)
                if (resolved != null) {
                    IconEditorSheet(
                        app = resolved,
                        uiState = uiState,
                        loadIcon = viewModel::getAppIcon,
                        onSave = { label, shape, hidden ->
                            viewModel.updateAppOverride(pkg, label, shape, hidden)
                        },
                        onOpenAppInfo = { viewModel.appsRepository.openAppInfo(pkg) },
                        onDismiss = { editingAppPackage = null }
                    )
                } else {
                    editingAppPackage = null
                }
            }

            if (showSettings) {
                val orientationPages = uiState.pagesForOrientation(isLandscape)
                val activePage = orientationPages.firstOrNull { it.id == currentPageId } ?: orientationPages.firstOrNull()
                SettingsSheet(
                    settings = uiState.settings,
                    iconPacks = uiState.iconPacks,
                    isDefaultLauncher = uiState.isDefaultLauncher,
                    hasMediaAccess = uiState.mediaState.hasPermission,
                    hasUsageAccess = uiState.hasUsagePermission,
                    onUpdateSettings = viewModel::updateSettings,
                    onSelectIconPack = viewModel::setIconPack,
                    onRefreshIconPacks = viewModel::refreshIconPacks,
                    onOpenPlayStorePacks = { viewModel.iconPackManager.openPlayStoreForIconPacks() },
                    onOpenUsageAccess = { viewModel.appsRepository.openUsageAccessSettings() },
                    onOpenWidgets = {
                        val fallbackPage = activePage?.id
                        if (fallbackPage != null) {
                            viewModel.refreshAvailableWidgets()
                            widgetPickerTargetPageId = fallbackPage
                        }
                    },
                    onAddHomeScreen = {
                        val orientation = if (uiState.settings.independentHomeLayouts) {
                            if (isLandscape) PageOrientation.LANDSCAPE else PageOrientation.PORTRAIT
                        } else {
                            PageOrientation.BOTH
                        }
                        val num = orientationPages.size + 1
                        viewModel.addPage("Página $num", orientation)
                    },
                    canDeleteCurrentPage = orientationPages.isNotEmpty(),
                    onDeleteCurrentPage = {
                        activePage?.let { page ->
                            viewModel.deletePageForOrientation(page, isLandscape)
                        }
                    },
                    previewDockItems = uiState.dockItemsForOrientation(isLandscape),
                    previewFolders = uiState.folders,
                    pages = orientationPages,
                    currentPage = activePage,
                    defaultHomePageId = uiState.settings.effectiveDefaultHomePageId(isLandscape),
                    onSetDefaultHomePage = { page ->
                        viewModel.setDefaultHomePage(page, isLandscape)
                    },
                    isCurrentLandscape = isLandscape,
                    resolveApp = uiState::resolveApp,
                    effectiveShape = { pkg -> uiState.effectiveShape(pkg, IconZone.DOCK) },
                    appsInFolder = uiState::appsInFolder,
                    loadIcon = viewModel::getAppIcon,
                    getCachedIcon = viewModel::getCachedAppIcon,
                    onToggleDockSeparatorFolder = viewModel::toggleDockSeparatorFolder,
                    onCreateDockSeparatorFolder = viewModel::createDockSeparatorFolder,
                    onDefaultLauncherChanged = { viewModel.refreshSystemState() },
                    onDismiss = { showSettings = false }
                )
            }

            if (showClockConfig) {
                DepthClockConfigSheet(
                    settings = uiState.settings,
                    isLandscape = isLandscape,
                    installedApps = uiState.resolvedApps,
                    onUpdateSettings = viewModel::updateSettings,
                    onOpenMaskEditor = { showClockMaskEditor = true },
                    onOpenAutoPreview = { showClockAutoPreview = true },
                    onDismiss = { showClockConfig = false }
                )
            }

            if (showBluetoothConfig) {
                BluetoothDevicesSheet(
                    bluetoothState = uiState.bluetoothState,
                    overrides = uiState.bluetoothOverrides,
                    pinnedAddress = uiState.settings.pinnedBluetoothAddress,
                    showBackground = uiState.settings.bluetoothWidgetBackground,
                    onToggleBackground = { enabled ->
                        viewModel.updateSettings { it.copy(bluetoothWidgetBackground = enabled) }
                    },
                    onRequestPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            viewModel.refreshBluetooth()
                        }
                    },
                    onRefresh = viewModel::refreshBluetooth,
                    onOpenSystemBluetooth = { viewModel.bluetoothMonitor.openBluetoothSettings() },
                    onPinDevice = viewModel::pinBluetoothDevice,
                    onSaveOverride = { addr, name, kind ->
                        viewModel.saveBluetoothOverride(addr, name, kind)
                    },
                    onResetOverride = viewModel::resetBluetoothOverride,
                    onDismiss = { showBluetoothConfig = false }
                )
            }
            }
            }

            if (isResumeBlurring && resumeBlurMode == ResumeBlurMode.FULL) {
                val veilMaxAlpha = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0.26f else 0.08f
                val veilAlpha = ((1f - resumeProgress) * veilMaxAlpha).coerceIn(0f, 0.30f)
                if (veilAlpha > 0.005f) {
                    val mistColor = if (isDark) Color(0xFF141618) else Color(0xFFF3F2EE)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(150f)
                            .background(mistColor.copy(alpha = veilAlpha))
                    )
                }
            }

            if (showLaunchOverlay) {
                HerbariumLaunchOverlay(
                    onRevealBehind = { revealBlurTarget = false },
                    onAnimationFinished = { showLaunchOverlay = false },
                    modifier = Modifier.zIndex(200f)
                )
            }
            }
        }
    }
}
