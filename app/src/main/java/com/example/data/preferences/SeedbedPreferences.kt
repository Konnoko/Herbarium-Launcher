package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.seedbedDataStore by preferencesDataStore(name = "seedbed_settings")

enum class DockStylePreset {
    NOTION_CARD,
    FLOATING_GLASS,
    MINIMAL_OUTLINE
}

enum class WallpaperMode {
    CUSTOM_PHOTO
}

enum class WallpaperTone {
    NONE,
    DARKEN
}

enum class ResumeBlurMode {
    OFF,
    CONTENT_ONLY,
    FULL
}

enum class ScreenOrientationMode {
    AUTO,
    PORTRAIT,
    LANDSCAPE
}

enum class BadgePosition {
    TOP_START,
    TOP_END,
    BOTTOM_START,
    BOTTOM_END
}

enum class ActionToastPosition {
    TOP,
    BOTTOM_DOCK
}

data class TransparentMusicConfig(
    val align: String = "LEFT",
    val showNowPlaying: Boolean = true
)

private fun decodeTransparentMusicConfigs(raw: String): Map<Long, TransparentMusicConfig> {
    if (raw.isBlank()) return emptyMap()
    val result = LinkedHashMap<Long, TransparentMusicConfig>()
    raw.split(';').forEach { entry ->
        val parts = entry.split(':')
        if (parts.size == 3) {
            val id = parts[0].toLongOrNull() ?: return@forEach
            val align = parts[1].uppercase().takeIf { it == "LEFT" || it == "CENTER" || it == "RIGHT" } ?: "LEFT"
            val showNowPlaying = parts[2].toBooleanStrictOrNull() ?: true
            result[id] = TransparentMusicConfig(align = align, showNowPlaying = showNowPlaying)
        }
    }
    return result
}

private fun encodeTransparentMusicConfigs(configs: Map<Long, TransparentMusicConfig>): String {
    if (configs.isEmpty()) return ""
    return configs.entries.joinToString(";") { (id, cfg) ->
        val align = cfg.align.uppercase().takeIf { it == "LEFT" || it == "CENTER" || it == "RIGHT" } ?: "LEFT"
        "$id:$align:${cfg.showNowPlaying}"
    }
}


data class ClockWidgetConfig(
    val depthEnabled: Boolean = true,
    val showDate: Boolean = true,
    val use24Hour: Boolean = true,
    val showColon: Boolean = true,
    val opacity: Float = 1f,
    val colorPreset: String = "WHITE",
    val fontStyle: String = "OSWALD",
    val cutoutPhotoPath: String? = null,
    val cutoutPhotoVersion: Long = 0L,
    val depthMaskPath: String? = null,
    val depthMaskVersion: Long = 0L,
    val tapAppPackage: String? = null,
    val dateTapAppPackage: String? = null
)

data class SeedbedSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val dynamicWallpaperAccent: Boolean = true,
    val orientationMode: ScreenOrientationMode = ScreenOrientationMode.AUTO,
    val wallpaperMode: WallpaperMode = WallpaperMode.CUSTOM_PHOTO,
    val wallpaperTone: WallpaperTone = WallpaperTone.NONE,
    val systemWallpaperDim: Float = 0f,
    val customWallpaperPath: String? = null,
    val customWallpaperVersion: Long = 0L,
    // Independent wallpaper configuration for Landscape mode
    val separateLandscapeWallpaper: Boolean = false,
    val landscapeWallpaperMode: WallpaperMode = WallpaperMode.CUSTOM_PHOTO,
    val landscapeWallpaperTone: WallpaperTone = WallpaperTone.NONE,
    val landscapeSystemWallpaperDim: Float = 0f,
    val landscapeCustomWallpaperPath: String? = null,
    val landscapeCustomWallpaperVersion: Long = 0L,
    val wallpaperBlurTransition: Boolean = true,
    val resumeBlurEnabled: Boolean = true,
    val resumeBlurMode: ResumeBlurMode = ResumeBlurMode.FULL,
    val iconShape: IconShapeType = IconShapeType.SQUIRCLE,
    val iconPackPackage: String? = null,
    val showLabelsHome: Boolean = true,
    val showLabelsDock: Boolean = false,
    val doubleLineLabels: Boolean = false,
    val showNotificationBadges: Boolean = false,
    val notificationBadgeBgColor: Long? = null,
    val notificationBadgeTextColor: Long? = null,
    val notificationBadgePosition: BadgePosition = BadgePosition.BOTTOM_END,
    val hideStatusBar: Boolean = false,
    val showActionToasts: Boolean = true,
    val actionToastPosition: ActionToastPosition = ActionToastPosition.TOP,
    val transparentMusicAlign: String = "LEFT",
    val transparentMusicShowNowPlaying: Boolean = true,
    val transparentMusicConfigs: Map<Long, TransparentMusicConfig> = emptyMap(),
    val iconSizeDp: Float = 54f,
    // Synced vs independent icon size & shape across Home / Dock / Drawer
    val syncIconAppearance: Boolean = true,
    val iconSizeHomeDp: Float = 54f,
    val iconSizeDockDp: Float = 50f,
    val iconSizeDrawerDp: Float = 54f,
    val iconShapeHome: IconShapeType? = null,
    val iconShapeDock: IconShapeType? = null,
    val iconShapeDrawer: IconShapeType? = null,
    // Home grid per orientation
    val homeColsPortrait: Int = 4,
    val homeRowsPortrait: Int = 6,
    val homeColsLandscape: Int = 7,
    val homeRowsLandscape: Int = 4,
    val independentHomeLayouts: Boolean = false,
    val defaultHomePagePortraitId: Long = 0L,
    val defaultHomePageLandscapeId: Long = 0L,
    // Drawer
    val drawerColumns: Int = 4,
    val drawerSortAZ: Boolean = true,
    val drawerCustomOrder: List<String> = emptyList(),
    // Page indicator
    val hidePageIndicator: Boolean = false,
    // Gestures
    val doubleTapToLock: Boolean = false,
    val dockDoubleTapHideDesktop: Boolean = true,
    val dockDoubleTapHideDesktopLandscape: Boolean = true,
    val swipeDownNotifications: Boolean = true,
    val swipeUpDrawer: Boolean = true,
    // Dock visual styling (+ optional widget sync)
    val dockStyle: DockStylePreset = DockStylePreset.NOTION_CARD,
    val dockOpacity: Float = 0.88f,
    val dockBorderWidth: Float = 1f,
    val dockCornerRadius: Float = 24f,
    val dockFrostEffect: Boolean = true,
    val dockElevation: Float = 6f,
    val applyDockStyleToWidgets: Boolean = true,
    val dockExpandInLandscape: Boolean = false,
    val dockSeparatorEnabled: Boolean = false,
    val dockShowDrawerButton: Boolean = false,
    val dockSeparatorFolderIds: List<Long> = emptyList(),
    // Independent Dock dimensions & coordinates — Portrait
    val dockHeightPortrait: Float = 76f,
    val dockWidthFractionPortrait: Float = 0.92f,
    val dockBottomOffsetPortrait: Float = 14f,
    val dockHorizontalBiasPortrait: Float = 0f, // -1f..1f
    // Independent Dock dimensions & coordinates — Landscape
    val dockHeightLandscape: Float = 64f,
    val dockWidthFractionLandscape: Float = 0.62f,
    val dockBottomOffsetLandscape: Float = 10f,
    val dockHorizontalBiasLandscape: Float = 0f,
    // Depth Clock widget customization
    val clockDepthEnabled: Boolean = true,
    val clockShowDate: Boolean = true,
    val clockUse24Hour: Boolean = true,
    val clockShowColon: Boolean = true,
    val clockOpacity: Float = 1f,
    val clockColorPreset: String = "WHITE", // WHITE, ADAPTIVE, ACCENT
    val clockFontStyle: String = "OSWALD", // OSWALD, MODERN, EDITORIAL
    val clockCutoutPhotoPath: String? = null,
    val clockCutoutPhotoVersion: Long = 0L,
    val clockDepthMaskPath: String? = null,
    val clockDepthMaskVersion: Long = 0L,
    val clockTapAppPackage: String? = null,
    val clockDateTapAppPackage: String? = null,
    // Independent Depth Clock widget customization — Landscape (used when independentHomeLayouts is active)
    val landscapeClockDepthEnabled: Boolean = true,
    val landscapeClockShowDate: Boolean = true,
    val landscapeClockUse24Hour: Boolean = true,
    val landscapeClockShowColon: Boolean = true,
    val landscapeClockOpacity: Float = 1f,
    val landscapeClockColorPreset: String = "WHITE",
    val landscapeClockFontStyle: String = "OSWALD",
    val landscapeClockCutoutPhotoPath: String? = null,
    val landscapeClockCutoutPhotoVersion: Long = 0L,
    val landscapeClockDepthMaskPath: String? = null,
    val landscapeClockDepthMaskVersion: Long = 0L,
    val landscapeClockTapAppPackage: String? = null,
    val landscapeClockDateTapAppPackage: String? = null,
    // Depth Clock editor ergonomics
    val clockBrushOffsetDp: Float = 40f,
    val clockBrushStabilizer: Boolean = true,
    // Dedicated Bluetooth widget
    val pinnedBluetoothAddress: String? = null,
    val bluetoothWidgetBackground: Boolean = true,
    // Onboarding / seeded flag
    val isSeeded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val hasShownLaunchOverlay: Boolean = false,
    val hideClockMaskIntro: Boolean = false,
    val herbariumIconSetId: String = "SET_01"
) {
    fun effectiveIconSizeHome(): Float = if (syncIconAppearance) iconSizeDp else iconSizeHomeDp
    fun effectiveIconSizeDock(): Float = if (syncIconAppearance) iconSizeDp else iconSizeDockDp
    fun effectiveIconSizeDrawer(): Float = if (syncIconAppearance) iconSizeDp else iconSizeDrawerDp

    fun effectiveShapeHome(): IconShapeType = if (syncIconAppearance) iconShape else (iconShapeHome ?: iconShape)
    fun effectiveShapeDock(): IconShapeType = if (syncIconAppearance) iconShape else (iconShapeDock ?: iconShape)
    fun effectiveShapeDrawer(): IconShapeType = if (syncIconAppearance) iconShape else (iconShapeDrawer ?: iconShape)

    fun effectiveWallpaperMode(isLandscape: Boolean): WallpaperMode =
        if (isLandscape && separateLandscapeWallpaper) landscapeWallpaperMode else wallpaperMode

    fun effectiveWallpaperTone(isLandscape: Boolean): WallpaperTone =
        if (isLandscape && separateLandscapeWallpaper) landscapeWallpaperTone else wallpaperTone

    fun effectiveSystemWallpaperDim(isLandscape: Boolean): Float =
        if (isLandscape && separateLandscapeWallpaper) landscapeSystemWallpaperDim else systemWallpaperDim

    fun effectiveCustomWallpaperPath(isLandscape: Boolean): String? =
        if (isLandscape && separateLandscapeWallpaper) landscapeCustomWallpaperPath else customWallpaperPath

    fun effectiveCustomWallpaperVersion(isLandscape: Boolean): Long =
        if (isLandscape && separateLandscapeWallpaper) landscapeCustomWallpaperVersion else customWallpaperVersion

    fun effectiveDefaultHomePageId(isLandscape: Boolean): Long =
        if (isLandscape && independentHomeLayouts) defaultHomePageLandscapeId else defaultHomePagePortraitId

    fun usesLandscapeClock(isLandscape: Boolean): Boolean =
        isLandscape && independentHomeLayouts

    fun effectiveClockConfig(isLandscape: Boolean): ClockWidgetConfig =
        if (usesLandscapeClock(isLandscape)) {
            ClockWidgetConfig(
                depthEnabled = landscapeClockDepthEnabled,
                showDate = landscapeClockShowDate,
                use24Hour = landscapeClockUse24Hour,
                showColon = landscapeClockShowColon,
                opacity = landscapeClockOpacity,
                colorPreset = landscapeClockColorPreset,
                fontStyle = landscapeClockFontStyle,
                cutoutPhotoPath = landscapeClockCutoutPhotoPath,
                cutoutPhotoVersion = landscapeClockCutoutPhotoVersion,
                depthMaskPath = landscapeClockDepthMaskPath,
                depthMaskVersion = landscapeClockDepthMaskVersion,
                tapAppPackage = landscapeClockTapAppPackage,
                dateTapAppPackage = landscapeClockDateTapAppPackage
            )
        } else {
            ClockWidgetConfig(
                depthEnabled = clockDepthEnabled,
                showDate = clockShowDate,
                use24Hour = clockUse24Hour,
                showColon = clockShowColon,
                opacity = clockOpacity,
                colorPreset = clockColorPreset,
                fontStyle = clockFontStyle,
                cutoutPhotoPath = clockCutoutPhotoPath,
                cutoutPhotoVersion = clockCutoutPhotoVersion,
                depthMaskPath = clockDepthMaskPath,
                depthMaskVersion = clockDepthMaskVersion,
                tapAppPackage = clockTapAppPackage,
                dateTapAppPackage = clockDateTapAppPackage
            )
        }

    fun withClockConfig(
        isLandscape: Boolean,
        transform: (ClockWidgetConfig) -> ClockWidgetConfig
    ): SeedbedSettings {
        val next = transform(effectiveClockConfig(isLandscape))
        return if (usesLandscapeClock(isLandscape)) {
            copy(
                landscapeClockDepthEnabled = next.depthEnabled,
                landscapeClockShowDate = next.showDate,
                landscapeClockUse24Hour = next.use24Hour,
                landscapeClockShowColon = next.showColon,
                landscapeClockOpacity = next.opacity,
                landscapeClockColorPreset = next.colorPreset,
                landscapeClockFontStyle = next.fontStyle,
                landscapeClockCutoutPhotoPath = next.cutoutPhotoPath,
                landscapeClockCutoutPhotoVersion = next.cutoutPhotoVersion,
                landscapeClockDepthMaskPath = next.depthMaskPath,
                landscapeClockDepthMaskVersion = next.depthMaskVersion,
                landscapeClockTapAppPackage = next.tapAppPackage,
                landscapeClockDateTapAppPackage = next.dateTapAppPackage
            )
        } else {
            copy(
                clockDepthEnabled = next.depthEnabled,
                clockShowDate = next.showDate,
                clockUse24Hour = next.use24Hour,
                clockShowColon = next.showColon,
                clockOpacity = next.opacity,
                clockColorPreset = next.colorPreset,
                clockFontStyle = next.fontStyle,
                clockCutoutPhotoPath = next.cutoutPhotoPath,
                clockCutoutPhotoVersion = next.cutoutPhotoVersion,
                clockDepthMaskPath = next.depthMaskPath,
                clockDepthMaskVersion = next.depthMaskVersion,
                clockTapAppPackage = next.tapAppPackage,
                clockDateTapAppPackage = next.dateTapAppPackage
            )
        }
    }

    fun transparentMusicConfigFor(itemId: Long?): TransparentMusicConfig {
        if (itemId != null) {
            transparentMusicConfigs[itemId]?.let { return it }
        }
        return TransparentMusicConfig(
            align = transparentMusicAlign,
            showNowPlaying = transparentMusicShowNowPlaying
        )
    }

    fun withTransparentMusicConfig(
        itemId: Long,
        transform: (TransparentMusicConfig) -> TransparentMusicConfig
    ): SeedbedSettings {
        val next = transform(transparentMusicConfigFor(itemId))
        return copy(transparentMusicConfigs = transparentMusicConfigs + (itemId to next))
    }

    fun withoutTransparentMusicConfig(itemId: Long): SeedbedSettings {
        if (itemId !in transparentMusicConfigs) return this
        return copy(transparentMusicConfigs = transparentMusicConfigs - itemId)
    }
}

class SeedbedPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DYNAMIC_WALLPAPER_ACCENT = booleanPreferencesKey("dynamic_wallpaper_accent")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val WALLPAPER_TONE = stringPreferencesKey("wallpaper_tone")
        val SYSTEM_WALLPAPER_DIM = floatPreferencesKey("system_wallpaper_dim")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_WALLPAPER_VERSION = androidx.datastore.preferences.core.longPreferencesKey("custom_wallpaper_version")
        val SEPARATE_LANDSCAPE_WALLPAPER = booleanPreferencesKey("separate_landscape_wallpaper")
        val LANDSCAPE_WALLPAPER_MODE = stringPreferencesKey("landscape_wallpaper_mode")
        val LANDSCAPE_WALLPAPER_TONE = stringPreferencesKey("landscape_wallpaper_tone")
        val LANDSCAPE_SYSTEM_WALLPAPER_DIM = floatPreferencesKey("landscape_system_wallpaper_dim")
        val LANDSCAPE_CUSTOM_WALLPAPER_PATH = stringPreferencesKey("landscape_custom_wallpaper_path")
        val LANDSCAPE_CUSTOM_WALLPAPER_VERSION = androidx.datastore.preferences.core.longPreferencesKey("landscape_custom_wallpaper_version")
        val WALLPAPER_BLUR_TRANSITION = booleanPreferencesKey("wallpaper_blur_transition")
        val RESUME_BLUR_ENABLED = booleanPreferencesKey("resume_blur_enabled")
        val RESUME_BLUR_MODE = stringPreferencesKey("resume_blur_mode")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_PACK = stringPreferencesKey("icon_pack")
        val SHOW_LABELS_HOME = booleanPreferencesKey("show_labels_home")
        val SHOW_LABELS_DOCK = booleanPreferencesKey("show_labels_dock")
        val DOUBLE_LINE_LABELS = booleanPreferencesKey("double_line_labels")
        val SHOW_NOTIFICATION_BADGES = booleanPreferencesKey("show_notification_badges")
        val NOTIFICATION_BADGE_BG_COLOR = androidx.datastore.preferences.core.longPreferencesKey("notification_badge_bg_color")
        val NOTIFICATION_BADGE_TEXT_COLOR = androidx.datastore.preferences.core.longPreferencesKey("notification_badge_text_color")
        val NOTIFICATION_BADGE_POSITION = stringPreferencesKey("notification_badge_position")
        val ICON_SIZE_DP = floatPreferencesKey("icon_size_dp")
        val SYNC_ICON_APPEARANCE = booleanPreferencesKey("sync_icon_appearance")
        val ICON_SIZE_HOME_DP = floatPreferencesKey("icon_size_home_dp")
        val ICON_SIZE_DOCK_DP = floatPreferencesKey("icon_size_dock_dp")
        val ICON_SIZE_DRAWER_DP = floatPreferencesKey("icon_size_drawer_dp")
        val ICON_SHAPE_HOME = stringPreferencesKey("icon_shape_home")
        val ICON_SHAPE_DOCK = stringPreferencesKey("icon_shape_dock")
        val ICON_SHAPE_DRAWER = stringPreferencesKey("icon_shape_drawer")
        val HOME_COLS_P = intPreferencesKey("home_cols_p")
        val HOME_ROWS_P = intPreferencesKey("home_rows_p")
        val HOME_COLS_L = intPreferencesKey("home_cols_l")
        val HOME_ROWS_L = intPreferencesKey("home_rows_l")
        val INDEPENDENT_HOME_LAYOUTS = booleanPreferencesKey("independent_home_layouts")
        val DEFAULT_HOME_PAGE_PORTRAIT = androidx.datastore.preferences.core.longPreferencesKey("default_home_page_portrait")
        val DEFAULT_HOME_PAGE_LANDSCAPE = androidx.datastore.preferences.core.longPreferencesKey("default_home_page_landscape")
        val DRAWER_COLS = intPreferencesKey("drawer_cols")
        val DRAWER_SORT_AZ = booleanPreferencesKey("drawer_sort_az")
        val DRAWER_CUSTOM_ORDER = stringPreferencesKey("drawer_custom_order")
        val HIDE_PAGE_INDICATOR = booleanPreferencesKey("hide_page_indicator")
        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val SHOW_ACTION_TOASTS = booleanPreferencesKey("show_action_toasts")
        val ACTION_TOAST_POSITION = stringPreferencesKey("action_toast_position")
        val TRANSPARENT_MUSIC_ALIGN = stringPreferencesKey("transparent_music_align")
        val TRANSPARENT_MUSIC_SHOW_NOW_PLAYING = booleanPreferencesKey("transparent_music_show_now_playing")
        val TRANSPARENT_MUSIC_CONFIGS = stringPreferencesKey("transparent_music_configs")
        val DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")
        val DOCK_DOUBLE_TAP_HIDE_DESKTOP = booleanPreferencesKey("dock_double_tap_hide_desktop")
        val DOCK_DOUBLE_TAP_HIDE_DESKTOP_LANDSCAPE = booleanPreferencesKey("dock_double_tap_hide_desktop_landscape")
        val SWIPE_DOWN_NOTIF = booleanPreferencesKey("swipe_down_notif")
        val SWIPE_UP_DRAWER = booleanPreferencesKey("swipe_up_drawer")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val DOCK_OPACITY = floatPreferencesKey("dock_opacity")
        val DOCK_BORDER = floatPreferencesKey("dock_border")
        val DOCK_RADIUS = floatPreferencesKey("dock_radius")
        val DOCK_FROST = booleanPreferencesKey("dock_frost")
        val DOCK_ELEVATION = floatPreferencesKey("dock_elevation")
        val APPLY_DOCK_TO_WIDGETS = booleanPreferencesKey("apply_dock_to_widgets")
        val DOCK_EXPAND_LANDSCAPE = booleanPreferencesKey("dock_expand_landscape")
        val DOCK_SEPARATOR_ENABLED = booleanPreferencesKey("dock_separator_enabled")
        val DOCK_SHOW_DRAWER_BUTTON = booleanPreferencesKey("dock_show_drawer_button")
        val DOCK_SEPARATOR_FOLDER_IDS = stringPreferencesKey("dock_separator_folder_ids")
        val DOCK_H_P = floatPreferencesKey("dock_h_p")
        val DOCK_W_P = floatPreferencesKey("dock_w_p")
        val DOCK_BOTTOM_P = floatPreferencesKey("dock_bottom_p")
        val DOCK_BIAS_P = floatPreferencesKey("dock_bias_p")
        val DOCK_H_L = floatPreferencesKey("dock_h_l")
        val DOCK_W_L = floatPreferencesKey("dock_w_l")
        val DOCK_BOTTOM_L = floatPreferencesKey("dock_bottom_l")
        val DOCK_BIAS_L = floatPreferencesKey("dock_bias_l")
        val CLOCK_DEPTH_ENABLED = booleanPreferencesKey("clock_depth_enabled")
        val CLOCK_SHOW_DATE = booleanPreferencesKey("clock_show_date")
        val CLOCK_USE_24H = booleanPreferencesKey("clock_use_24h")
        val CLOCK_SHOW_COLON = booleanPreferencesKey("clock_show_colon")
        val CLOCK_OPACITY = floatPreferencesKey("clock_opacity")
        val CLOCK_COLOR_PRESET = stringPreferencesKey("clock_color_preset")
        val CLOCK_FONT_STYLE = stringPreferencesKey("clock_font_style")
        val CLOCK_CUTOUT_PATH = stringPreferencesKey("clock_cutout_path")
        val CLOCK_CUTOUT_VERSION = androidx.datastore.preferences.core.longPreferencesKey("clock_cutout_version")
        val CLOCK_DEPTH_MASK_PATH = stringPreferencesKey("clock_depth_mask_path")
        val CLOCK_DEPTH_MASK_VERSION = androidx.datastore.preferences.core.longPreferencesKey("clock_depth_mask_version")
        val CLOCK_TAP_APP = stringPreferencesKey("clock_tap_app")
        val CLOCK_DATE_TAP_APP = stringPreferencesKey("clock_date_tap_app")
        val LANDSCAPE_CLOCK_DEPTH_ENABLED = booleanPreferencesKey("landscape_clock_depth_enabled")
        val LANDSCAPE_CLOCK_SHOW_DATE = booleanPreferencesKey("landscape_clock_show_date")
        val LANDSCAPE_CLOCK_USE_24H = booleanPreferencesKey("landscape_clock_use_24h")
        val LANDSCAPE_CLOCK_SHOW_COLON = booleanPreferencesKey("landscape_clock_show_colon")
        val LANDSCAPE_CLOCK_OPACITY = floatPreferencesKey("landscape_clock_opacity")
        val LANDSCAPE_CLOCK_COLOR_PRESET = stringPreferencesKey("landscape_clock_color_preset")
        val LANDSCAPE_CLOCK_FONT_STYLE = stringPreferencesKey("landscape_clock_font_style")
        val LANDSCAPE_CLOCK_CUTOUT_PATH = stringPreferencesKey("landscape_clock_cutout_path")
        val LANDSCAPE_CLOCK_CUTOUT_VERSION = androidx.datastore.preferences.core.longPreferencesKey("landscape_clock_cutout_version")
        val LANDSCAPE_CLOCK_DEPTH_MASK_PATH = stringPreferencesKey("landscape_clock_depth_mask_path")
        val LANDSCAPE_CLOCK_DEPTH_MASK_VERSION = androidx.datastore.preferences.core.longPreferencesKey("landscape_clock_depth_mask_version")
        val LANDSCAPE_CLOCK_TAP_APP = stringPreferencesKey("landscape_clock_tap_app")
        val LANDSCAPE_CLOCK_DATE_TAP_APP = stringPreferencesKey("landscape_clock_date_tap_app")
        val CLOCK_BRUSH_OFFSET_DP = floatPreferencesKey("clock_brush_offset_dp")
        val CLOCK_BRUSH_STABILIZER = booleanPreferencesKey("clock_brush_stabilizer")
        val PINNED_BT_ADDRESS = stringPreferencesKey("pinned_bt_address")
        val BLUETOOTH_WIDGET_BACKGROUND = booleanPreferencesKey("bluetooth_widget_background")
        val IS_SEEDED = booleanPreferencesKey("is_seeded")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val HAS_SHOWN_LAUNCH_OVERLAY = booleanPreferencesKey("has_shown_launch_overlay")
        val HIDE_CLOCK_MASK_INTRO = booleanPreferencesKey("hide_clock_mask_intro")
        val HERBARIUM_ICON_SET_ID = stringPreferencesKey("herbarium_icon_set_id")
    }

    private fun decodePrefs(p: androidx.datastore.preferences.core.Preferences): SeedbedSettings {
        val globalSize = p[Keys.ICON_SIZE_DP] ?: 54f
        return SeedbedSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == p[Keys.THEME_MODE] } ?: ThemeMode.LIGHT,
            appLanguage = AppLanguage.fromName(p[Keys.APP_LANGUAGE]),
            dynamicWallpaperAccent = p[Keys.DYNAMIC_WALLPAPER_ACCENT] ?: true,
            orientationMode = ScreenOrientationMode.entries.firstOrNull { it.name == p[Keys.ORIENTATION_MODE] } ?: ScreenOrientationMode.AUTO,
            wallpaperMode = WallpaperMode.CUSTOM_PHOTO,
            wallpaperTone = WallpaperTone.entries.firstOrNull { it.name == p[Keys.WALLPAPER_TONE] } ?: WallpaperTone.NONE,
            systemWallpaperDim = p[Keys.SYSTEM_WALLPAPER_DIM] ?: 0f,
            customWallpaperPath = p[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            customWallpaperVersion = p[Keys.CUSTOM_WALLPAPER_VERSION] ?: 0L,
            separateLandscapeWallpaper = p[Keys.SEPARATE_LANDSCAPE_WALLPAPER] ?: false,
            landscapeWallpaperMode = WallpaperMode.CUSTOM_PHOTO,
            landscapeWallpaperTone = WallpaperTone.entries.firstOrNull { it.name == p[Keys.LANDSCAPE_WALLPAPER_TONE] }
                ?: WallpaperTone.NONE,
            landscapeSystemWallpaperDim = p[Keys.LANDSCAPE_SYSTEM_WALLPAPER_DIM] ?: 0f,
            landscapeCustomWallpaperPath = p[Keys.LANDSCAPE_CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            landscapeCustomWallpaperVersion = p[Keys.LANDSCAPE_CUSTOM_WALLPAPER_VERSION] ?: 0L,
            wallpaperBlurTransition = p[Keys.WALLPAPER_BLUR_TRANSITION] ?: true,
            resumeBlurEnabled = (ResumeBlurMode.entries.firstOrNull { it.name == p[Keys.RESUME_BLUR_MODE] }
                ?: if (p[Keys.RESUME_BLUR_ENABLED] == false) ResumeBlurMode.OFF else ResumeBlurMode.FULL) != ResumeBlurMode.OFF,
            resumeBlurMode = ResumeBlurMode.entries.firstOrNull { it.name == p[Keys.RESUME_BLUR_MODE] }
                ?: if (p[Keys.RESUME_BLUR_ENABLED] == false) ResumeBlurMode.OFF else ResumeBlurMode.FULL,
            iconShape = IconShapeType.fromName(p[Keys.ICON_SHAPE]),
            iconPackPackage = p[Keys.ICON_PACK]?.takeIf { it.isNotBlank() },
            showLabelsHome = p[Keys.SHOW_LABELS_HOME] ?: true,
            showLabelsDock = p[Keys.SHOW_LABELS_DOCK] ?: false,
            hideStatusBar = p[Keys.HIDE_STATUS_BAR] ?: false,
            showActionToasts = p[Keys.SHOW_ACTION_TOASTS] ?: true,
            actionToastPosition = ActionToastPosition.entries.firstOrNull {
                it.name == p[Keys.ACTION_TOAST_POSITION]
            } ?: ActionToastPosition.TOP,
            transparentMusicAlign = p[Keys.TRANSPARENT_MUSIC_ALIGN] ?: "LEFT",
            transparentMusicShowNowPlaying = p[Keys.TRANSPARENT_MUSIC_SHOW_NOW_PLAYING] ?: true,
            transparentMusicConfigs = decodeTransparentMusicConfigs(p[Keys.TRANSPARENT_MUSIC_CONFIGS] ?: ""),
            doubleLineLabels = p[Keys.DOUBLE_LINE_LABELS] ?: false,
            showNotificationBadges = p[Keys.SHOW_NOTIFICATION_BADGES] ?: false,
            notificationBadgeBgColor = p[Keys.NOTIFICATION_BADGE_BG_COLOR]?.takeIf { it >= 0L },
            notificationBadgeTextColor = p[Keys.NOTIFICATION_BADGE_TEXT_COLOR]?.takeIf { it >= 0L },
            notificationBadgePosition = BadgePosition.entries.firstOrNull {
                it.name == p[Keys.NOTIFICATION_BADGE_POSITION]
            } ?: BadgePosition.BOTTOM_END,
            iconSizeDp = globalSize,
            syncIconAppearance = p[Keys.SYNC_ICON_APPEARANCE] ?: true,
            iconSizeHomeDp = p[Keys.ICON_SIZE_HOME_DP] ?: globalSize,
            iconSizeDockDp = p[Keys.ICON_SIZE_DOCK_DP] ?: globalSize.coerceAtMost(52f),
            iconSizeDrawerDp = p[Keys.ICON_SIZE_DRAWER_DP] ?: globalSize,
            iconShapeHome = p[Keys.ICON_SHAPE_HOME]?.takeIf { it.isNotBlank() }?.let { IconShapeType.fromName(it) },
            iconShapeDock = p[Keys.ICON_SHAPE_DOCK]?.takeIf { it.isNotBlank() }?.let { IconShapeType.fromName(it) },
            iconShapeDrawer = p[Keys.ICON_SHAPE_DRAWER]?.takeIf { it.isNotBlank() }?.let { IconShapeType.fromName(it) },
            homeColsPortrait = p[Keys.HOME_COLS_P] ?: 4,
            homeRowsPortrait = p[Keys.HOME_ROWS_P] ?: 6,
            homeColsLandscape = p[Keys.HOME_COLS_L] ?: 7,
            homeRowsLandscape = p[Keys.HOME_ROWS_L] ?: 4,
            independentHomeLayouts = p[Keys.INDEPENDENT_HOME_LAYOUTS] ?: false,
            defaultHomePagePortraitId = p[Keys.DEFAULT_HOME_PAGE_PORTRAIT] ?: 0L,
            defaultHomePageLandscapeId = p[Keys.DEFAULT_HOME_PAGE_LANDSCAPE] ?: 0L,
            drawerColumns = p[Keys.DRAWER_COLS] ?: 4,
            drawerSortAZ = p[Keys.DRAWER_SORT_AZ] ?: true,
            drawerCustomOrder = (p[Keys.DRAWER_CUSTOM_ORDER] ?: "")
                .split('\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct(),
            hidePageIndicator = p[Keys.HIDE_PAGE_INDICATOR] ?: false,
            doubleTapToLock = p[Keys.DOUBLE_TAP_LOCK] ?: false,
            dockDoubleTapHideDesktop = p[Keys.DOCK_DOUBLE_TAP_HIDE_DESKTOP] ?: true,
            dockDoubleTapHideDesktopLandscape = p[Keys.DOCK_DOUBLE_TAP_HIDE_DESKTOP_LANDSCAPE] ?: true,
            swipeDownNotifications = p[Keys.SWIPE_DOWN_NOTIF] ?: true,
            swipeUpDrawer = p[Keys.SWIPE_UP_DRAWER] ?: true,
            dockStyle = DockStylePreset.entries.firstOrNull { it.name == p[Keys.DOCK_STYLE] } ?: DockStylePreset.NOTION_CARD,
            dockOpacity = p[Keys.DOCK_OPACITY] ?: 0.88f,
            dockBorderWidth = p[Keys.DOCK_BORDER] ?: 1f,
            dockCornerRadius = p[Keys.DOCK_RADIUS] ?: 24f,
            dockFrostEffect = p[Keys.DOCK_FROST] ?: true,
            dockElevation = p[Keys.DOCK_ELEVATION] ?: 6f,
            applyDockStyleToWidgets = p[Keys.APPLY_DOCK_TO_WIDGETS] ?: true,
            dockExpandInLandscape = p[Keys.DOCK_EXPAND_LANDSCAPE] ?: false,
            dockSeparatorEnabled = p[Keys.DOCK_SEPARATOR_ENABLED] ?: false,
            dockShowDrawerButton = p[Keys.DOCK_SHOW_DRAWER_BUTTON] ?: false,
            dockSeparatorFolderIds = (p[Keys.DOCK_SEPARATOR_FOLDER_IDS] ?: "")
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
                .distinct(),
            dockHeightPortrait = p[Keys.DOCK_H_P] ?: 76f,
            dockWidthFractionPortrait = p[Keys.DOCK_W_P] ?: 0.92f,
            dockBottomOffsetPortrait = p[Keys.DOCK_BOTTOM_P] ?: 14f,
            dockHorizontalBiasPortrait = p[Keys.DOCK_BIAS_P] ?: 0f,
            dockHeightLandscape = p[Keys.DOCK_H_L] ?: 64f,
            dockWidthFractionLandscape = p[Keys.DOCK_W_L] ?: 0.62f,
            dockBottomOffsetLandscape = p[Keys.DOCK_BOTTOM_L] ?: 10f,
            dockHorizontalBiasLandscape = p[Keys.DOCK_BIAS_L] ?: 0f,
            clockDepthEnabled = p[Keys.CLOCK_DEPTH_ENABLED] ?: true,
            clockShowDate = p[Keys.CLOCK_SHOW_DATE] ?: true,
            clockUse24Hour = p[Keys.CLOCK_USE_24H] ?: true,
            clockShowColon = p[Keys.CLOCK_SHOW_COLON] ?: true,
            clockOpacity = (p[Keys.CLOCK_OPACITY] ?: 1f).coerceIn(0.15f, 1f),
            clockColorPreset = p[Keys.CLOCK_COLOR_PRESET]?.takeIf { it.isNotBlank() } ?: "WHITE",
            clockFontStyle = p[Keys.CLOCK_FONT_STYLE]?.takeIf { it.isNotBlank() } ?: "OSWALD",
            clockCutoutPhotoPath = p[Keys.CLOCK_CUTOUT_PATH]?.takeIf { it.isNotBlank() },
            clockCutoutPhotoVersion = p[Keys.CLOCK_CUTOUT_VERSION] ?: 0L,
            clockDepthMaskPath = p[Keys.CLOCK_DEPTH_MASK_PATH]?.takeIf { it.isNotBlank() },
            clockDepthMaskVersion = p[Keys.CLOCK_DEPTH_MASK_VERSION] ?: 0L,
            clockTapAppPackage = p[Keys.CLOCK_TAP_APP]?.takeIf { it.isNotBlank() },
            clockDateTapAppPackage = p[Keys.CLOCK_DATE_TAP_APP]?.takeIf { it.isNotBlank() },
            landscapeClockDepthEnabled = p[Keys.LANDSCAPE_CLOCK_DEPTH_ENABLED] ?: true,
            landscapeClockShowDate = p[Keys.LANDSCAPE_CLOCK_SHOW_DATE] ?: true,
            landscapeClockUse24Hour = p[Keys.LANDSCAPE_CLOCK_USE_24H] ?: true,
            landscapeClockShowColon = p[Keys.LANDSCAPE_CLOCK_SHOW_COLON] ?: true,
            landscapeClockOpacity = (p[Keys.LANDSCAPE_CLOCK_OPACITY] ?: 1f).coerceIn(0.15f, 1f),
            landscapeClockColorPreset = p[Keys.LANDSCAPE_CLOCK_COLOR_PRESET]?.takeIf { it.isNotBlank() } ?: "WHITE",
            landscapeClockFontStyle = p[Keys.LANDSCAPE_CLOCK_FONT_STYLE]?.takeIf { it.isNotBlank() } ?: "OSWALD",
            landscapeClockCutoutPhotoPath = p[Keys.LANDSCAPE_CLOCK_CUTOUT_PATH]?.takeIf { it.isNotBlank() },
            landscapeClockCutoutPhotoVersion = p[Keys.LANDSCAPE_CLOCK_CUTOUT_VERSION] ?: 0L,
            landscapeClockDepthMaskPath = p[Keys.LANDSCAPE_CLOCK_DEPTH_MASK_PATH]?.takeIf { it.isNotBlank() },
            landscapeClockDepthMaskVersion = p[Keys.LANDSCAPE_CLOCK_DEPTH_MASK_VERSION] ?: 0L,
            landscapeClockTapAppPackage = p[Keys.LANDSCAPE_CLOCK_TAP_APP]?.takeIf { it.isNotBlank() },
            landscapeClockDateTapAppPackage = p[Keys.LANDSCAPE_CLOCK_DATE_TAP_APP]?.takeIf { it.isNotBlank() },
            clockBrushOffsetDp = (p[Keys.CLOCK_BRUSH_OFFSET_DP] ?: 40f).coerceIn(0f, 72f),
            clockBrushStabilizer = p[Keys.CLOCK_BRUSH_STABILIZER] ?: true,
            pinnedBluetoothAddress = p[Keys.PINNED_BT_ADDRESS]?.takeIf { it.isNotBlank() },
            bluetoothWidgetBackground = p[Keys.BLUETOOTH_WIDGET_BACKGROUND] ?: true,
            isSeeded = p[Keys.IS_SEEDED] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            hasShownLaunchOverlay = p[Keys.HAS_SHOWN_LAUNCH_OVERLAY] ?: false,
            hideClockMaskIntro = p[Keys.HIDE_CLOCK_MASK_INTRO] ?: false,
            herbariumIconSetId = p[Keys.HERBARIUM_ICON_SET_ID]?.takeIf { it.isNotBlank() } ?: "SET_01"
        )
    }

    val settingsFlow: Flow<SeedbedSettings> = context.seedbedDataStore.data.map(::decodePrefs)

    suspend fun update(transform: (SeedbedSettings) -> SeedbedSettings) {
        context.seedbedDataStore.edit { p ->
            val current = decodePrefs(p)
            val next = transform(current)
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.APP_LANGUAGE] = next.appLanguage.name
            p[Keys.DYNAMIC_WALLPAPER_ACCENT] = next.dynamicWallpaperAccent
            p[Keys.ORIENTATION_MODE] = next.orientationMode.name
            p[Keys.WALLPAPER_MODE] = next.wallpaperMode.name
            p[Keys.WALLPAPER_TONE] = next.wallpaperTone.name
            p[Keys.SYSTEM_WALLPAPER_DIM] = next.systemWallpaperDim.coerceIn(0f, 0.85f)
            p[Keys.CUSTOM_WALLPAPER_PATH] = next.customWallpaperPath ?: ""
            p[Keys.CUSTOM_WALLPAPER_VERSION] = next.customWallpaperVersion
            p[Keys.SEPARATE_LANDSCAPE_WALLPAPER] = next.separateLandscapeWallpaper
            p[Keys.LANDSCAPE_WALLPAPER_MODE] = next.landscapeWallpaperMode.name
            p[Keys.LANDSCAPE_WALLPAPER_TONE] = next.landscapeWallpaperTone.name
            p[Keys.LANDSCAPE_SYSTEM_WALLPAPER_DIM] = next.landscapeSystemWallpaperDim.coerceIn(0f, 0.85f)
            p[Keys.LANDSCAPE_CUSTOM_WALLPAPER_PATH] = next.landscapeCustomWallpaperPath ?: ""
            p[Keys.LANDSCAPE_CUSTOM_WALLPAPER_VERSION] = next.landscapeCustomWallpaperVersion
            p[Keys.WALLPAPER_BLUR_TRANSITION] = next.wallpaperBlurTransition
            p[Keys.RESUME_BLUR_ENABLED] = next.resumeBlurMode != ResumeBlurMode.OFF
            p[Keys.RESUME_BLUR_MODE] = next.resumeBlurMode.name
            p[Keys.ICON_SHAPE] = next.iconShape.name
            p[Keys.ICON_PACK] = next.iconPackPackage ?: ""
            p[Keys.SHOW_LABELS_HOME] = next.showLabelsHome
            p[Keys.SHOW_LABELS_DOCK] = next.showLabelsDock
            p[Keys.HIDE_STATUS_BAR] = next.hideStatusBar
            p[Keys.SHOW_ACTION_TOASTS] = next.showActionToasts
            p[Keys.ACTION_TOAST_POSITION] = next.actionToastPosition.name
            p[Keys.TRANSPARENT_MUSIC_ALIGN] = next.transparentMusicAlign
            p[Keys.TRANSPARENT_MUSIC_SHOW_NOW_PLAYING] = next.transparentMusicShowNowPlaying
            p[Keys.TRANSPARENT_MUSIC_CONFIGS] = encodeTransparentMusicConfigs(next.transparentMusicConfigs)
            p[Keys.DOUBLE_LINE_LABELS] = next.doubleLineLabels
            p[Keys.SHOW_NOTIFICATION_BADGES] = next.showNotificationBadges
            p[Keys.NOTIFICATION_BADGE_BG_COLOR] = next.notificationBadgeBgColor ?: -1L
            p[Keys.NOTIFICATION_BADGE_TEXT_COLOR] = next.notificationBadgeTextColor ?: -1L
            p[Keys.NOTIFICATION_BADGE_POSITION] = next.notificationBadgePosition.name
            p[Keys.ICON_SIZE_DP] = next.iconSizeDp.coerceIn(36f, 72f)
            p[Keys.SYNC_ICON_APPEARANCE] = next.syncIconAppearance
            p[Keys.ICON_SIZE_HOME_DP] = next.iconSizeHomeDp.coerceIn(36f, 72f)
            p[Keys.ICON_SIZE_DOCK_DP] = next.iconSizeDockDp.coerceIn(30f, 68f)
            p[Keys.ICON_SIZE_DRAWER_DP] = next.iconSizeDrawerDp.coerceIn(36f, 72f)
            p[Keys.ICON_SHAPE_HOME] = next.iconShapeHome?.name ?: ""
            p[Keys.ICON_SHAPE_DOCK] = next.iconShapeDock?.name ?: ""
            p[Keys.ICON_SHAPE_DRAWER] = next.iconShapeDrawer?.name ?: ""
            p[Keys.HOME_COLS_P] = next.homeColsPortrait.coerceIn(3, 6)
            p[Keys.HOME_ROWS_P] = next.homeRowsPortrait.coerceIn(4, 8)
            p[Keys.HOME_COLS_L] = next.homeColsLandscape.coerceIn(5, 9)
            p[Keys.HOME_ROWS_L] = next.homeRowsLandscape.coerceIn(3, 6)
            p[Keys.INDEPENDENT_HOME_LAYOUTS] = next.independentHomeLayouts
            p[Keys.DEFAULT_HOME_PAGE_PORTRAIT] = next.defaultHomePagePortraitId
            p[Keys.DEFAULT_HOME_PAGE_LANDSCAPE] = next.defaultHomePageLandscapeId
            p[Keys.DRAWER_COLS] = next.drawerColumns.coerceIn(3, 6)
            p[Keys.DRAWER_SORT_AZ] = next.drawerSortAZ
            p[Keys.DRAWER_CUSTOM_ORDER] = next.drawerCustomOrder.distinct().joinToString("\n")
            p[Keys.HIDE_PAGE_INDICATOR] = next.hidePageIndicator
            p[Keys.DOUBLE_TAP_LOCK] = next.doubleTapToLock
            p[Keys.DOCK_DOUBLE_TAP_HIDE_DESKTOP] = next.dockDoubleTapHideDesktop
            p[Keys.DOCK_DOUBLE_TAP_HIDE_DESKTOP_LANDSCAPE] = next.dockDoubleTapHideDesktopLandscape
            p[Keys.SWIPE_DOWN_NOTIF] = next.swipeDownNotifications
            p[Keys.SWIPE_UP_DRAWER] = next.swipeUpDrawer
            p[Keys.DOCK_STYLE] = next.dockStyle.name
            p[Keys.DOCK_OPACITY] = next.dockOpacity.coerceIn(0f, 1f)
            p[Keys.DOCK_BORDER] = next.dockBorderWidth.coerceIn(0f, 3f)
            p[Keys.DOCK_RADIUS] = next.dockCornerRadius.coerceIn(0f, 36f)
            p[Keys.DOCK_FROST] = next.dockFrostEffect
            p[Keys.DOCK_ELEVATION] = next.dockElevation.coerceIn(0f, 16f)
            p[Keys.APPLY_DOCK_TO_WIDGETS] = next.applyDockStyleToWidgets
            p[Keys.DOCK_EXPAND_LANDSCAPE] = next.dockExpandInLandscape
            p[Keys.DOCK_SEPARATOR_ENABLED] = next.dockSeparatorEnabled
            p[Keys.DOCK_SHOW_DRAWER_BUTTON] = next.dockShowDrawerButton
            p[Keys.DOCK_SEPARATOR_FOLDER_IDS] = next.dockSeparatorFolderIds.distinct().joinToString(",")
            p[Keys.DOCK_H_P] = next.dockHeightPortrait.coerceIn(56f, 110f)
            p[Keys.DOCK_W_P] = next.dockWidthFractionPortrait.coerceIn(0.45f, 0.98f)
            p[Keys.DOCK_BOTTOM_P] = next.dockBottomOffsetPortrait.coerceIn(0f, 48f)
            p[Keys.DOCK_BIAS_P] = next.dockHorizontalBiasPortrait.coerceIn(-1f, 1f)
            p[Keys.DOCK_H_L] = next.dockHeightLandscape.coerceIn(50f, 96f)
            p[Keys.DOCK_W_L] = next.dockWidthFractionLandscape.coerceIn(0.35f, 1f)
            p[Keys.DOCK_BOTTOM_L] = next.dockBottomOffsetLandscape.coerceIn(0f, 40f)
            p[Keys.DOCK_BIAS_L] = next.dockHorizontalBiasLandscape.coerceIn(-1f, 1f)
            p[Keys.CLOCK_DEPTH_ENABLED] = next.clockDepthEnabled
            p[Keys.CLOCK_SHOW_DATE] = next.clockShowDate
            p[Keys.CLOCK_USE_24H] = next.clockUse24Hour
            p[Keys.CLOCK_SHOW_COLON] = next.clockShowColon
            p[Keys.CLOCK_OPACITY] = next.clockOpacity.coerceIn(0.15f, 1f)
            p[Keys.CLOCK_COLOR_PRESET] = next.clockColorPreset
            p[Keys.CLOCK_FONT_STYLE] = next.clockFontStyle
            p[Keys.CLOCK_CUTOUT_PATH] = next.clockCutoutPhotoPath ?: ""
            p[Keys.CLOCK_CUTOUT_VERSION] = next.clockCutoutPhotoVersion
            p[Keys.CLOCK_DEPTH_MASK_PATH] = next.clockDepthMaskPath ?: ""
            p[Keys.CLOCK_DEPTH_MASK_VERSION] = next.clockDepthMaskVersion
            p[Keys.CLOCK_TAP_APP] = next.clockTapAppPackage ?: ""
            p[Keys.CLOCK_DATE_TAP_APP] = next.clockDateTapAppPackage ?: ""
            p[Keys.LANDSCAPE_CLOCK_DEPTH_ENABLED] = next.landscapeClockDepthEnabled
            p[Keys.LANDSCAPE_CLOCK_SHOW_DATE] = next.landscapeClockShowDate
            p[Keys.LANDSCAPE_CLOCK_USE_24H] = next.landscapeClockUse24Hour
            p[Keys.LANDSCAPE_CLOCK_SHOW_COLON] = next.landscapeClockShowColon
            p[Keys.LANDSCAPE_CLOCK_OPACITY] = next.landscapeClockOpacity.coerceIn(0.15f, 1f)
            p[Keys.LANDSCAPE_CLOCK_COLOR_PRESET] = next.landscapeClockColorPreset
            p[Keys.LANDSCAPE_CLOCK_FONT_STYLE] = next.landscapeClockFontStyle
            p[Keys.LANDSCAPE_CLOCK_CUTOUT_PATH] = next.landscapeClockCutoutPhotoPath ?: ""
            p[Keys.LANDSCAPE_CLOCK_CUTOUT_VERSION] = next.landscapeClockCutoutPhotoVersion
            p[Keys.LANDSCAPE_CLOCK_DEPTH_MASK_PATH] = next.landscapeClockDepthMaskPath ?: ""
            p[Keys.LANDSCAPE_CLOCK_DEPTH_MASK_VERSION] = next.landscapeClockDepthMaskVersion
            p[Keys.LANDSCAPE_CLOCK_TAP_APP] = next.landscapeClockTapAppPackage ?: ""
            p[Keys.LANDSCAPE_CLOCK_DATE_TAP_APP] = next.landscapeClockDateTapAppPackage ?: ""
            p[Keys.CLOCK_BRUSH_OFFSET_DP] = next.clockBrushOffsetDp.coerceIn(0f, 72f)
            p[Keys.CLOCK_BRUSH_STABILIZER] = next.clockBrushStabilizer
            p[Keys.PINNED_BT_ADDRESS] = next.pinnedBluetoothAddress ?: ""
            p[Keys.BLUETOOTH_WIDGET_BACKGROUND] = next.bluetoothWidgetBackground
            p[Keys.IS_SEEDED] = next.isSeeded
            p[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            p[Keys.HAS_SHOWN_LAUNCH_OVERLAY] = next.hasShownLaunchOverlay
            p[Keys.HIDE_CLOCK_MASK_INTRO] = next.hideClockMaskIntro
            p[Keys.HERBARIUM_ICON_SET_ID] = next.herbariumIconSetId
        }
    }
}
