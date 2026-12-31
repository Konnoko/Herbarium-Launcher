package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object ItemType {
    const val APP = "APP"
    const val FOLDER = "FOLDER"
    const val WIDGET_MUSIC_WIDE = "WIDGET_MUSIC_WIDE"
    const val WIDGET_MUSIC_SLIM = "WIDGET_MUSIC_SLIM"
    const val WIDGET_MUSIC_SQUARE = "WIDGET_MUSIC_SQUARE"
    const val WIDGET_MUSIC_COVER = "WIDGET_MUSIC_COVER"
    const val WIDGET_MUSIC_SHELF = "WIDGET_MUSIC_SHELF"
    const val WIDGET_MUSIC_CONTROLS = "WIDGET_MUSIC_CONTROLS"
    const val WIDGET_MUSIC_INFO = "WIDGET_MUSIC_INFO"
    const val WIDGET_MUSIC_TRANSPARENT = "WIDGET_MUSIC_TRANSPARENT"
    const val WIDGET_CLOCK_DEPTH = "WIDGET_CLOCK_DEPTH"
    const val WIDGET_BLUETOOTH = "WIDGET_BLUETOOTH"
    const val WIDGET_SYSTEM = "WIDGET_SYSTEM"

    fun isMusicWidget(type: String): Boolean =
        type == WIDGET_MUSIC_WIDE ||
            type == WIDGET_MUSIC_SLIM ||
            type == WIDGET_MUSIC_SQUARE ||
            type == WIDGET_MUSIC_COVER ||
            type == WIDGET_MUSIC_SHELF ||
            type == WIDGET_MUSIC_CONTROLS ||
            type == WIDGET_MUSIC_INFO ||
            type == WIDGET_MUSIC_TRANSPARENT

    fun isBuiltInWidget(type: String): Boolean =
        isMusicWidget(type) || type == WIDGET_CLOCK_DEPTH || type == WIDGET_BLUETOOTH

    fun isAnyWidget(type: String): Boolean =
        isBuiltInWidget(type) || type == WIDGET_SYSTEM
}

object FolderLocation {
    const val HOME = "HOME"
    const val DRAWER = "DRAWER"
    const val DOCK = "DOCK"
}

object PageOrientation {
    const val BOTH = "BOTH"
    const val PORTRAIT = "PORTRAIT"
    const val LANDSCAPE = "LANDSCAPE"
}

@Entity(tableName = "launcher_pages")
data class LauncherPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val orderIndex: Int,
    val orientationMode: String = PageOrientation.BOTH
)

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    // Independent Portrait placement
    val portraitPageId: Long? = null,
    val portraitCol: Int = 0,
    val portraitRow: Int = 0,
    val portraitSpanX: Int = 1,
    val portraitSpanY: Int = 1,
    // Independent Landscape placement
    val landscapePageId: Long? = null,
    val landscapeCol: Int = 0,
    val landscapeRow: Int = 0,
    val landscapeSpanX: Int = 1,
    val landscapeSpanY: Int = 1,
    // Independent Dock placement
    val inDockPortrait: Boolean = false,
    val dockOrderPortrait: Int = 0,
    val inDockLandscape: Boolean = false,
    val dockOrderLandscape: Int = 0,
    // Target payload
    val packageName: String? = null,
    val className: String? = null,
    val folderId: Long? = null,
    val appWidgetId: Int? = null,
    val sendToBack: Boolean = false
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String = FolderLocation.HOME,
    val backdropBrightness: Float = 0.25f, // 0f = dark dimmed, 1f = bright luminous veil
    val gridColumns: Int = 3,
    val gridRows: Int = 3,
    val colorTag: String = "sage",
    val fillBackground: Boolean = false, // false = transparent folder background, true = filled with colorTag
    val orderIndex: Int = 0
)

@Entity(
    tableName = "folder_items",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("folderId")]
)
data class FolderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long,
    val packageName: String,
    val className: String? = null,
    val orderIndex: Int = 0
)

@Entity(tableName = "app_overrides")
data class AppOverrideEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val customShape: String? = null,
    val isHidden: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)

@Entity(tableName = "bluetooth_device_overrides")
data class BluetoothDeviceOverrideEntity(
    @PrimaryKey val address: String,
    val customName: String? = null,
    val customType: String? = null
)
