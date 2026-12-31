package com.example.ui.screens

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.LauncherPageEntity
import com.example.data.preferences.ActionToastPosition
import com.example.data.preferences.DockStylePreset
import com.example.data.preferences.ResumeBlurMode
import com.example.data.preferences.ScreenOrientationMode
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.service.IconPackInfo
import com.example.service.MediaSessionHub
import com.example.service.SeedbedAccessibilityService
import com.example.service.WallpaperHelper
import com.example.ui.components.DynamicDock
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedDescription
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.state.IconZone
import com.example.ui.state.ResolvedApp
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.NotionTagColors
import com.example.ui.theme.SeedbedThemeDefaults
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.toComposeShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class SettingsSection(val icon: ImageVector) {
    ROOT(Icons.Rounded.Home),
    APPEARANCE(Icons.Rounded.Palette),
    LAYOUT(Icons.Rounded.GridView),
    ICONS(Icons.Rounded.Style),
    DOCK(Icons.Rounded.Dock),
    WIDGETS(Icons.Rounded.Widgets),
    GESTURES(Icons.Rounded.TouchApp),
    SYSTEM(Icons.Rounded.Security);

    fun title(lang: AppLanguage): String = when (this) {
        ROOT -> lang.tr("Ajustes de Herbarium", "Herbarium Settings")
        APPEARANCE -> lang.tr("Apariencia y fondo", "Appearance & wallpaper")
        LAYOUT -> lang.tr("Inicio y páginas", "Home & pages")
        ICONS -> lang.tr("Iconos y cajón", "Icons & drawer")
        DOCK -> lang.tr("Dock inferior", "Bottom dock")
        WIDGETS -> lang.tr("Widgets", "Widgets")
        GESTURES -> lang.tr("Gestos", "Gestures")
        SYSTEM -> lang.tr("Sistema y permisos", "System & permissions")
    }

    fun subtitle(lang: AppLanguage): String = when (this) {
        ROOT -> lang.tr("Personaliza tu lanzador", "Customize your launcher")
        APPEARANCE -> lang.tr("Tema, idioma, acento y fondo de pantalla", "Theme, language, accent and wallpaper")
        LAYOUT -> lang.tr("Rejilla, páginas y rotación", "Grid, pages and rotation")
        ICONS -> lang.tr("Forma, tamaño, etiquetas y packs", "Shape, size, labels and icon packs")
        DOCK -> lang.tr("Estilo, opacidad, dimensiones y separador", "Style, opacity, dimensions and separator")
        WIDGETS -> lang.tr("Estilo visual y bordes de widgets", "Widget visual style and borders")
        GESTURES -> lang.tr("Doble toque para bloquear y deslizamientos", "Double tap to lock and swipes")
        SYSTEM -> lang.tr("Launcher predeterminado y accesos", "Default launcher and permissions")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: SeedbedSettings,
    iconPacks: List<IconPackInfo>,
    isDefaultLauncher: Boolean,
    hasMediaAccess: Boolean,
    hasUsageAccess: Boolean,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onOpenPlayStorePacks: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenWidgets: () -> Unit,
    onAddHomeScreen: () -> Unit,
    canDeleteCurrentPage: Boolean,
    onDeleteCurrentPage: () -> Unit,
    previewDockItems: List<HomeItemEntity> = emptyList(),
    previewFolders: List<FolderEntity> = emptyList(),
    pages: List<LauncherPageEntity> = emptyList(),
    currentPage: LauncherPageEntity? = null,
    defaultHomePageId: Long = 0L,
    onSetDefaultHomePage: (LauncherPageEntity) -> Unit = {},
    isCurrentLandscape: Boolean = false,
    resolveApp: (String?) -> ResolvedApp? = { null },
    effectiveShape: (String?) -> IconShapeType = { settings.iconShape },
    appsInFolder: (Long) -> List<ResolvedApp> = { emptyList() },
    loadIcon: suspend (String, String?) -> ImageBitmap? = { _, _ -> null },
    getCachedIcon: (String, String?) -> ImageBitmap? = { _, _ -> null },
    onToggleDockSeparatorFolder: (Long) -> Unit = {},
    onCreateDockSeparatorFolder: (name: String, colorTag: String, fillBackground: Boolean) -> Unit = { _, _, _ -> },
    onDefaultLauncherChanged: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ext = SeedbedThemeDefaults.colors
    val lang = LocalAppLanguage.current
    var currentSection by remember { mutableStateOf(SettingsSection.ROOT) }
    var dockTab by remember { mutableIntStateOf(if (isCurrentLandscape) 1 else 0) } // 0 = Vertical, 1 = Horizontal
    var wallpaperTab by remember { mutableIntStateOf(if (isCurrentLandscape) 1 else 0) } // 0 = Vertical, 1 = Horizontal
    var pickingWallpaperForLandscape by remember { mutableStateOf(false) }
    var iconZoneTab by remember { mutableStateOf(IconZone.HOME) }
    var isSavingWallpaper by remember { mutableStateOf(false) }
    var pendingCropPath by remember { mutableStateOf<String?>(null) }
    var pendingCropLandscape by remember { mutableStateOf(false) }
    var showNewDockFolderForm by remember { mutableStateOf(false) }
    var newDockFolderName by remember { mutableStateOf("") }
    var newDockFolderColor by remember { mutableStateOf("sage") }
    var newDockFolderFill by remember { mutableStateOf(false) }

    // Local draft state keeps sliders & live preview at 120fps and persists to DataStore on drag finish
    var draftSettings by remember { mutableStateOf(settings) }
    var isSliderDragging by remember { mutableStateOf(false) }
    LaunchedEffect(settings) {
        if (!isSliderDragging) {
            draftSettings = settings
        }
    }
    val activeSettings = draftSettings

    fun commitSettings(transform: (SeedbedSettings) -> SeedbedSettings) {
        val next = transform(draftSettings)
        draftSettings = next
        onUpdateSettings { transform(it) }
    }

    fun previewSlider(transform: (SeedbedSettings) -> SeedbedSettings) {
        isSliderDragging = true
        draftSettings = transform(draftSettings)
    }

    fun commitSlider() {
        isSliderDragging = false
        val snapshot = draftSettings
        onUpdateSettings { snapshot }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        onDefaultLauncherChanged()
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetLandscape = pickingWallpaperForLandscape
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
                    commitSettings {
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
                    pendingCropLandscape = targetLandscape
                    pendingCropPath = savedPath
                } else {
                    Toast.makeText(context, lang.tr("No se pudo cargar la imagen", "Could not load image"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val hasLockAccessibility = remember(currentSection, settings.doubleTapToLock) {
        SeedbedAccessibilityService.isEnabled(context)
    }

    // Runs directly on the Activity's OnBackPressedDispatcher (no Dialog window swallowing Back!)
    BackHandler(enabled = true) {
        if (currentSection != SettingsSection.ROOT) {
            currentSection = SettingsSection.ROOT
        } else {
            onDismiss()
        }
    }

    // Full-screen in-window Settings panel (keeps dark mode contrast exact and Back navigation reliable)
    Surface(
        color = ext.elevatedSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("settings_fullscreen_surface")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header (shows back arrow inside sub-menus and close button at top right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentSection != SettingsSection.ROOT) {
                    IconButton(
                        onClick = { currentSection = SettingsSection.ROOT },
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Volver a ajustes", "Back to settings")
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentSection.title(lang),
                        style = if (currentSection == SettingsSection.ROOT) {
                            MaterialTheme.typography.headlineLarge
                        } else {
                            MaterialTheme.typography.headlineMedium
                        }
                    )
                    Text(
                        text = currentSection.subtitle(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("Cerrar ajustes", "Close settings")
                    )
                }
            }

                // Pinned 1:1 live preview rendering the EXACT DynamicDock composable with instant draftSettings
                if (currentSection == SettingsSection.DOCK) {
                    DockLivePreview(
                        settings = activeSettings,
                        isLandscapePreview = dockTab == 1,
                        dockItems = previewDockItems,
                        folders = previewFolders,
                        resolveApp = resolveApp,
                        effectiveShape = { pkg ->
                            resolveApp(pkg)?.customShape ?: activeSettings.effectiveShapeDock()
                        },
                        appsInFolder = appsInFolder,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AnimatedContent(
                        targetState = currentSection,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "settingsSubmenuTransition"
                    ) { section ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                    when (section) {
                        SettingsSection.ROOT -> {
                            // Logical sub-menu hub (each setting lives in one clear home)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    val menuEntries = listOf(
                                        SettingsSection.APPEARANCE to "${activeSettings.themeMode.localizedLabel(lang)} · ${lang.code.uppercase()}",
                                        SettingsSection.LAYOUT to if (activeSettings.independentHomeLayouts) tr("Independientes", "Independent") else "${activeSettings.homeColsPortrait}×${activeSettings.homeRowsPortrait}",
                                        SettingsSection.ICONS to if (activeSettings.syncIconAppearance) activeSettings.iconShape.localizedLabel(lang) else tr("Por zona", "Per zone"),
                                        SettingsSection.DOCK to if (activeSettings.dockExpandInLandscape) tr("8 → Todos", "8 → All") else "${(activeSettings.dockOpacity * 100).toInt()}%",
                                        SettingsSection.WIDGETS to if (activeSettings.applyDockStyleToWidgets) tr("Sincronizado", "Synced") else tr("Independiente", "Independent"),
                                        SettingsSection.GESTURES to (if (activeSettings.doubleTapToLock) tr("Bloqueo activo", "Lock active") else tr("Configurar", "Configure")),
                                        SettingsSection.SYSTEM to (if (isDefaultLauncher) "Herbarium" else tr("Permisos", "Permissions"))
                                    )
                                    menuEntries.forEachIndexed { idx, (target, badge) ->
                                        SettingsMenuRow(
                                            icon = target.icon,
                                            title = target.title(lang),
                                            subtitle = target.subtitle(lang),
                                            badgeText = badge,
                                            testTag = "settings_menu_${target.name.lowercase()}",
                                            onClick = { currentSection = target }
                                        )
                                        if (idx < menuEntries.lastIndex) {
                                            HorizontalDivider(
                                                color = ext.border.copy(alpha = 0.7f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSection.APPEARANCE -> {
                            SettingsSectionCard(tr("Tema visual", "Visual theme"), Icons.Rounded.Palette) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        val selected = settings.themeMode == mode
                                        val icon = when (mode) {
                                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                                            ThemeMode.AUTO -> Icons.Rounded.AutoMode
                                        }
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                            label = { Text(mode.localizedLabel(lang)) },
                                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("theme_chip_${mode.name.lowercase()}")
                                        )
                                    }
                                }
                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .border(1.dp, ext.border, androidx.compose.foundation.shape.CircleShape)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("Acento según el fondo", "Wallpaper-based accent"),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = if (activeSettings.dynamicWallpaperAccent) {
                                                tr(
                                                    "Se adapta automáticamente al color del fondo actual",
                                                    "Automatically adapts to the current wallpaper colors"
                                                )
                                            } else {
                                                tr(
                                                    "Usando acento verde salvia clásico",
                                                    "Using classic sage green accent"
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText
                                        )
                                    }
                                    Switch(
                                        checked = activeSettings.dynamicWallpaperAccent,
                                        onCheckedChange = { enabled ->
                                            commitSettings { it.copy(dynamicWallpaperAccent = enabled) }
                                        },
                                        colors = SeedbedThemeDefaults.switchColors(),
                                        modifier = Modifier.testTag("dynamic_wallpaper_accent_switch")
                                    )
                                }
                            }

                            SettingsSectionCard(tr("Idioma", "Language"), Icons.Rounded.Translate) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppLanguage.entries.forEach { option ->
                                        val selected = activeSettings.appLanguage == option
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitSettings { it.copy(appLanguage = option) } },
                                            label = { Text(option.label) },
                                            leadingIcon = if (selected) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("language_chip_${option.code}")
                                        )
                                    }
                                }
                            }

                            SettingsSectionCard(tr("Lienzo de fondo", "Wallpaper canvas"), Icons.Rounded.Image) {
                                ToggleRow(
                                    label = tr("Fondo independiente en horizontal", "Separate landscape wallpaper"),
                                    checked = activeSettings.separateLandscapeWallpaper,
                                    subtitle = tr("Muestra otro fondo al girar el teléfono o tableta", "Show a different wallpaper when rotating"),
                                    testTag = "wallpaper_separate_landscape_switch"
                                ) { separate ->
                                    if (separate) {
                                        wallpaperTab = if (isCurrentLandscape) 1 else 0
                                    }
                                    commitSettings { it.copy(separateLandscapeWallpaper = separate) }
                                }

                                ToggleRow(
                                    label = tr("Transición con desenfoque (Blur)", "Blur transition"),
                                    checked = activeSettings.wallpaperBlurTransition,
                                    subtitle = tr("Suaviza con blur el cambio entre fondos", "Smoothly blur when switching wallpapers"),
                                    testTag = "wallpaper_blur_transition_switch"
                                ) { blurEnabled ->
                                    commitSettings { it.copy(wallpaperBlurTransition = blurEnabled) }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = tr("Desenfoque al volver al inicio", "Blur on return to home"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.mutedText
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ResumeBlurMode.entries.forEach { mode ->
                                            val selected = activeSettings.resumeBlurMode == mode
                                            FilterChip(
                                                selected = selected,
                                                onClick = { commitSettings { it.copy(resumeBlurMode = mode, resumeBlurEnabled = mode != ResumeBlurMode.OFF) } },
                                                label = { Text(mode.localizedLabel(lang), maxLines = 1) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("resume_blur_mode_${mode.name.lowercase()}")
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${ResumeBlurMode.CONTENT_ONLY.localizedLabel(lang)}: ${ResumeBlurMode.CONTENT_ONLY.localizedDescription(lang)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (activeSettings.resumeBlurMode == ResumeBlurMode.CONTENT_ONLY) MaterialTheme.colorScheme.onSurface else ext.mutedText
                                            )
                                            Text(
                                                text = "${ResumeBlurMode.FULL.localizedLabel(lang)}: ${ResumeBlurMode.FULL.localizedDescription(lang)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (activeSettings.resumeBlurMode == ResumeBlurMode.FULL) MaterialTheme.colorScheme.onSurface else ext.mutedText
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ToggleRow(
                                        label = tr("Notificaciones de acciones", "Action notifications"),
                                        checked = activeSettings.showActionToasts,
                                        subtitle = tr("Muestra avisos breves al mover, añadir o enviar widgets al fondo", "Show brief notices when moving, adding, or layering widgets"),
                                        testTag = "action_toasts_switch"
                                    ) { enabled ->
                                        commitSettings { it.copy(showActionToasts = enabled) }
                                    }
                                    if (activeSettings.showActionToasts) {
                                        Text(
                                            text = tr("Posición del aviso flotante", "Floating notice position"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ext.mutedText
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ActionToastPosition.entries.forEach { pos ->
                                                val selected = activeSettings.actionToastPosition == pos
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { commitSettings { it.copy(actionToastPosition = pos) } },
                                                    label = { Text(pos.localizedLabel(lang), maxLines = 1) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("action_toast_pos_${pos.name.lowercase()}")
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (activeSettings.actionToastPosition == ActionToastPosition.BOTTOM_DOCK) {
                                                tr(
                                                    "Sale desde detrás del dock y se oculta suavemente. En horizontal se mantiene compacto.",
                                                    "Emerges from behind the dock and tucks back in. Stays compact in landscape."
                                                )
                                            } else {
                                                tr(
                                                    "Aparece brevemente en la parte superior de la pantalla.",
                                                    "Briefly appears at the top of the screen."
                                                )
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText
                                        )
                                    }
                                }

                                if (activeSettings.separateLandscapeWallpaper) {
                                    PrimaryTabRow(
                                        selectedTabIndex = wallpaperTab,
                                        containerColor = Color.Transparent,
                                        modifier = Modifier.testTag("wallpaper_orientation_tabs")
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
                                }

                                val editingLandscape = activeSettings.separateLandscapeWallpaper && wallpaperTab == 1
                                val editedTone = activeSettings.effectiveWallpaperTone(editingLandscape)
                                val editedDim = activeSettings.effectiveSystemWallpaperDim(editingLandscape)
                                val editedCustomPath = activeSettings.effectiveCustomWallpaperPath(editingLandscape)
                                val editedCustomVersion = activeSettings.effectiveCustomWallpaperVersion(editingLandscape)

                                // Large live preview showing true orientation proportions; tap to crop/zoom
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
                                                .widthIn(max = 200.dp)
                                                .fillMaxWidth()
                                                .aspectRatio(9f / 16f)
                                        })
                                            .clip(thumbShape)
                                            .border(0.75.dp, ext.border, thumbShape)
                                            .then(
                                                if (editedCustomPath != null) {
                                                    Modifier.clickable {
                                                        pendingCropLandscape = editingLandscape
                                                        pendingCropPath = editedCustomPath
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .testTag("wallpaper_orientation_preview")
                                    ) {
                                        WallpaperBackdrop(
                                            mode = WallpaperMode.CUSTOM_PHOTO,
                                            wallpaperTone = editedTone,
                                            toneIntensity = editedDim,
                                            customWallpaperPath = editedCustomPath,
                                            customWallpaperVersion = editedCustomVersion,
                                            enableBlurTransition = activeSettings.wallpaperBlurTransition,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.Black.copy(alpha = 0.50f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    !activeSettings.separateLandscapeWallpaper -> lang.tr("Ambos modos", "Both modes")
                                                    editingLandscape -> lang.tr("Horizontal", "Landscape")
                                                    else -> lang.tr("Vertical", "Portrait")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (editedCustomPath != null) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color.Black.copy(alpha = 0.58f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(10.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable {
                                                        pendingCropLandscape = editingLandscape
                                                        pendingCropPath = editedCustomPath
                                                    }
                                            ) {
                                                Text(
                                                    text = lang.tr("Encuadrar / Zoom", "Crop / Zoom"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (pendingCropPath != null) {
                                    WallpaperCropDialog(
                                        wallpaperPath = pendingCropPath!!,
                                        isLandscapeTarget = pendingCropLandscape,
                                        onSaved = { newVersion ->
                                            val isLand = pendingCropLandscape
                                            pendingCropPath = null
                                            commitSettings { s ->
                                                if (isLand) {
                                                    s.copy(landscapeCustomWallpaperVersion = newVersion)
                                                } else {
                                                    s.copy(customWallpaperVersion = newVersion)
                                                }
                                            }
                                            Toast.makeText(
                                                context,
                                                if (isLand) lang.tr("Fondo horizontal actualizado", "Landscape wallpaper updated")
                                                else lang.tr("Fondo actualizado", "Wallpaper updated"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onDismiss = { pendingCropPath = null }
                                    )
                                }

                                Button(
                                    onClick = {
                                        pickingWallpaperForLandscape = editingLandscape
                                        wallpaperPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isSavingWallpaper,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_pick_photo_wallpaper_button")
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        when {
                                            isSavingWallpaper -> tr("Guardando foto…", "Saving photo…")
                                            editingLandscape -> tr("Elegir foto para horizontal", "Pick photo for landscape")
                                            activeSettings.separateLandscapeWallpaper -> tr("Elegir foto para vertical", "Pick photo for portrait")
                                            else -> tr("Elegir foto de galería", "Pick photo from gallery")
                                        }
                                    )
                                }

                                if (editedCustomPath != null) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val ok = WallpaperHelper.applyToSystemWallpaper(context, editedCustomPath)
                                                Toast.makeText(
                                                    context,
                                                    if (ok) lang.tr("Aplicado al fondo del sistema", "Applied to system wallpaper")
                                                    else lang.tr("No se pudo aplicar al sistema", "Could not apply to system"),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("settings_apply_system_wallpaper_button")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("Aplicar foto al fondo del sistema", "Apply photo as system wallpaper"))
                                    }
                                }

                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))

                                Text(
                                    text = tr("Luminosidad del fondo", "Wallpaper brightness"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.mutedText
                                )
                                Text(
                                    text = tr(
                                        "Sin capa semitransparente por defecto. Elige si prefieres mantenerlo original u oscurecerlo.",
                                        "No tint layer by default. Choose Original or Darken."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WallpaperTone.entries.forEach { tone ->
                                        val selected = editedTone == tone
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                commitSettings {
                                                    if (editingLandscape) {
                                                        val nextDim = when (tone) {
                                                            WallpaperTone.NONE -> 0f
                                                            WallpaperTone.DARKEN ->
                                                                if (it.landscapeSystemWallpaperDim <= 0.01f) 0.25f else it.landscapeSystemWallpaperDim
                                                        }
                                                        it.copy(
                                                            landscapeWallpaperTone = tone,
                                                            landscapeSystemWallpaperDim = nextDim
                                                        )
                                                    } else {
                                                        val nextDim = when (tone) {
                                                            WallpaperTone.NONE -> 0f
                                                            WallpaperTone.DARKEN ->
                                                                if (it.systemWallpaperDim <= 0.01f) 0.25f else it.systemWallpaperDim
                                                        }
                                                        it.copy(
                                                            wallpaperTone = tone,
                                                            systemWallpaperDim = nextDim
                                                        )
                                                    }
                                                }
                                            },
                                            label = { Text(tone.localizedLabel(lang)) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("wallpaper_tone_${tone.name.lowercase()}")
                                        )
                                    }
                                }
                                if (editedTone == WallpaperTone.DARKEN) {
                                    LabeledSlider(
                                        label = tr("Intensidad de oscurecimiento", "Darken intensity"),
                                        valueText = "${(editedDim * 100).toInt()}%",
                                        value = editedDim,
                                        valueRange = 0f..0.85f,
                                        onValueChangeFinished = ::commitSlider,
                                        onValueChange = { v ->
                                            previewSlider {
                                                if (editingLandscape) it.copy(landscapeSystemWallpaperDim = v)
                                                else it.copy(systemWallpaperDim = v)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        SettingsSection.ICONS -> {
                            SettingsSectionCard(tr("Estilo de iconos y etiquetas", "Icon style & labels"), Icons.Rounded.Style) {
                                ToggleRow(
                                    label = tr("Sincronizar tamaño y forma", "Sync size & shape"),
                                    checked = activeSettings.syncIconAppearance,
                                    subtitle = tr(
                                        "Ajusta Inicio, Dock y Cajón por igual o por separado",
                                        "Adjust Home, Dock and Drawer together or separately"
                                    ),
                                    testTag = "icons_sync_appearance_switch"
                                ) { synced ->
                                    commitSettings { it.copy(syncIconAppearance = synced) }
                                }

                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))

                                if (activeSettings.syncIconAppearance) {
                                    Text(tr("Forma global", "Global shape"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconShapeType.entries.forEach { shape ->
                                            val selected = activeSettings.iconShape == shape
                                            FilterChip(
                                                selected = selected,
                                                onClick = { commitSettings { it.copy(iconShape = shape) } },
                                                label = { Text(shape.localizedLabel(lang)) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(shape.toComposeShape())
                                                            .background(
                                                                if (selected) MaterialTheme.colorScheme.primary
                                                                else ext.mutedText.copy(alpha = 0.45f)
                                                            )
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    LabeledSlider(
                                        label = tr("Tamaño de icono (Inicio, Dock y Cajón)", "Icon size (Home, Dock & Drawer)"),
                                        valueText = "${activeSettings.iconSizeDp.toInt()} dp",
                                        value = activeSettings.iconSizeDp,
                                        valueRange = 36f..72f,
                                        onValueChangeFinished = ::commitSlider,
                                        onValueChange = { v -> previewSlider { it.copy(iconSizeDp = v) } }
                                    )
                                } else {
                                    PrimaryTabRow(
                                        selectedTabIndex = iconZoneTab.ordinal,
                                        containerColor = Color.Transparent
                                    ) {
                                        IconZone.entries.forEach { zone ->
                                            Tab(
                                                selected = iconZoneTab == zone,
                                                onClick = { iconZoneTab = zone },
                                                text = { Text(zone.localizedLabel(lang)) }
                                            )
                                        }
                                    }

                                    val currentZoneShape = when (iconZoneTab) {
                                        IconZone.HOME -> activeSettings.effectiveShapeHome()
                                        IconZone.DOCK -> activeSettings.effectiveShapeDock()
                                        IconZone.DRAWER -> activeSettings.effectiveShapeDrawer()
                                    }
                                    val currentZoneSize = when (iconZoneTab) {
                                        IconZone.HOME -> activeSettings.iconSizeHomeDp
                                        IconZone.DOCK -> activeSettings.iconSizeDockDp
                                        IconZone.DRAWER -> activeSettings.iconSizeDrawerDp
                                    }
                                    val zoneSizeRange = if (iconZoneTab == IconZone.DOCK) 30f..68f else 36f..72f

                                    Text(
                                        text = tr(
                                            "Forma en ${iconZoneTab.localizedLabel(lang)}",
                                            "Shape in ${iconZoneTab.localizedLabel(lang)}"
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.mutedText
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconShapeType.entries.forEach { shape ->
                                            val selected = currentZoneShape == shape
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    commitSettings { cur ->
                                                        when (iconZoneTab) {
                                                            IconZone.HOME -> cur.copy(iconShapeHome = shape)
                                                            IconZone.DOCK -> cur.copy(iconShapeDock = shape)
                                                            IconZone.DRAWER -> cur.copy(iconShapeDrawer = shape)
                                                        }
                                                    }
                                                },
                                                label = { Text(shape.localizedLabel(lang)) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(shape.toComposeShape())
                                                            .background(
                                                                if (selected) MaterialTheme.colorScheme.primary
                                                                else ext.mutedText.copy(alpha = 0.45f)
                                                            )
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    LabeledSlider(
                                        label = tr(
                                            "Tamaño en ${iconZoneTab.localizedLabel(lang)}",
                                            "Size in ${iconZoneTab.localizedLabel(lang)}"
                                        ),
                                        valueText = "${currentZoneSize.toInt()} dp",
                                        value = currentZoneSize,
                                        valueRange = zoneSizeRange,
                                        onValueChangeFinished = ::commitSlider,
                                        onValueChange = { v ->
                                            previewSlider { cur ->
                                                when (iconZoneTab) {
                                                    IconZone.HOME -> cur.copy(iconSizeHomeDp = v)
                                                    IconZone.DOCK -> cur.copy(iconSizeDockDp = v)
                                                    IconZone.DRAWER -> cur.copy(iconSizeDrawerDp = v)
                                                }
                                            }
                                        }
                                    )
                                }

                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                                ToggleRow(tr("Mostrar nombres en inicio", "Show labels on home"), activeSettings.showLabelsHome) { v ->
                                    commitSettings { it.copy(showLabelsHome = v) }
                                }
                                ToggleRow(
                                    label = tr("Etiquetas en doble línea", "Two-line app labels"),
                                    checked = activeSettings.doubleLineLabels,
                                    testTag = "settings_double_line_labels_switch",
                                    subtitle = tr(
                                        "En Inicio, Carpetas, Cajón y Dock",
                                        "On Home, Folders, Drawer and Dock"
                                    )
                                ) { v ->
                                    commitSettings { it.copy(doubleLineLabels = v) }
                                }
                                ToggleRow(
                                    label = tr("Notificaciones con número", "Notification count badges"),
                                    checked = activeSettings.showNotificationBadges,
                                    testTag = "settings_notification_badges_switch",
                                    subtitle = tr(
                                        "Muestra el contador en iconos · Requiere acceso a notificaciones",
                                        "Shows count badge on icons · Requires notification access"
                                    )
                                ) { v ->
                                    commitSettings { it.copy(showNotificationBadges = v) }
                                }

                                AnimatedVisibility(visible = activeSettings.showNotificationBadges) {
                                    val badgeStyle = com.example.ui.components.rememberNotificationBadgeStyle(activeSettings)
                                    val bgSwatches: List<Pair<Long?, Color>> = listOf(
                                        null to MaterialTheme.colorScheme.error,
                                        0xFFE53935L to Color(0xFFE53935),
                                        0xFFD97757L to Color(0xFFD97757),
                                        0xFFF59E0BL to Color(0xFFF59E0B),
                                        0xFF2E7D32L to Color(0xFF2E7D32),
                                        0xFF5D7B6FL to Color(0xFF5D7B6F),
                                        0xFF2563EBL to Color(0xFF2563EB),
                                        0xFF6366F1L to Color(0xFF6366F1),
                                        0xFF1F2328L to Color(0xFF1F2328),
                                        0xFFFFFFFFL to Color(0xFFFFFFFF)
                                    )
                                    val textSwatches: List<Pair<Long?, Color>> = listOf(
                                        null to MaterialTheme.colorScheme.onError,
                                        0xFFFFFFFFL to Color(0xFFFFFFFF),
                                        0xFF1F2328L to Color(0xFF1F2328),
                                        0xFFF3EFE6L to Color(0xFFF3EFE6),
                                        0xFFFEF3C7L to Color(0xFFFEF3C7),
                                        0xFF2E7D32L to Color(0xFF2E7D32),
                                        0xFFE53935L to Color(0xFFE53935),
                                        0xFF2563EBL to Color(0xFF2563EB)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .border(0.75.dp, ext.border, RoundedCornerShape(14.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            // Live preview row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(modifier = Modifier.size(48.dp)) {
                                                    val previewShape = activeSettings.effectiveShapeHome().toComposeShape()
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(previewShape)
                                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                                            .border(0.75.dp, ext.border, previewShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Apps,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                    com.example.ui.components.NotificationBadgePill(
                                                        count = 4,
                                                        style = badgeStyle,
                                                        modifier = Modifier.align(badgeStyle.alignment)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = tr("Personalizar contador", "Customize badge"),
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = tr("Color de fondo, número y esquina", "Background color, number & corner"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ext.mutedText
                                                    )
                                                }
                                            }

                                            // Corner position selector
                                            Text(
                                                text = tr("Posición", "Position"),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ext.mutedText
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    com.example.data.preferences.BadgePosition.TOP_START to tr("Sup. izq", "Top left"),
                                                    com.example.data.preferences.BadgePosition.TOP_END to tr("Sup. der", "Top right"),
                                                    com.example.data.preferences.BadgePosition.BOTTOM_START to tr("Inf. izq", "Bottom left"),
                                                    com.example.data.preferences.BadgePosition.BOTTOM_END to tr("Inf. der", "Bottom right")
                                                ).forEach { (pos, label) ->
                                                    FilterChip(
                                                        selected = activeSettings.notificationBadgePosition == pos,
                                                        onClick = { commitSettings { it.copy(notificationBadgePosition = pos) } },
                                                        label = { Text(label) },
                                                        modifier = Modifier.testTag("badge_pos_${pos.name.lowercase()}")
                                                    )
                                                }
                                            }

                                            // Background color swatches
                                            Text(
                                                text = tr("Color de fondo", "Background color"),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ext.mutedText
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                bgSwatches.forEachIndexed { idx, (colorValue, color) ->
                                                    val selected = activeSettings.notificationBadgeBgColor == colorValue
                                                    val checkTint = if (
                                                        colorValue == 0xFFFFFFFFL || colorValue == 0xFFF59E0BL
                                                    ) Color(0xFF1F2328) else Color.White
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                commitSettings { it.copy(notificationBadgeBgColor = colorValue) }
                                                            }
                                                            .testTag("badge_bg_swatch_$idx"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(color)
                                                                .border(
                                                                    width = if (selected) 2.5.dp else 1.dp,
                                                                    color = if (selected) MaterialTheme.colorScheme.primary else ext.border,
                                                                    shape = CircleShape
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (selected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = tr("Seleccionado", "Selected"),
                                                                    tint = if (colorValue == null) MaterialTheme.colorScheme.onError else checkTint,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Number text color swatches
                                            Text(
                                                text = tr("Color del número", "Number color"),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ext.mutedText
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                textSwatches.forEachIndexed { idx, (colorValue, color) ->
                                                    val selected = activeSettings.notificationBadgeTextColor == colorValue
                                                    val checkTint = if (
                                                        colorValue == 0xFFFFFFFFL ||
                                                        colorValue == 0xFFF3EFE6L ||
                                                        colorValue == 0xFFFEF3C7L
                                                    ) Color(0xFF1F2328) else Color.White
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                commitSettings { it.copy(notificationBadgeTextColor = colorValue) }
                                                            }
                                                            .testTag("badge_text_swatch_$idx"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(color)
                                                                .border(
                                                                    width = if (selected) 2.5.dp else 1.dp,
                                                                    color = if (selected) MaterialTheme.colorScheme.primary else ext.border,
                                                                    shape = CircleShape
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (selected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = tr("Seleccionado", "Selected"),
                                                                    tint = if (colorValue == null) MaterialTheme.colorScheme.error else checkTint,
                                                                    modifier = Modifier.size(16.dp)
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

                            SettingsSectionCard(tr("Cajón de aplicaciones", "App drawer"), Icons.Rounded.Apps) {
                                StepperRow(
                                    label = tr("Columnas del cajón", "Drawer columns"),
                                    value = settings.drawerColumns,
                                    onDecrement = { onUpdateSettings { it.copy(drawerColumns = it.drawerColumns - 1) } },
                                    onIncrement = { onUpdateSettings { it.copy(drawerColumns = it.drawerColumns + 1) } },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            SettingsSectionCard(tr("Paquetes de iconos", "Icon packs"), Icons.Rounded.Style) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tr("Instalados en el dispositivo", "Installed on device"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                    IconButton(onClick = onRefreshIconPacks) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = tr("Buscar paquetes", "Scan packs"), modifier = Modifier.size(18.dp))
                                    }
                                }

                                IconPackOptionRow(
                                    title = tr("Iconos del sistema", "System icons"),
                                    subtitle = tr("Predeterminados", "Default"),
                                    selected = settings.iconPackPackage == null,
                                    iconBitmap = null,
                                    onClick = { onSelectIconPack(null) }
                                )
                                iconPacks.forEach { pack ->
                                    val bmp = remember(pack.packageName) {
                                        runCatching { pack.icon?.toBitmap(64, 64)?.asImageBitmap() }.getOrNull()
                                    }
                                    IconPackOptionRow(
                                        title = pack.label,
                                        subtitle = pack.packageName,
                                        selected = settings.iconPackPackage == pack.packageName,
                                        iconBitmap = bmp,
                                        onClick = { onSelectIconPack(pack.packageName) }
                                    )
                                }

                                OutlinedButton(
                                    onClick = onOpenPlayStorePacks,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("Buscar paquetes en Google Play", "Browse packs on Google Play"))
                                }
                            }
                        }

                        SettingsSection.LAYOUT -> {
                            SettingsSectionCard(tr("Páginas y orientación", "Pages & orientation"), Icons.Rounded.Home) {
                                ToggleRow(
                                    label = tr("Escritorios vertical y horizontal independientes", "Separate portrait & landscape desktops"),
                                    checked = settings.independentHomeLayouts,
                                    subtitle = tr(
                                        "Cada orientación conserva sus propios iconos, carpetas, widgets y páginas al rotar",
                                        "Each orientation keeps its own icons, folders, widgets and pages"
                                    ),
                                    testTag = "layout_independent_desktops_switch"
                                ) { v ->
                                    onUpdateSettings { it.copy(independentHomeLayouts = v) }
                                }
                                if (canDeleteCurrentPage) {
                                    HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onDeleteCurrentPage()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_delete_current_page_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("Eliminar página actual", "Delete current page"), color = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                                ToggleRow(tr("Ocultar indicador de página", "Hide page indicator"), settings.hidePageIndicator) { v ->
                                    onUpdateSettings { it.copy(hidePageIndicator = v) }
                                }
                                ToggleRow(tr("Ocultar barra de estado", "Hide status bar"), settings.hideStatusBar) { v ->
                                    onUpdateSettings { it.copy(hideStatusBar = v) }
                                }
                                Text(tr("Orientación de pantalla", "Screen orientation"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ScreenOrientationMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = settings.orientationMode == mode,
                                            onClick = { onUpdateSettings { it.copy(orientationMode = mode) } },
                                            label = { Text(mode.localizedLabel(lang)) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("orientation_chip_${mode.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            SettingsSectionCard(tr("Rejillas adaptativas", "Adaptive grids"), Icons.Rounded.GridView) {
                                Text(tr("Pantalla vertical", "Portrait screen"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StepperRow(
                                        tr("Columnas", "Columns"),
                                        settings.homeColsPortrait,
                                        { onUpdateSettings { it.copy(homeColsPortrait = it.homeColsPortrait - 1) } },
                                        { onUpdateSettings { it.copy(homeColsPortrait = it.homeColsPortrait + 1) } },
                                        Modifier.weight(1f)
                                    )
                                    StepperRow(
                                        tr("Filas", "Rows"),
                                        settings.homeRowsPortrait,
                                        { onUpdateSettings { it.copy(homeRowsPortrait = it.homeRowsPortrait - 1) } },
                                        { onUpdateSettings { it.copy(homeRowsPortrait = it.homeRowsPortrait + 1) } },
                                        Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(tr("Pantalla horizontal", "Landscape screen"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StepperRow(
                                        tr("Columnas", "Columns"),
                                        settings.homeColsLandscape,
                                        { onUpdateSettings { it.copy(homeColsLandscape = it.homeColsLandscape - 1) } },
                                        { onUpdateSettings { it.copy(homeColsLandscape = it.homeColsLandscape + 1) } },
                                        Modifier.weight(1f)
                                    )
                                    StepperRow(
                                        tr("Filas", "Rows"),
                                        settings.homeRowsLandscape,
                                        { onUpdateSettings { it.copy(homeRowsLandscape = it.homeRowsLandscape - 1) } },
                                        { onUpdateSettings { it.copy(homeRowsLandscape = it.homeRowsLandscape + 1) } },
                                        Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        SettingsSection.DOCK -> {
                            SettingsSectionCard(tr("Estilo y transparencia", "Style & transparency"), Icons.Rounded.Dock) {
                                Text(tr("Estilo visual", "Visual style"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DockStylePreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = activeSettings.dockStyle == preset,
                                            onClick = { commitSettings { it.copy(dockStyle = preset) } },
                                            label = { Text(preset.localizedLabel(lang)) }
                                        )
                                    }
                                }
                                LabeledSlider(
                                    label = tr("Opacidad del dock", "Dock opacity"),
                                    valueText = "${(activeSettings.dockOpacity * 100).toInt()}%",
                                    value = activeSettings.dockOpacity,
                                    valueRange = 0f..1f,
                                    onValueChangeFinished = ::commitSlider,
                                    onValueChange = { v -> previewSlider { it.copy(dockOpacity = v) } }
                                )
                                LabeledSlider(
                                    label = tr("Grosor del borde sutil", "Subtle border width"),
                                    valueText = "%.1f dp".format(activeSettings.dockBorderWidth),
                                    value = activeSettings.dockBorderWidth,
                                    valueRange = 0f..3f,
                                    onValueChangeFinished = ::commitSlider,
                                    onValueChange = { v -> previewSlider { it.copy(dockBorderWidth = v) } }
                                )
                                LabeledSlider(
                                    label = tr("Radio de esquinas", "Corner radius"),
                                    valueText = "${activeSettings.dockCornerRadius.toInt()} dp",
                                    value = activeSettings.dockCornerRadius,
                                    valueRange = 0f..36f,
                                    onValueChangeFinished = ::commitSlider,
                                    onValueChange = { v -> previewSlider { it.copy(dockCornerRadius = v) } }
                                )
                                LabeledSlider(
                                    label = tr("Sombra / Elevación", "Shadow / Elevation"),
                                    valueText = "${activeSettings.dockElevation.toInt()} dp",
                                    value = activeSettings.dockElevation,
                                    valueRange = 0f..16f,
                                    onValueChangeFinished = ::commitSlider,
                                    onValueChange = { v -> previewSlider { it.copy(dockElevation = v) } }
                                )
                                ToggleRow(tr("Efecto cristal translúcido", "Frosted glass effect"), activeSettings.dockFrostEffect) { v ->
                                    commitSettings { it.copy(dockFrostEffect = v) }
                                }
                                ToggleRow(tr("Mostrar nombres en el dock", "Show labels in dock"), activeSettings.showLabelsDock) { v ->
                                    commitSettings { it.copy(showLabelsDock = v) }
                                }
                                ToggleRow(
                                    label = tr("Expandir dock en horizontal (8 → más)", "Expand dock in landscape (8 → more)"),
                                    checked = activeSettings.dockExpandInLandscape,
                                    subtitle = tr(
                                        "En vertical muestra hasta 8 iconos; en horizontal crece si añades más iconos",
                                        "Shows up to 8 icons in portrait; expands in landscape when adding more"
                                    ),
                                    testTag = "dock_expand_landscape_switch"
                                ) { v ->
                                    commitSettings { it.copy(dockExpandInLandscape = v) }
                                }

                                HorizontalDivider(color = ext.border, modifier = Modifier.padding(vertical = 4.dp))
                                Text(tr("Dimensiones independientes", "Independent dimensions"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                PrimaryTabRow(selectedTabIndex = dockTab, containerColor = Color.Transparent) {
                                    Tab(selected = dockTab == 0, onClick = { dockTab = 0 }, text = { Text(tr("Vertical", "Portrait")) })
                                    Tab(selected = dockTab == 1, onClick = { dockTab = 1 }, text = { Text(tr("Horizontal", "Landscape")) })
                                }

                                if (dockTab == 0) {
                                    LabeledSlider(
                                        tr("Ancho vertical", "Portrait width"),
                                        "${(activeSettings.dockWidthFractionPortrait * 100).toInt()}%",
                                        activeSettings.dockWidthFractionPortrait,
                                        0.45f..0.98f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockWidthFractionPortrait = v) } }
                                    LabeledSlider(
                                        tr("Altura vertical", "Portrait height"),
                                        "${activeSettings.dockHeightPortrait.toInt()} dp",
                                        activeSettings.dockHeightPortrait,
                                        56f..110f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockHeightPortrait = v) } }
                                    LabeledSlider(
                                        tr("Margen inferior", "Bottom margin"),
                                        "${activeSettings.dockBottomOffsetPortrait.toInt()} dp",
                                        activeSettings.dockBottomOffsetPortrait,
                                        0f..48f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockBottomOffsetPortrait = v) } }
                                    LabeledSlider(
                                        tr("Posición horizontal", "Horizontal position"),
                                        biasLabel(activeSettings.dockHorizontalBiasPortrait, lang),
                                        activeSettings.dockHorizontalBiasPortrait,
                                        -1f..1f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockHorizontalBiasPortrait = v) } }
                                } else {
                                    if (activeSettings.dockExpandInLandscape) {
                                        Text(
                                            text = if (activeSettings.dockDoubleTapHideDesktopLandscape) {
                                                tr(
                                                    "Ancho adaptable: crece con los iconos reservando márgenes laterales para el doble toque (sin tocar los bordes).",
                                                    "Adaptive width: expands with icons while reserving side margins for double-tap (never touches edges)."
                                                )
                                            } else {
                                                tr(
                                                    "Ancho adaptable: conserva este ancho base y solo se expande hasta los bordes si los iconos superan su espacio.",
                                                    "Adaptive width: keeps this base width and expands to the edges only when icons overflow."
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LabeledSlider(
                                        tr("Ancho horizontal", "Landscape width"),
                                        "${(activeSettings.dockWidthFractionLandscape * 100).toInt()}%",
                                        activeSettings.dockWidthFractionLandscape,
                                        0.35f..1f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockWidthFractionLandscape = v) } }
                                    LabeledSlider(
                                        tr("Altura horizontal", "Landscape height"),
                                        "${activeSettings.dockHeightLandscape.toInt()} dp",
                                        activeSettings.dockHeightLandscape,
                                        50f..96f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockHeightLandscape = v) } }
                                    LabeledSlider(
                                        tr("Margen inferior", "Bottom margin"),
                                        "${activeSettings.dockBottomOffsetLandscape.toInt()} dp",
                                        activeSettings.dockBottomOffsetLandscape,
                                        0f..40f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockBottomOffsetLandscape = v) } }
                                    LabeledSlider(
                                        tr("Posición horizontal", "Horizontal position"),
                                        biasLabel(activeSettings.dockHorizontalBiasLandscape, lang),
                                        activeSettings.dockHorizontalBiasLandscape,
                                        -1f..1f,
                                        onValueChangeFinished = ::commitSlider
                                    ) { v -> previewSlider { it.copy(dockHorizontalBiasLandscape = v) } }
                                }
                            }

                            SettingsSectionCard(tr("Separador (Drawer y carpetas)", "Separator (Drawer & folders)"), Icons.Rounded.Apps) {
                                ToggleRow(
                                    label = tr("Separador al final del dock", "Separator at end of dock"),
                                    checked = activeSettings.dockSeparatorEnabled,
                                    subtitle = tr(
                                        "Crea un bloque separado para el cajón o carpetas rápidas",
                                        "Creates a separate section for the drawer or quick folders"
                                    ),
                                    testTag = "dock_separator_enabled_switch"
                                ) { enabled ->
                                    commitSettings { cur ->
                                        if (enabled && !cur.dockShowDrawerButton && cur.dockSeparatorFolderIds.isEmpty()) {
                                            cur.copy(dockSeparatorEnabled = true, dockShowDrawerButton = true)
                                        } else {
                                            cur.copy(dockSeparatorEnabled = enabled)
                                        }
                                    }
                                }

                                if (activeSettings.dockSeparatorEnabled) {
                                    ToggleRow(
                                        label = tr("Botón del cajón de apps (Drawer)", "App drawer button"),
                                        checked = activeSettings.dockShowDrawerButton,
                                        subtitle = tr("Abre la lista completa de apps con un toque", "Open all apps with one tap"),
                                        testTag = "dock_separator_drawer_switch"
                                    ) { show ->
                                        commitSettings { it.copy(dockShowDrawerButton = show) }
                                    }

                                    HorizontalDivider(color = ext.border, modifier = Modifier.padding(vertical = 2.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = tr("Carpetas tras el separador", "Folders after separator"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ext.mutedText
                                        )
                                        TextButton(
                                            onClick = { showNewDockFolderForm = !showNewDockFolderForm },
                                            modifier = Modifier.testTag("dock_separator_new_folder_toggle")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (showNewDockFolderForm) tr("Cancelar", "Cancel") else tr("Nueva", "New"))
                                        }
                                    }

                                    if (showNewDockFolderForm) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(0.75.dp, ext.border, RoundedCornerShape(14.dp))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = newDockFolderName,
                                                    onValueChange = { newDockFolderName = it },
                                                    label = { Text(tr("Nombre de carpeta", "Folder name")) },
                                                    placeholder = { Text(tr("Ej. Utilidades", "e.g. Utilities")) },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("dock_new_folder_name_input")
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    NotionTagColors.all.forEach { (key, tagColor) ->
                                                        val isSelected = newDockFolderColor == key
                                                        Box(
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(tagColor)
                                                                .border(
                                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else ext.border,
                                                                    shape = CircleShape
                                                                )
                                                                .clickable { newDockFolderColor = key }
                                                        )
                                                    }
                                                }
                                                ToggleRow(
                                                    label = tr("Rellenar fondo con color", "Fill background with color"),
                                                    checked = newDockFolderFill
                                                ) { newDockFolderFill = it }
                                                Button(
                                                    onClick = {
                                                        onCreateDockSeparatorFolder(
                                                            newDockFolderName,
                                                            newDockFolderColor,
                                                            newDockFolderFill
                                                        )
                                                        newDockFolderName = ""
                                                        showNewDockFolderForm = false
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("dock_new_folder_create_button")
                                                ) {
                                                    Text(tr("Crear y añadir al dock", "Create & add to dock"))
                                                }
                                            }
                                        }
                                    }

                                    if (previewFolders.isEmpty()) {
                                        Text(
                                            text = tr(
                                                "No hay carpetas creadas todavía. Pulsa \"Nueva\" para crear una directamente.",
                                                "No folders yet. Tap \"New\" to create one right away."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            previewFolders.forEach { folder ->
                                                val selected = folder.id in activeSettings.dockSeparatorFolderIds
                                                val tagColor = NotionTagColors.fromKey(folder.colorTag)
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { onToggleDockSeparatorFolder(folder.id) },
                                                    leadingIcon = {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(tagColor)
                                                        )
                                                    },
                                                    trailingIcon = if (selected) {
                                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                                    } else null,
                                                    label = {
                                                        Text(
                                                            text = folder.name,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("dock_sep_folder_chip_${folder.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSection.WIDGETS -> {
                            SettingsSectionCard(tr("Estilo de widgets", "Widget styling"), Icons.Rounded.Widgets) {
                                ToggleRow(
                                    label = tr("Aplicar estilo y bordes del dock a widgets", "Apply dock style & borders to widgets"),
                                    checked = activeSettings.applyDockStyleToWidgets,
                                    subtitle = tr(
                                        "Sincroniza estilo con widgets Herbarium y bordes/curvas con widgets Android",
                                        "Syncs style with Herbarium widgets and borders/corners with Android widgets"
                                    ),
                                    testTag = "dock_apply_to_widgets_switch"
                                ) { v ->
                                    commitSettings { it.copy(applyDockStyleToWidgets = v) }
                                }
                            }
                        }

                        SettingsSection.GESTURES -> {
                            SettingsSectionCard(tr("Gestos en pantalla de inicio", "Home screen gestures"), Icons.Rounded.TouchApp) {
                                ToggleRow(
                                    label = tr("Doble toque para bloquear", "Double tap to lock"),
                                    checked = settings.doubleTapToLock,
                                    testTag = "gesture_double_tap_lock_switch",
                                    subtitle = if (hasLockAccessibility) {
                                        tr(
                                            "Accesibilidad activa · Toca dos veces en espacio vacío",
                                            "Accessibility active · Double tap empty space"
                                        )
                                    } else {
                                        tr(
                                            "Requiere activar Herbarium en Accesibilidad",
                                            "Requires enabling Herbarium in Accessibility"
                                        )
                                    }
                                ) { enabled ->
                                    onUpdateSettings { it.copy(doubleTapToLock = enabled) }
                                    if (enabled && !hasLockAccessibility) {
                                        SeedbedAccessibilityService.openAccessibilitySettings(context)
                                    }
                                }

                                if (settings.doubleTapToLock && !hasLockAccessibility) {
                                    OutlinedButton(
                                        onClick = { SeedbedAccessibilityService.openAccessibilitySettings(context) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("Activar permiso de bloqueo", "Enable lock permission"))
                                    }
                                }

                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))

                                ToggleRow(
                                    label = tr("Deslizar arriba → Cajón de apps", "Swipe up → App drawer"),
                                    checked = settings.swipeUpDrawer,
                                    testTag = "gesture_swipe_up_switch"
                                ) { v ->
                                    onUpdateSettings { it.copy(swipeUpDrawer = v) }
                                }
                                ToggleRow(
                                    label = tr("Deslizar abajo → Notificaciones", "Swipe down → Notifications"),
                                    checked = settings.swipeDownNotifications,
                                    testTag = "gesture_swipe_down_switch"
                                ) { v ->
                                    onUpdateSettings { it.copy(swipeDownNotifications = v) }
                                }
                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                                ToggleRow(
                                    label = tr(
                                        "Doble toque a los lados del dock (Vertical)",
                                        "Double tap dock sides (Portrait)"
                                    ),
                                    checked = settings.dockDoubleTapHideDesktop,
                                    testTag = "gesture_dock_double_tap_hide_switch",
                                    subtitle = tr(
                                        "Zonas vacías a los lados del dock; oculta iconos y widgets (excepto el reloj) con fade",
                                        "Empty zones beside the dock; fades out icons and widgets (except clock)"
                                    )
                                ) { v ->
                                    onUpdateSettings { it.copy(dockDoubleTapHideDesktop = v) }
                                }
                                ToggleRow(
                                    label = tr(
                                        "Doble toque a los lados del dock (Horizontal)",
                                        "Double tap dock sides (Landscape)"
                                    ),
                                    checked = settings.dockDoubleTapHideDesktopLandscape,
                                    testTag = "gesture_dock_double_tap_hide_landscape_switch",
                                    subtitle = tr(
                                        "Independiente y reserva margen lateral para que el dock no pegue a los costados",
                                        "Independent and reserves side margins so the dock doesn't touch screen edges"
                                    )
                                ) { v ->
                                    onUpdateSettings { it.copy(dockDoubleTapHideDesktopLandscape = v) }
                                }
                            }
                        }

                        SettingsSection.SYSTEM -> {
                            SettingsSectionCard(tr("Integración con Android", "Android integration"), Icons.Rounded.Security) {
                                SystemStatusRow(
                                    icon = Icons.Rounded.Home,
                                    title = tr("Launcher predeterminado", "Default launcher"),
                                    status = if (isDefaultLauncher) tr("Herbarium · Cambiar", "Herbarium · Change") else tr("Elegir", "Choose"),
                                    isActive = isDefaultLauncher,
                                    onClick = {
                                        if (isDefaultLauncher) {
                                            openSystemHomeSettings(context)
                                        } else {
                                            requestSeedbedDefaultLauncher(context) { intent ->
                                                roleLauncher.launch(intent)
                                            }
                                        }
                                    }
                                )
                                SystemStatusRow(
                                    icon = Icons.Rounded.Lock,
                                    title = tr("Accesibilidad (Bloquear con doble toque)", "Accessibility (Double tap lock)"),
                                    status = if (hasLockAccessibility) tr("Activo", "Active") else tr("Autorizar", "Authorize"),
                                    isActive = hasLockAccessibility,
                                    onClick = { SeedbedAccessibilityService.openAccessibilitySettings(context) }
                                )
                                SystemStatusRow(
                                    icon = Icons.Rounded.MusicNote,
                                    title = tr("Control multimedia (Widgets)", "Media control (Widgets)"),
                                    status = if (hasMediaAccess) tr("Conectado", "Connected") else tr("Autorizar", "Authorize"),
                                    isActive = hasMediaAccess,
                                    onClick = { MediaSessionHub.openNotificationAccessSettings(context) }
                                )
                                SystemStatusRow(
                                    icon = Icons.Rounded.QueryStats,
                                    title = tr("Historial de apps recientes", "Recent apps history"),
                                    status = if (hasUsageAccess) tr("Activo", "Active") else tr("Autorizar", "Authorize"),
                                    isActive = hasUsageAccess,
                                    onClick = onOpenUsageAccess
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
private fun DockLivePreview(
    settings: SeedbedSettings,
    isLandscapePreview: Boolean,
    dockItems: List<HomeItemEntity>,
    folders: List<FolderEntity>,
    resolveApp: (String?) -> ResolvedApp?,
    effectiveShape: (String?) -> IconShapeType,
    appsInFolder: (Long) -> List<ResolvedApp>,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    getCachedIcon: (String, String?) -> ImageBitmap?
) {
    val ext = SeedbedThemeDefaults.colors
    var useDarkPreviewBackdrop by remember { mutableStateOf(true) }
    val rawDockHeight = (if (isLandscapePreview) settings.dockHeightLandscape else settings.dockHeightPortrait).dp
    val previewBottom = ((if (isLandscapePreview) settings.dockBottomOffsetLandscape else settings.dockBottomOffsetPortrait) * 0.5f).coerceIn(4f, 20f).dp
    val frameHeight = (rawDockHeight + previewBottom + 44.dp).coerceAtLeast(134.dp)
    val frameShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(frameHeight)
            .clip(frameShape)
            .border(0.75.dp, ext.border, frameShape)
            .testTag("dock_live_preview")
    ) {
        val previewTone = settings.effectiveWallpaperTone(isLandscapePreview)
        val previewDim = settings.effectiveSystemWallpaperDim(isLandscapePreview)
        val previewCustomPath = settings.effectiveCustomWallpaperPath(isLandscapePreview)
        val previewCustomVersion = settings.effectiveCustomWallpaperVersion(isLandscapePreview)

        WallpaperBackdrop(
            mode = WallpaperMode.CUSTOM_PHOTO,
            wallpaperTone = previewTone,
            toneIntensity = previewDim,
            customWallpaperPath = previewCustomPath,
            customWallpaperVersion = previewCustomVersion,
            enableBlurTransition = settings.wallpaperBlurTransition,
            modifier = Modifier.fillMaxSize()
        )

        // Top info pills (orientation + opacity)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.48f)
            ) {
                Text(
                    text = if (isLandscapePreview) tr("Vista previa · Horizontal", "Preview · Landscape")
                    else tr("Vista previa · Vertical", "Preview · Portrait"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.48f)
            ) {
                Text(
                    text = "${(settings.dockOpacity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // Exact 1:1 DynamicDock composable so preview matches the real dock pixel for pixel
        DynamicDock(
            dockItems = dockItems,
            folders = folders,
            settings = settings,
            isLandscape = isLandscapePreview,
            isDragHovering = false,
            showNewSlotIndicator = false,
            resolveApp = resolveApp,
            effectiveShape = effectiveShape,
            appsInFolder = appsInFolder,
            loadIcon = loadIcon,
            onAppClick = {},
            onAppLongClick = { _, _, _ -> },
            onFolderClick = {},
            onFolderLongClick = { _, _ -> },
            onDockBoundsChanged = {},
            onOpenDrawerClick = {},
            onEmptyLongClick = {},
            isPreview = true,
            overrideWallpaperLum = null,
            getCachedIcon = getCachedIcon,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    testTag: String,
    onClick: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ext.elevatedSurface)
                .border(0.75.dp, ext.border, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
        }
        Text(badgeText, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = ext.mutedText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: (() -> Unit)? = null,
    onValueChange: (Float) -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SeedbedThemeDefaults.switchColors(),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun IconPackOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    iconBitmap: ImageBitmap?,
    onClick: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ext.elevatedSurface)
                .border(0.5.dp, ext.border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(bitmap = iconBitmap, contentDescription = title, modifier = Modifier.size(30.dp))
            } else {
                Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp), tint = ext.mutedText)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Activo", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SystemStatusRow(
    icon: ImageVector,
    title: String,
    status: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (isActive) MaterialTheme.colorScheme.primary else ext.mutedText)
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            text = status,
            style = MaterialTheme.typography.labelLarge,
            color = if (isActive) MaterialTheme.colorScheme.primary else ext.mutedText
        )
    }
}

private fun biasLabel(bias: Float, lang: AppLanguage): String = when {
    bias < -0.25f -> lang.tr("Izquierda", "Left")
    bias > 0.25f -> lang.tr("Derecha", "Right")
    else -> lang.tr("Centro", "Center")
}

private data class InstalledLauncherInfo(
    val packageName: String,
    val label: String,
    val icon: Bitmap?,
    val isCurrentDefault: Boolean
)

@Composable
private fun DefaultLauncherPickerDialog(
    context: Context,
    isSeedbedDefault: Boolean,
    onRequestSeedbedDefault: () -> Unit,
    onOpenSystemHomeSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    val launchers = remember(context, isSeedbedDefault) {
        queryInstalledLaunchers(context)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ext.elevatedSurface,
        title = {
            Text(tr("Launcher predeterminado", "Default launcher"), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isSeedbedDefault) {
                        tr(
                            "Herbarium es tu pantalla de inicio actual. Puedes cambiar a otro launcher cuando quieras.",
                            "Herbarium is your current home screen. You can switch to another launcher anytime."
                        )
                    } else {
                        tr(
                            "Elige Herbarium como pantalla de inicio predeterminada o selecciona otro launcher instalado.",
                            "Set Herbarium as your default home screen or choose another installed launcher."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    launchers.forEach { entry ->
                        val isSelf = entry.packageName == context.packageName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (entry.isCurrentDefault) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                )
                                .border(
                                    0.75.dp,
                                    if (entry.isCurrentDefault) MaterialTheme.colorScheme.primary else ext.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (isSelf && !isSeedbedDefault) {
                                        onRequestSeedbedDefault()
                                    } else {
                                        onOpenSystemHomeSettings()
                                    }
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ext.elevatedSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (entry.icon != null) {
                                    Image(
                                        bitmap = entry.icon.asImageBitmap(),
                                        contentDescription = entry.label,
                                        modifier = Modifier.size(30.dp)
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = ext.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        entry.isCurrentDefault -> tr("Predeterminado actual", "Current default")
                                        isSelf -> tr("Toca para establecer", "Tap to set")
                                        else -> tr("Toca para cambiar en el sistema", "Tap to switch in system settings")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entry.isCurrentDefault) MaterialTheme.colorScheme.primary else ext.mutedText
                                )
                            }
                            if (entry.isCurrentDefault) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = tr("Activo", "Active"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isSeedbedDefault) {
                Button(
                    onClick = {
                        onRequestSeedbedDefault()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("launcher_dialog_set_seedbed")
                ) {
                    Text(tr("Usar Herbarium", "Use Herbarium"))
                }
            } else {
                Button(
                    onClick = {
                        onOpenSystemHomeSettings()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("launcher_dialog_switch_other")
                ) {
                    Text(tr("Cambiar launcher", "Switch launcher"))
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isSeedbedDefault) {
                    TextButton(onClick = {
                        onOpenSystemHomeSettings()
                        onDismiss()
                    }) {
                        Text(tr("Ajustes", "Settings"))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(tr("Cerrar", "Close"))
                }
            }
        }
    )
}

private fun queryInstalledLaunchers(context: Context): List<InstalledLauncherInfo> {
    val pm = context.packageManager
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val defaultPkg = runCatching {
        @Suppress("DEPRECATION")
        pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }.getOrNull()

    val resolvedList = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(homeIntent, PackageManager.MATCH_ALL)
        }
    }.getOrDefault(emptyList())

    return resolvedList
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != "com.android.settings" }
        .map { info ->
            val pkg = info.activityInfo.packageName
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val iconBmp = runCatching { info.loadIcon(pm).toBitmap(64, 64) }.getOrNull()
            InstalledLauncherInfo(
                packageName = pkg,
                label = label,
                icon = iconBmp,
                isCurrentDefault = pkg == defaultPkg
            )
        }
        .sortedWith(
            compareByDescending<InstalledLauncherInfo> { it.isCurrentDefault }
                .thenByDescending { it.packageName == context.packageName }
                .thenBy { it.label.lowercase() }
        )
}

private fun requestSeedbedDefaultLauncher(context: Context, launchForResult: (Intent) -> Unit) {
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
    openSystemHomeSettings(context)
}

private fun openSystemHomeSettings(context: Context) {
    val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val chooser = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(chooser, "Seleccionar launcher")) }
    }
}

private fun openSystemWallpaperPicker(context: Context) {
    val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Elegir fondo del sistema"))
    }
}
