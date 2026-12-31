package com.example.service

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class AppEntry(
    val packageName: String,
    val className: String,
    val originalLabel: String,
    val lastSystemUsedAt: Long = 0L
) {
    val componentKey: String get() = "$packageName/$className"
}

class InstalledAppsRepository(
    private val context: Context,
    private val iconPackManager: IconPackManager
) {
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private var lastCachePackKey: String? = null

    fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                iconCache.clear()
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        awaitClose { runCatching { context.unregisterReceiver(receiver) } }
    }

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())

        val usageMap = queryRecentUsageTimestamps()

        resolved
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map { ri ->
                val pkg = ri.activityInfo.packageName
                val cls = ri.activityInfo.name
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                AppEntry(
                    packageName = pkg,
                    className = cls,
                    originalLabel = label,
                    lastSystemUsedAt = usageMap[pkg] ?: 0L
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.originalLabel.lowercase() }
            .toList()
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun queryRecentUsageTimestamps(): Map<String, Long> {
        if (!hasUsageStatsPermission()) return emptyMap()
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_WEEKLY,
                now - 1000L * 60 * 60 * 24 * 7,
                now
            )
            stats.associate { it.packageName to it.lastTimeUsed }
        }.getOrDefault(emptyMap())
    }

    fun clearIconCache(activePackKey: String?) {
        if (lastCachePackKey != activePackKey) {
            iconCache.clear()
            lastCachePackKey = activePackKey
        }
    }

    fun getCachedIcon(
        packageName: String,
        className: String?,
        activePackKey: String?
    ): ImageBitmap? {
        val cacheKey = "${activePackKey ?: "system"}|$packageName|${className.orEmpty()}"
        return iconCache[cacheKey]
    }

    suspend fun prewarmIcons(
        apps: List<AppEntry>,
        activePackKey: String?,
        sizePx: Int = 128,
        maxCount: Int = 36
    ) = withContext(Dispatchers.IO) {
        val subset = if (apps.size > maxCount) apps.take(maxCount) else apps
        for (app in subset) {
            getAppIcon(app.packageName, app.className, activePackKey, sizePx)
            kotlinx.coroutines.yield()
        }
    }

    suspend fun getAppIcon(
        packageName: String,
        className: String?,
        activePackKey: String?,
        sizePx: Int = 128
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${activePackKey ?: "system"}|$packageName|${className.orEmpty()}"
        iconCache[cacheKey]?.let { return@withContext it }

        val packed = if (!activePackKey.isNullOrBlank()) {
            iconPackManager.resolveIcon(packageName, className)
        } else null

        val drawable = packed ?: runCatching {
            if (!className.isNullOrBlank()) {
                context.packageManager.getActivityIcon(ComponentName(packageName, className))
            } else {
                context.packageManager.getApplicationIcon(packageName)
            }
        }.getOrElse {
            runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
        } ?: return@withContext null

        val bitmap = drawableToBitmap(drawable, sizePx).asImageBitmap()
        iconCache[cacheKey] = bitmap
        bitmap
    }

    private fun drawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
        val size = targetSize.coerceIn(72, 224)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val extra = (size * AdaptiveIconDrawable.getExtraInsetFraction()).toInt()
            val left = -extra
            val top = -extra
            val right = size + extra
            val bottom = size + extra
            drawable.background?.let { bg ->
                bg.setBounds(left, top, right, bottom)
                bg.draw(canvas)
            }
            drawable.foreground?.let { fg ->
                fg.setBounds(left, top, right, bottom)
                fg.draw(canvas)
            }
            return bitmap
        }
        if (drawable is BitmapDrawable && drawable.bitmap != null &&
            drawable.bitmap.width <= targetSize * 2 && drawable.bitmap.height <= targetSize * 2
        ) {
            return drawable.bitmap
        }
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    fun launchApp(packageName: String, className: String? = null): Boolean {
        return runCatching {
            val intent = if (!className.isNullOrBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(packageName, className)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            }
            if (intent != null) {
                context.startActivity(intent)
                true
            } else false
        }.getOrDefault(false)
    }

    fun restartApp(packageName: String, className: String? = null): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            runCatching { am?.killBackgroundProcesses(packageName) }
            val intent = if (!className.isNullOrBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(packageName, className)
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    )
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    )
                }
            }
            if (intent != null) {
                context.startActivity(intent)
                true
            } else false
        }.getOrDefault(false)
    }

    fun openClockApp(preferredPackage: String? = null): Boolean {
        if (!preferredPackage.isNullOrBlank() && launchApp(preferredPackage)) return true
        val byAction = listOf(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Intent(AlarmClock.ACTION_SHOW_TIMERS)
        ).any { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
        if (byAction) return true
        val fallbacks = listOf(
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.sec.android.app.clockpackage",
            "com.miui.clock",
            "com.oneplus.deskclock"
        )
        return fallbacks.any { launchApp(it) }
    }

    fun openCalendarApp(preferredPackage: String? = null): Boolean {
        if (!preferredPackage.isNullOrBlank() && launchApp(preferredPackage)) return true
        val calendarTimeUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(System.currentTimeMillis().toString())
            .build()
        val openedView = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, calendarTimeUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (openedView) return true
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestUninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
