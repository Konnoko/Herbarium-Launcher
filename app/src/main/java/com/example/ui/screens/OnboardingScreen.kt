package com.example.ui.screens

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.service.MediaSessionHub
import com.example.service.SeedbedAccessibilityService
import com.example.service.WallpaperHelper
import com.example.ui.components.ClockDateAndDigitsContent
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.state.ResolvedApp
import com.example.ui.state.SeedbedUiState
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.SeedbedThemeDefaults
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.toComposeShape
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class OnboardingStep {
    WELCOME,
    PERMISSIONS,
    LAYOUT,
    CLOCK,
    APPS
}

private enum class AppPickTab {
    DOCK,
    HOME
}

private const val MAX_ONBOARDING_DOCK_APPS = 6

@Composable
fun OnboardingScreen(
    uiState: SeedbedUiState,
    onPreviewLanguage: (AppLanguage) -> Unit,
    onPreviewTheme: (ThemeMode) -> Unit,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRefreshPermissions: () -> Unit,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    getCachedIcon: (String, String?) -> ImageBitmap?,
    onComplete: (
        language: AppLanguage,
        themeMode: ThemeMode,
        independentLayouts: Boolean,
        separateWallpaper: Boolean,
        dockPackages: List<String>,
        homePackages: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = SeedbedThemeDefaults.colors

    val onboardingPrefs = remember(context) {
        context.getSharedPreferences("herbarium_onboarding_state", Context.MODE_PRIVATE)
    }

    var step by rememberSaveable {
        val savedOrdinal = onboardingPrefs.getInt("step_ordinal", 0)
            .coerceIn(0, OnboardingStep.entries.lastIndex)
        mutableStateOf(OnboardingStep.entries[savedOrdinal])
    }
    var selectedLanguage by rememberSaveable { mutableStateOf(uiState.settings.appLanguage) }
    var selectedTheme by rememberSaveable { mutableStateOf(uiState.settings.themeMode) }
    var independentLayouts by rememberSaveable {
        mutableStateOf(onboardingPrefs.getBoolean("independent_layouts", false))
    }
    var separateWallpaper by rememberSaveable {
        mutableStateOf(onboardingPrefs.getBoolean("separate_wallpaper", false))
    }
    var waitingForDefaultLauncher by rememberSaveable {
        mutableStateOf(onboardingPrefs.getBoolean("waiting_for_home", false))
    }

    fun setStepPersisted(next: OnboardingStep) {
        step = next
        onboardingPrefs.edit().putInt("step_ordinal", next.ordinal).apply()
    }

    LaunchedEffect(independentLayouts, separateWallpaper, waitingForDefaultLauncher) {
        onboardingPrefs.edit()
            .putBoolean("independent_layouts", independentLayouts)
            .putBoolean("separate_wallpaper", separateWallpaper)
            .putBoolean("waiting_for_home", waitingForDefaultLauncher)
            .apply()
    }

    var isAccessibilityEnabled by remember { mutableStateOf(SeedbedAccessibilityService.isEnabled(context)) }
    val latestStep by rememberUpdatedState(step)
    val latestHasBt by rememberUpdatedState(uiState.bluetoothState.hasPermission)
    val latestHasNotif by rememberUpdatedState(uiState.mediaState.hasPermission)
    val latestHasAccess by rememberUpdatedState(isAccessibilityEnabled)
    val latestIsDefault by rememberUpdatedState(uiState.isDefaultLauncher)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val accessNow = SeedbedAccessibilityService.isEnabled(context)
                isAccessibilityEnabled = accessNow
                onRefreshPermissions()
                if (waitingForDefaultLauncher && latestStep == OnboardingStep.PERMISSIONS) {
                    waitingForDefaultLauncher = false
                    onboardingPrefs.edit().putBoolean("waiting_for_home", false).apply()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // When returning from default launcher selection, stay on Permissions — or advance if all 4 are now granted
    var previousDefaultLauncher by rememberSaveable { mutableStateOf(uiState.isDefaultLauncher) }
    LaunchedEffect(uiState.isDefaultLauncher, isAccessibilityEnabled, uiState.bluetoothState.hasPermission, uiState.mediaState.hasPermission) {
        val becameDefault = !previousDefaultLauncher && uiState.isDefaultLauncher
        previousDefaultLauncher = uiState.isDefaultLauncher
        if (becameDefault && latestStep == OnboardingStep.PERMISSIONS) {
            if (latestHasBt && latestHasNotif && latestHasAccess && latestIsDefault) {
                setStepPersisted(OnboardingStep.LAYOUT)
            }
        }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        waitingForDefaultLauncher = false
        onboardingPrefs.edit().putBoolean("waiting_for_home", false).apply()
        onRefreshPermissions()
    }

    // Pre-select Dialer - Messages - Gmail - Camera for Dock and keep Home empty by default
    val dockSelection = remember { mutableStateListOf<String>() }
    val homeSelection = remember { mutableStateListOf<String>() }
    var hasSeededSelections by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.resolvedApps) {
        if (!hasSeededSelections && uiState.resolvedApps.isNotEmpty()) {
            hasSeededSelections = true
            val apps = uiState.resolvedApps
            val used = mutableSetOf<String>()
            fun findMatch(keywords: List<String>, exclude: List<String> = emptyList()): ResolvedApp? =
                apps.firstOrNull { app ->
                    if (app.packageName in used) return@firstOrNull false
                    val pkg = app.packageName.lowercase()
                    val lbl = app.originalLabel.lowercase()
                    val isExcluded = exclude.any { ex -> pkg.contains(ex) || lbl.contains(ex) }
                    !isExcluded && keywords.any { kw -> pkg.contains(kw) || lbl.contains(kw) }
                }

            val dialerApp = findMatch(
                keywords = listOf("dialer", "telecom", "phone", "teléfono", "llamadas"),
                exclude = listOf("headphone", "earphone", "bluetooth")
            )
            val messagesApp = findMatch(
                keywords = listOf("apps.messaging", "android.mms", "messaging", "messages", "mensajes", "sms")
            )
            val gmailApp = findMatch(listOf("com.google.android.gm", "gmail"))
                ?: findMatch(listOf("email", "mail", "correo"), exclude = listOf("voicemail"))
            val cameraApp = findMatch(listOf("camera", "cámara"))

            listOfNotNull(dialerApp, messagesApp, gmailApp, cameraApp).forEach { app ->
                dockSelection.add(app.packageName)
                used.add(app.packageName)
            }
        }
    }

    BackHandler(enabled = true) {
        val prev = OnboardingStep.entries.getOrNull(step.ordinal - 1)
        if (prev != null) setStepPersisted(prev)
    }

    val systemDark = isSystemInDarkTheme()
    val useDarkMoss = when (selectedTheme) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> systemDark
    }
    val baseColorScheme = MaterialTheme.colorScheme
    val mossScheme = remember(baseColorScheme, useDarkMoss) {
        if (useDarkMoss) {
            baseColorScheme.copy(
                primary = Color(0xFFA0BA82),
                onPrimary = Color(0xFF1F2A14),
                primaryContainer = Color(0xFF334224),
                onPrimaryContainer = Color(0xFFDCE8CE),
                secondary = Color(0xFF8E9E7B),
                onSecondary = Color(0xFF1E2615),
                secondaryContainer = Color(0xFF2B3521),
                onSecondaryContainer = Color(0xFFD6E0C9)
            )
        } else {
            baseColorScheme.copy(
                primary = Color(0xFF5D7344),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFE3EAD9),
                onPrimaryContainer = Color(0xFF28341B),
                secondary = Color(0xFF6B7D56),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFEAEFE3),
                onSecondaryContainer = Color(0xFF2E3822)
            )
        }
    }

    MaterialTheme(colorScheme = mossScheme) {
    Surface(
        color = ext.canvas,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_root")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Step progress header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnboardingStep.entries.forEach { entry ->
                        val active = entry.ordinal <= step.ordinal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else ext.border
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        (fadeIn() + slideInHorizontally { if (forward) it / 8 else -it / 8 }) togetherWith
                            (fadeOut() + slideOutHorizontally { if (forward) -it / 8 else it / 8 })
                    },
                    label = "onboarding_step",
                    modifier = Modifier.weight(1f)
                ) { currentStep ->
                    when (currentStep) {
                        OnboardingStep.WELCOME -> WelcomeAppearanceStep(
                            selectedLanguage = selectedLanguage,
                            selectedTheme = selectedTheme,
                            onSelectLanguage = { lang ->
                                selectedLanguage = lang
                                onPreviewLanguage(lang)
                            },
                            onSelectTheme = { mode ->
                                selectedTheme = mode
                                onPreviewTheme(mode)
                            }
                        )

                        OnboardingStep.PERMISSIONS -> PermissionsStep(
                            hasBluetoothPermission = uiState.bluetoothState.hasPermission,
                            hasNotificationAccess = uiState.mediaState.hasPermission,
                            hasAccessibility = isAccessibilityEnabled,
                            isDefaultLauncher = uiState.isDefaultLauncher,
                            onRequestBluetooth = onRequestBluetoothPermission,
                            onOpenNotificationAccess = { MediaSessionHub.openNotificationAccessSettings(context) },
                            onOpenAccessibility = { SeedbedAccessibilityService.openAccessibilitySettings(context) },
                            onRequestDefaultLauncher = {
                                waitingForDefaultLauncher = true
                                onboardingPrefs.edit()
                                    .putInt("step_ordinal", OnboardingStep.PERMISSIONS.ordinal)
                                    .putBoolean("waiting_for_home", true)
                                    .apply()
                                requestOnboardingDefaultLauncher(context) { intent ->
                                    homeRoleLauncher.launch(intent)
                                }
                            }
                        )

                        OnboardingStep.LAYOUT -> LayoutSetupStep(
                            settings = uiState.settings,
                            independentLayouts = independentLayouts,
                            separateWallpaper = separateWallpaper,
                            onToggleIndependentLayouts = { independentLayouts = it },
                            onToggleSeparateWallpaper = { enabled ->
                                separateWallpaper = enabled
                                onUpdateSettings { it.copy(separateLandscapeWallpaper = enabled) }
                            },
                            onUpdateSettings = onUpdateSettings
                        )

                        OnboardingStep.CLOCK -> DepthClockSetupStep(
                            settings = uiState.settings,
                            onUpdateSettings = onUpdateSettings
                        )

                        OnboardingStep.APPS -> AppSelectionStep(
                            apps = uiState.resolvedApps,
                            dockSelected = dockSelection,
                            homeSelected = homeSelection,
                            iconShape = uiState.settings.iconShape,
                            iconPackKey = uiState.settings.iconPackPackage,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon,
                            onToggleDock = { pkg ->
                                if (pkg in dockSelection) {
                                    dockSelection.remove(pkg)
                                } else if (dockSelection.size < MAX_ONBOARDING_DOCK_APPS) {
                                    dockSelection.add(pkg)
                                    homeSelection.remove(pkg)
                                }
                            },
                            onToggleHome = { pkg ->
                                if (pkg in homeSelection) {
                                    homeSelection.remove(pkg)
                                } else {
                                    homeSelection.add(pkg)
                                    dockSelection.remove(pkg)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Footer navigation bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step.ordinal > 0) {
                        OutlinedButton(
                            onClick = { setStepPersisted(OnboardingStep.entries[step.ordinal - 1]) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = tr("Atrás", "Back"),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Atrás", "Back"))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (step == OnboardingStep.PERMISSIONS) {
                        TextButton(
                            onClick = { setStepPersisted(OnboardingStep.LAYOUT) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("onboarding_skip_permissions_button")
                        ) {
                            Text(tr("Más tarde", "Later"))
                        }
                    }

                    val isLast = step == OnboardingStep.APPS
                    Button(
                        onClick = {
                            if (isLast) {
                                onboardingPrefs.edit().clear().apply()
                                onComplete(
                                    selectedLanguage,
                                    selectedTheme,
                                    independentLayouts,
                                    separateWallpaper,
                                    dockSelection.toList(),
                                    homeSelection.toList()
                                )
                            } else {
                                setStepPersisted(OnboardingStep.entries[step.ordinal + 1])
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag(if (isLast) "onboarding_finish_button" else "onboarding_next_button")
                    ) {
                        Text(
                            text = if (isLast) tr("Empezar", "Get started") else tr("Siguiente", "Next"),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Outlined.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun WelcomeAppearanceStep(
    selectedLanguage: AppLanguage,
    selectedTheme: ThemeMode,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFE8E1CF))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.herbarium_moss_sand_fg_1798392237773),
                contentDescription = tr("Icono de Herbarium", "Herbarium app icon"),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(46.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = tr("Bienvenido a Herbarium", "Welcome to Herbarium"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Prepara tu pantalla de inicio en unos segundos. Puedes cambiar todo después desde Ajustes.",
                    "Set up your home screen in a few seconds. You can change everything later in Settings."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText
            )
        }

        // Language selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr("Idioma", "Language"),
                style = MaterialTheme.typography.titleSmall,
                color = ext.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedLanguage == AppLanguage.ENGLISH,
                    onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                    label = { Text("English") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("onboarding_lang_en")
                )
                FilterChip(
                    selected = selectedLanguage == AppLanguage.SPANISH,
                    onClick = { onSelectLanguage(AppLanguage.SPANISH) },
                    label = { Text("Español") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("onboarding_lang_es")
                )
            }
        }

        // Default launcher theme selector ("Tema del launcher por defecto = Preguntar")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = tr("¿Qué tema prefieres por defecto?", "Which default theme do you prefer?"),
                style = MaterialTheme.typography.titleSmall,
                color = ext.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeChoiceCard(
                    label = tr("Claro", "Light"),
                    icon = Icons.Outlined.LightMode,
                    selected = selectedTheme == ThemeMode.LIGHT,
                    onClick = { onSelectTheme(ThemeMode.LIGHT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_theme_light")
                )
                ThemeChoiceCard(
                    label = tr("Oscuro", "Dark"),
                    icon = Icons.Outlined.DarkMode,
                    selected = selectedTheme == ThemeMode.DARK,
                    onClick = { onSelectTheme(ThemeMode.DARK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_theme_dark")
                )
                ThemeChoiceCard(
                    label = tr("Sistema", "System"),
                    icon = Icons.Outlined.SettingsBrightness,
                    selected = selectedTheme == ThemeMode.AUTO,
                    onClick = { onSelectTheme(ThemeMode.AUTO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_theme_auto")
                )
            }
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.elevatedSurface,
        modifier = modifier
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else ext.border,
                shape = shape
            )
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    hasBluetoothPermission: Boolean,
    hasNotificationAccess: Boolean,
    hasAccessibility: Boolean,
    isDefaultLauncher: Boolean,
    onRequestBluetooth: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestDefaultLauncher: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("Permisos recomendados", "Recommended permissions"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Herbarium solo pide lo necesario para sus widgets y gestos. Todo es opcional.",
                    "Herbarium only asks for what its widgets and gestures need. Everything is optional."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText
            )
        }

        PermissionExplanationCard(
            icon = Icons.Outlined.NotificationsActive,
            title = tr("Acceso a notificaciones", "Notification access"),
            reason = tr(
                "Necesario para controlar tu música (carátula y botones) y mostrar números de notificación en los iconos.",
                "Needed to control music (cover art & buttons) and show notification count badges on icons."
            ),
            granted = hasNotificationAccess,
            actionLabel = tr("Activar", "Enable"),
            onAction = onOpenNotificationAccess,
            testTag = "onboarding_perm_notifications"
        )

        PermissionExplanationCard(
            icon = Icons.Outlined.Bluetooth,
            title = tr("Dispositivos cercanos", "Nearby devices"),
            reason = tr(
                "Permite detectar auriculares, altavoces o relojes conectados y mostrar su % de batería en el widget.",
                "Detects connected earbuds, speakers, or watches and displays their battery % on the widget."
            ),
            granted = hasBluetoothPermission,
            actionLabel = tr("Permitir", "Allow"),
            onAction = onRequestBluetooth,
            testTag = "onboarding_perm_bluetooth"
        )

        PermissionExplanationCard(
            icon = Icons.Outlined.AccessibilityNew,
            title = tr("Accesibilidad (opcional)", "Accessibility (optional)"),
            reason = tr(
                "Usado para bloquear la pantalla con doble toque, desplegar notificaciones y hacer zoom exacto al borrar el reloj.",
                "Used for double-tap lock, swipe-down notifications, and exact zoom in the clock eraser."
            ),
            granted = hasAccessibility,
            actionLabel = tr("Abrir", "Open"),
            onAction = onOpenAccessibility,
            testTag = "onboarding_perm_accessibility"
        )

        PermissionExplanationCard(
            icon = Icons.Outlined.PhoneAndroid,
            title = tr("Lanzador predeterminado", "Default launcher"),
            reason = tr(
                "Opcional: permite que el botón de inicio abra siempre Herbarium directamente.",
                "Optional: makes the Home button open Herbarium directly."
            ),
            granted = isDefaultLauncher,
            actionLabel = tr("Elegir", "Set"),
            onAction = onRequestDefaultLauncher,
            testTag = "onboarding_perm_home"
        )
    }
}

@Composable
private fun PermissionExplanationCard(
    icon: ImageVector,
    title: String,
    reason: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    val ext = SeedbedThemeDefaults.colors
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = if (granted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else ext.elevatedSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.75.dp,
                color = if (granted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.border,
                shape = shape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (granted) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = tr("Concedido", "Granted"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag)
                ) {
                    Text(actionLabel, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LayoutSetupStep(
    settings: SeedbedSettings,
    independentLayouts: Boolean,
    separateWallpaper: Boolean,
    onToggleIndependentLayouts: (Boolean) -> Unit,
    onToggleSeparateWallpaper: (Boolean) -> Unit,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = SeedbedThemeDefaults.colors
    val lang = com.example.ui.i18n.LocalAppLanguage.current

    var wallpaperTab by rememberSaveable { mutableStateOf(0) }
    var pickingForLandscape by rememberSaveable { mutableStateOf(false) }
    var isSavingWallpaper by remember { mutableStateOf(false) }
    var cropDialogPath by remember { mutableStateOf<String?>(null) }
    var cropDialogForLandscape by remember { mutableStateOf(false) }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetLandscape = pickingForLandscape
            isSavingWallpaper = true
            scope.launch {
                val savedPath = WallpaperHelper.savePickedWallpaper(
                    context = context,
                    uri = uri,
                    isLandscape = targetLandscape
                )
                isSavingWallpaper = false
                if (savedPath != null) {
                    val version = System.currentTimeMillis()
                    onUpdateSettings {
                        if (targetLandscape) {
                            it.copy(
                                separateLandscapeWallpaper = true,
                                landscapeWallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                                landscapeCustomWallpaperPath = savedPath,
                                landscapeCustomWallpaperVersion = version,
                                landscapeWallpaperTone = WallpaperTone.NONE,
                                landscapeSystemWallpaperDim = 0f
                            )
                        } else {
                            it.copy(
                                wallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                                customWallpaperPath = savedPath,
                                customWallpaperVersion = version,
                                wallpaperTone = WallpaperTone.NONE,
                                systemWallpaperDim = 0f
                            )
                        }
                    }
                    // Immediately open crop/zoom dialog so user can frame it & apply to system wallpaper
                    cropDialogForLandscape = targetLandscape
                    cropDialogPath = savedPath
                }
            }
        }
    }

    val editingLandscape = separateWallpaper && wallpaperTab == 1
    val editedTone = if (editingLandscape) settings.landscapeWallpaperTone else settings.wallpaperTone
    val editedDim = if (editingLandscape) settings.landscapeSystemWallpaperDim else settings.systemWallpaperDim
    val editedCustomPath = if (editingLandscape) settings.landscapeCustomWallpaperPath else settings.customWallpaperPath
    val editedCustomVersion = if (editingLandscape) settings.landscapeCustomWallpaperVersion else settings.customWallpaperVersion

    if (cropDialogPath != null) {
        WallpaperCropDialog(
            wallpaperPath = cropDialogPath!!,
            isLandscapeTarget = cropDialogForLandscape,
            onSaved = { newVersion ->
                val isLand = cropDialogForLandscape
                cropDialogPath = null
                onUpdateSettings {
                    if (isLand) it.copy(landscapeCustomWallpaperVersion = newVersion)
                    else it.copy(customWallpaperVersion = newVersion)
                }
            },
            onDismiss = { cropDialogPath = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("Fondo y escritorios", "Wallpaper & layouts"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Elige tu fondo para modo vertical y ajústalo con zoom. Se aplicará también al sistema por defecto.",
                    "Pick your portrait wallpaper and frame it with crop/zoom. It also applies to the system by default."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText
            )
        }

        // Always ask for portrait wallpaper (and landscape too when separate wallpapers is enabled)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.elevatedSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
                .testTag("onboarding_wallpaper_config")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (separateWallpaper) {
                    PrimaryTabRow(
                        selectedTabIndex = wallpaperTab,
                        containerColor = Color.Transparent,
                        modifier = Modifier.testTag("onboarding_wallpaper_orientation_tabs")
                    ) {
                        Tab(
                            selected = wallpaperTab == 0,
                            onClick = { wallpaperTab = 0 },
                            text = { Text(tr("Vertical", "Portrait")) }
                        )
                        Tab(
                            selected = wallpaperTab == 1,
                            onClick = { wallpaperTab = 1 },
                            text = { Text(tr("Horizontal", "Landscape")) }
                        )
                    }
                } else {
                    Text(
                        text = tr("Fondo para modo vertical", "Portrait wallpaper"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Generous live preview — portrait phone frame or wide landscape frame
                val thumbShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = (if (editingLandscape) {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                        } else {
                            Modifier
                                .widthIn(max = 180.dp)
                                .fillMaxWidth()
                                .aspectRatio(9f / 16f)
                        })
                            .clip(thumbShape)
                            .border(0.75.dp, ext.border, thumbShape)
                            .then(
                                if (editedCustomPath != null) {
                                    Modifier.clickable {
                                        cropDialogForLandscape = editingLandscape
                                        cropDialogPath = editedCustomPath
                                    }
                                } else Modifier
                            )
                            .testTag("onboarding_wallpaper_preview")
                    ) {
                        WallpaperBackdrop(
                            mode = WallpaperMode.CUSTOM_PHOTO,
                            wallpaperTone = editedTone,
                            toneIntensity = editedDim,
                            customWallpaperPath = editedCustomPath,
                            customWallpaperVersion = editedCustomVersion,
                            enableBlurTransition = settings.wallpaperBlurTransition,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (editingLandscape) {
                                    tr("Horizontal", "Landscape")
                                } else {
                                    tr("Vertical", "Portrait")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (editedCustomPath != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.60f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        cropDialogForLandscape = editingLandscape
                                        cropDialogPath = editedCustomPath
                                    }
                            ) {
                                Text(
                                    text = tr("Encuadrar / Zoom", "Crop / Zoom"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        pickingForLandscape = editingLandscape
                        wallpaperPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSavingWallpaper,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("onboarding_pick_wallpaper_photo_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        when {
                            isSavingWallpaper -> tr("Cargando foto…", "Loading photo…")
                            editingLandscape -> tr("Elegir foto para horizontal", "Pick photo for landscape")
                            else -> tr("Elegir foto para vertical", "Pick photo for portrait")
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperTone.entries.forEach { tone ->
                        val label = when (tone) {
                            WallpaperTone.NONE -> tr("Original", "Original")
                            WallpaperTone.DARKEN -> tr("Oscurecer", "Darken")
                        }
                        FilterChip(
                            selected = editedTone == tone,
                            onClick = {
                                onUpdateSettings {
                                    val nextDim = if (tone == WallpaperTone.NONE) 0f else editedDim.coerceAtLeast(0.18f)
                                    if (editingLandscape) {
                                        it.copy(landscapeWallpaperTone = tone, landscapeSystemWallpaperDim = nextDim)
                                    } else {
                                        it.copy(wallpaperTone = tone, systemWallpaperDim = nextDim)
                                    }
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        )
                    }
                }

                if (editedTone == WallpaperTone.DARKEN) {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr("Intensidad de oscurecimiento", "Darken intensity"),
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText
                            )
                            Text(
                                text = "${(editedDim * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                        Slider(
                            value = editedDim.coerceIn(0f, 0.85f),
                            onValueChange = { v ->
                                onUpdateSettings {
                                    if (editingLandscape) it.copy(landscapeSystemWallpaperDim = v)
                                    else it.copy(systemWallpaperDim = v)
                                }
                            },
                            valueRange = 0f..0.85f
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.elevatedSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleIndependentLayouts(!independentLayouts) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ScreenRotation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Escritorios independientes", "Independent home layouts"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr(
                                "Ordena iconos y widgets por separado en vertical y horizontal.",
                                "Arrange icons and widgets separately for portrait and landscape."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Switch(
                        checked = independentLayouts,
                        onCheckedChange = onToggleIndependentLayouts,
                        colors = SeedbedThemeDefaults.switchColors(),
                        modifier = Modifier.testTag("onboarding_independent_layouts_switch")
                    )
                }

                HorizontalDivider(color = ext.border.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = !separateWallpaper
                            if (!next) wallpaperTab = 0
                            onToggleSeparateWallpaper(next)
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Wallpaper,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Fondos de pantalla independientes", "Separate wallpapers"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr(
                                "Usa un fondo diferente en modo horizontal.",
                                "Use a different wallpaper when in landscape mode."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Switch(
                        checked = separateWallpaper,
                        onCheckedChange = { next ->
                            if (!next) wallpaperTab = 0
                            onToggleSeparateWallpaper(next)
                        },
                        colors = SeedbedThemeDefaults.switchColors(),
                        modifier = Modifier.testTag("onboarding_separate_wallpaper_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun DepthClockSetupStep(
    settings: SeedbedSettings,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit
) {
    val context = LocalContext.current
    val ext = SeedbedThemeDefaults.colors
    val lang = LocalAppLanguage.current
    val clockCfg = settings.effectiveClockConfig(isLandscape = false)
    val depthEnabled = clockCfg.depthEnabled

    val customPath = settings.customWallpaperPath
    val customVersion = settings.customWallpaperVersion
    val autoMaskBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        depthEnabled,
        customPath,
        customVersion
    ) {
        if (!depthEnabled) {
            value = null
            return@produceState
        }
        value = WallpaperHelper.computeAutoClockDepthMask(
            context = context,
            cutoutPhotoFile = null,
            wallpaperMode = WallpaperMode.CUSTOM_PHOTO,
            customWallpaperPath = customPath,
            sourceVersion = customVersion,
            widgetLeftFrac = 0.04f,
            widgetTopFrac = 0.08f,
            widgetRightFrac = 0.96f,
            widgetBottomFrac = 0.42f
        )?.asImageBitmap()
    }

    val locale = remember(lang) {
        if (lang == AppLanguage.ENGLISH) Locale.ENGLISH else Locale.forLanguageTag("es-ES")
    }
    val now = remember { Date() }
    val formattedTime = remember(clockCfg.use24Hour, locale) {
        SimpleDateFormat(if (clockCfg.use24Hour) "HH:mm" else "hh:mm", locale).format(now)
    }
    val formattedDate = remember(locale) {
        SimpleDateFormat(
            if (lang == AppLanguage.ENGLISH) "EEE, MMM d" else "EEE, d MMM",
            locale
        ).format(now).uppercase(locale)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("Widget de hora", "Clock widget"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Elige si la hora puede ocultarse detrás de partes de tu fondo de pantalla para crear un efecto de profundidad.",
                    "Choose whether the clock can tuck behind parts of your wallpaper for a depth effect."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText
            )
        }

        // Live preview using the user's chosen wallpaper (or bundled default)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val frameShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .widthIn(max = 210.dp)
                    .fillMaxWidth()
                    .aspectRatio(9f / 16f)
                    .clip(frameShape)
                    .border(1.dp, ext.border, frameShape)
                    .testTag("onboarding_clock_preview")
            ) {
                WallpaperBackdrop(
                    mode = WallpaperMode.CUSTOM_PHOTO,
                    wallpaperTone = settings.wallpaperTone,
                    toneIntensity = settings.systemWallpaperDim,
                    customWallpaperPath = customPath,
                    customWallpaperVersion = customVersion,
                    enableBlurTransition = settings.wallpaperBlurTransition,
                    modifier = Modifier.fillMaxSize()
                )

                val maskModifier = if (depthEnabled && autoMaskBitmap != null) {
                    val mask = autoMaskBitmap!!
                    Modifier
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawImage(
                                image = mask,
                                dstSize = IntSize(
                                    size.width.roundToInt().coerceAtLeast(1),
                                    size.height.roundToInt().coerceAtLeast(1)
                                ),
                                blendMode = BlendMode.DstOut,
                                filterQuality = FilterQuality.High
                            )
                        }
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .align(Alignment.TopCenter)
                        .padding(top = 28.dp)
                        .aspectRatio(2f / 1f)
                ) {
                    ClockDateAndDigitsContent(
                        formattedTime = formattedTime,
                        formattedDate = formattedDate,
                        hasDate = true,
                        clockFontStyle = clockCfg.fontStyle,
                        digitColor = Color(0xFFFDFCFA),
                        clockShowColon = clockCfg.showColon,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(maskModifier)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = if (depthEnabled) {
                            tr("Profundidad activa", "Depth enabled")
                        } else {
                            tr("Siempre al frente", "Always in front")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Toggle card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.elevatedSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val next = !depthEnabled
                        onUpdateSettings { s ->
                            s.copy(
                                clockDepthEnabled = next,
                                landscapeClockDepthEnabled = next
                            )
                        }
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Ocultar detrás del fondo", "Hide behind wallpaper"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr(
                            "Las partes destacadas de tu foto se mostrarán por delante del reloj.",
                            "Foreground parts of your photo will appear in front of the clock."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                Switch(
                    checked = depthEnabled,
                    onCheckedChange = { next ->
                        onUpdateSettings { s ->
                            s.copy(
                                clockDepthEnabled = next,
                                landscapeClockDepthEnabled = next
                            )
                        }
                    },
                    colors = SeedbedThemeDefaults.switchColors(),
                    modifier = Modifier.testTag("onboarding_clock_depth_switch")
                )
            }
        }

        // Honest tip about automatic depth & manual eraser mask refinement
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Text(
                    text = tr(
                        "¡El recorte automático puede verse un poco glitchy según la foto! Cuando termines la configuración, puedes perfeccionarlo manteniendo presionado el widget de la hora y tocando \"Editar borrado con goma\".",
                        "The automatic cutout may look a bit glitchy depending on the photo! After finishing setup, you can refine it by long-pressing the clock widget and tapping \"Edit eraser mask\"."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun AppSelectionStep(
    apps: List<ResolvedApp>,
    dockSelected: List<String>,
    homeSelected: List<String>,
    iconShape: IconShapeType,
    iconPackKey: String?,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    getCachedIcon: (String, String?) -> ImageBitmap?,
    onToggleDock: (String) -> Unit,
    onToggleHome: (String) -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    var activeTab by remember { mutableStateOf(AppPickTab.DOCK) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(apps, search) {
        val q = search.trim().lowercase()
        val sorted = apps.sortedBy { it.label.lowercase() }
        if (q.isEmpty()) sorted
        else sorted.filter { it.label.lowercase().contains(q) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = tr("Elige tus aplicaciones", "Pick your apps"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Selecciona qué iconos aparecerán en el dock y en el escritorio.",
                    "Choose which icons appear in the dock and on the home screen."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
        }

        PrimaryTabRow(
            selectedTabIndex = activeTab.ordinal,
            containerColor = Color.Transparent
        ) {
            Tab(
                selected = activeTab == AppPickTab.DOCK,
                onClick = { activeTab = AppPickTab.DOCK },
                text = { Text("Dock (${dockSelected.size}/$MAX_ONBOARDING_DOCK_APPS)") },
                modifier = Modifier.testTag("onboarding_tab_dock")
            )
            Tab(
                selected = activeTab == AppPickTab.HOME,
                onClick = { activeTab = AppPickTab.HOME },
                text = { Text(tr("Inicio (${homeSelected.size})", "Home (${homeSelected.size})")) },
                modifier = Modifier.testTag("onboarding_tab_home")
            )
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(tr("Buscar aplicación…", "Search app…")) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_app_search")
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 82.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("onboarding_apps_grid"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val isDock = app.packageName in dockSelected
                val isHome = app.packageName in homeSelected
                val selectedInTab = if (activeTab == AppPickTab.DOCK) isDock else isHome
                val otherBadge = when {
                    activeTab == AppPickTab.DOCK && isHome -> tr("Inicio", "Home")
                    activeTab == AppPickTab.HOME && isDock -> "Dock"
                    else -> null
                }
                val shape = RoundedCornerShape(16.dp)
                val cached = remember(app.packageName, iconPackKey) {
                    getCachedIcon(app.packageName, app.className)
                }
                val iconBitmap by produceState(initialValue = cached, key1 = app.packageName, key2 = iconPackKey) {
                    if (value == null) value = loadIcon(app.packageName, app.className)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(
                            if (selectedInTab) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else ext.elevatedSurface
                        )
                        .border(
                            width = if (selectedInTab) 1.25.dp else 0.75.dp,
                            color = if (selectedInTab) MaterialTheme.colorScheme.primary else ext.border,
                            shape = shape
                        )
                        .clickable {
                            if (activeTab == AppPickTab.DOCK) onToggleDock(app.packageName)
                            else onToggleHome(app.packageName)
                        }
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(iconShape.toComposeShape())
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = iconBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (selectedInTab) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (selectedInTab) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = tr("Seleccionado", "Selected"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                        )
                    } else if (otherBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ext.border.copy(alpha = 0.9f),
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Text(
                                text = otherBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ext.mutedText,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun requestOnboardingDefaultLauncher(context: Context, launchForResult: (Intent) -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            runCatching {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                launchForResult(intent)
                return
            }
        }
    }
    val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val chooser = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(chooser, "Home")) }
    }
}
