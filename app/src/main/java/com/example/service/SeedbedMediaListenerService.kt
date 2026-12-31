package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RecentMediaTrack(
    val key: String,
    val title: String,
    val artist: String,
    val sourcePackage: String,
    val albumArt: Bitmap?
)

data class QueueTrackItem(
    val queueId: Long,
    val title: String,
    val artist: String,
    val albumArt: Bitmap?,
    val iconUri: String? = null
)

data class MediaPlaybackState(
    val hasPermission: Boolean = false,
    val hasActiveSession: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val sourceAppLabel: String = "",
    val sourcePackage: String? = null,
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val lastPositionUpdateElapsed: Long = 0L,
    val playbackSpeed: Float = 1f,
    val sessionCount: Int = 0,
    val upcomingQueue: List<QueueTrackItem> = emptyList(),
    val recentTracks: List<RecentMediaTrack> = emptyList()
) {
    fun currentProgressMs(): Long {
        if (durationMs <= 0L) return 0L
        if (!isPlaying) return positionMs.coerceIn(0L, durationMs)
        val delta = ((SystemClock.elapsedRealtime() - lastPositionUpdateElapsed) * playbackSpeed).toLong()
        return (positionMs + delta).coerceIn(0L, durationMs)
    }

    fun progressFraction(): Float {
        if (durationMs <= 0L) return 0f
        return (currentProgressMs().toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
}

class SeedbedMediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaSessionHub.attach(applicationContext)
        NotificationBadgeHub.updateFromService(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MediaSessionHub.refresh(applicationContext)
        NotificationBadgeHub.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn?.notification?.extras?.containsKey("android.mediaSession") == true) {
            MediaSessionHub.refresh(applicationContext)
        }
        NotificationBadgeHub.updateFromService(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.notification?.extras?.containsKey("android.mediaSession") == true) {
            MediaSessionHub.refresh(applicationContext)
        }
        NotificationBadgeHub.updateFromService(this)
    }
}

object NotificationBadgeHub {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    fun updateFromService(service: NotificationListenerService) {
        val active = runCatching { service.activeNotifications }.getOrNull() ?: run {
            _counts.value = emptyMap()
            return
        }
        val map = mutableMapOf<String, Int>()
        val ownPackage = service.applicationContext.packageName
        for (sbn in active) {
            val pkg = sbn.packageName ?: continue
            if (pkg == ownPackage) continue
            val notif = sbn.notification ?: continue
            val flags = notif.flags
            if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) continue
            if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) continue
            val n = notif.number.takeIf { it > 0 } ?: 1
            map[pkg] = (map[pkg] ?: 0) + n
        }
        _counts.value = map
    }

    fun clear() {
        _counts.value = emptyMap()
    }
}

object MediaSessionHub {
    private val _state = MutableStateFlow(MediaPlaybackState())
    val state: StateFlow<MediaPlaybackState> = _state.asStateFlow()

    private var activeController: MediaController? = null
    private var controllersList: List<MediaController> = emptyList()
    private var selectedControllerIndex: Int = 0
    private var sessionManager: MediaSessionManager? = null
    private var appContext: Context? = null
    private val recentHistory = ArrayDeque<RecentMediaTrack>()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishCurrentController()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishCurrentController()
        }

        override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) {
            publishCurrentController()
        }

        override fun onQueueTitleChanged(title: CharSequence?) {
            publishCurrentController()
        }

        override fun onSessionDestroyed() {
            appContext?.let { refresh(it) }
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateControllers(controllers ?: emptyList())
    }

    fun hasNotificationAccess(context: Context): Boolean {
        val component = ComponentName(context, SeedbedMediaListenerService::class.java)
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return flat.split(':').any { it.equals(component.flattenToString(), ignoreCase = true) }
    }

    fun attach(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val hasPerm = hasNotificationAccess(ctx)
        if (!hasPerm) {
            _state.value = MediaPlaybackState(hasPermission = false)
            return
        }
        try {
            val manager = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager = manager
            val component = ComponentName(ctx, SeedbedMediaListenerService::class.java)
            runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            val current = manager.getActiveSessions(component)
            updateControllers(current)
        } catch (_: SecurityException) {
            _state.value = MediaPlaybackState(hasPermission = false)
        }
    }

    fun refresh(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (!hasNotificationAccess(ctx)) {
            detachController()
            _state.value = MediaPlaybackState(hasPermission = false)
            return
        }
        try {
            val manager = sessionManager
                ?: (ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager).also {
                    sessionManager = it
                }
            val component = ComponentName(ctx, SeedbedMediaListenerService::class.java)
            val current = manager.getActiveSessions(component)
            updateControllers(current)
        } catch (_: SecurityException) {
            _state.value = MediaPlaybackState(hasPermission = false)
        }
    }

    private fun updateControllers(list: List<MediaController>) {
        controllersList = list
        if (list.isEmpty()) {
            detachController()
            _state.value = MediaPlaybackState(
                hasPermission = true,
                hasActiveSession = false,
                sessionCount = 0,
                recentTracks = recentHistory.toList()
            )
            return
        }
        // Prefer currently playing session if none manually picked
        val playingIdx = list.indexOfFirst { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        if (playingIdx >= 0 && activeController?.playbackState?.state != PlaybackState.STATE_PLAYING) {
            selectedControllerIndex = playingIdx
        } else if (selectedControllerIndex !in list.indices) {
            selectedControllerIndex = 0
        }
        bindController(list[selectedControllerIndex])
    }

    private fun bindController(controller: MediaController) {
        if (activeController?.sessionToken == controller.sessionToken) {
            publishCurrentController()
            return
        }
        detachController()
        activeController = controller
        runCatching { controller.registerCallback(controllerCallback) }
        publishCurrentController()
    }

    private fun detachController() {
        activeController?.let {
            runCatching { it.unregisterCallback(controllerCallback) }
        }
        activeController = null
    }

    private fun publishCurrentController() {
        val ctx = appContext ?: return
        val controller = activeController ?: run {
            _state.value = MediaPlaybackState(
                hasPermission = hasNotificationAccess(ctx),
                hasActiveSession = false,
                sessionCount = controllersList.size
            )
            return
        }
        val meta = controller.metadata
        val pb = controller.playbackState
        val pkg = controller.packageName
        val appLabel = runCatching {
            val ai = ctx.packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            ctx.packageManager.getApplicationLabel(ai).toString()
        }.getOrElse {
            runCatching {
                @Suppress("DEPRECATION")
                val ai = ctx.packageManager.getApplicationInfo(pkg, 0)
                ctx.packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)
        }

        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: appLabel
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val pos = pb?.position ?: 0L
        val speed = pb?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        val elapsed = pb?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING

        if (title.isNotBlank() && title != appLabel) {
            val trackKey = "$pkg|$title|$artist"
            val existingIdx = recentHistory.indexOfFirst { it.key == trackKey }
            val thumb = scaleThumbnail(art)
            if (existingIdx >= 0) {
                val prev = recentHistory.removeAt(existingIdx)
                recentHistory.addFirst(prev.copy(albumArt = thumb ?: prev.albumArt))
            } else {
                recentHistory.addFirst(
                    RecentMediaTrack(
                        key = trackKey,
                        title = title,
                        artist = artist,
                        sourcePackage = pkg,
                        albumArt = thumb
                    )
                )
                while (recentHistory.size > 4) {
                    recentHistory.removeLast()
                }
            }
        }

        val upcoming = extractUpcomingQueue(controller, pb, title)

        _state.value = MediaPlaybackState(
            hasPermission = true,
            hasActiveSession = true,
            title = title,
            artist = artist,
            album = album,
            sourceAppLabel = appLabel,
            sourcePackage = pkg,
            albumArt = art,
            isPlaying = isPlaying,
            durationMs = duration.coerceAtLeast(0L),
            positionMs = pos.coerceAtLeast(0L),
            lastPositionUpdateElapsed = elapsed,
            playbackSpeed = speed,
            sessionCount = controllersList.size,
            upcomingQueue = upcoming,
            recentTracks = recentHistory.toList()
        )
    }

    private fun scaleThumbnail(bitmap: Bitmap?, maxDim: Int = 384): Bitmap? {
        val bmp = bitmap ?: return null
        return runCatching {
            if (bmp.width > maxDim || bmp.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat()
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else bmp
        }.getOrDefault(bmp)
    }

    private fun extractUpcomingQueue(
        controller: MediaController,
        pb: PlaybackState?,
        currentTitle: String
    ): List<QueueTrackItem> {
        val rawQueue = runCatching { controller.queue }.getOrNull().orEmpty()
        if (rawQueue.isEmpty()) return emptyList()
        val unknownId = MediaSession.QueueItem.UNKNOWN_ID.toLong()
        val activeId = pb?.activeQueueItemId ?: unknownId
        val startIndex = if (activeId != unknownId) {
            val activeIdx = rawQueue.indexOfFirst { it.queueId == activeId }
            if (activeIdx >= 0) activeIdx + 1 else 0
        } else {
            val firstTitle = rawQueue.firstOrNull()?.description?.title?.toString()
            if (firstTitle != null && firstTitle == currentTitle && rawQueue.size > 1) 1 else 0
        }
        if (startIndex >= rawQueue.size) return emptyList()
        return rawQueue.subList(startIndex, rawQueue.size)
            .take(4)
            .map { qItem ->
                val desc = qItem.description
                QueueTrackItem(
                    queueId = qItem.queueId,
                    title = desc.title?.toString().orEmpty(),
                    artist = desc.subtitle?.toString().orEmpty(),
                    albumArt = scaleThumbnail(desc.iconBitmap),
                    iconUri = desc.iconUri?.toString()?.takeIf { it.isNotBlank() }
                )
            }
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs)
    }

    fun skipToQueueItem(queueId: Long) {
        if (queueId == MediaSession.QueueItem.UNKNOWN_ID.toLong()) return
        activeController?.transportControls?.skipToQueueItem(queueId)
    }

    fun cycleSession() {
        if (controllersList.size <= 1) return
        selectedControllerIndex = (selectedControllerIndex + 1) % controllersList.size
        bindController(controllersList[selectedControllerIndex])
    }

    fun openSourceApp(context: Context) {
        val controller = activeController
        val pkg = controller?.packageName
        runCatching {
            val pi = controller?.sessionActivity
            if (pi != null) {
                pi.send()
                return
            }
        }
        if (pkg != null) {
            openPackage(context, pkg)
        }
    }

    fun openPackage(context: Context, packageName: String) {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launch) }
        }
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
