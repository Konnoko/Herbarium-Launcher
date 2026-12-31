package com.example.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Minimal AccessibilityService used strictly when the user explicitly activates
 * "Doble tap para bloquear" (GLOBAL_ACTION_LOCK_SCREEN, API 28+).
 * Does not monitor events, gestures, or read screen content.
 */
class SeedbedAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused
    }

    override fun onInterrupt() {
        // Intentionally unused
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: SeedbedAccessibilityService? = null

        fun isEnabled(context: Context): Boolean {
            if (instance != null) return true
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val expected = ComponentName(context, SeedbedAccessibilityService::class.java)
            return enabled.split(':').any { raw ->
                val cn = ComponentName.unflattenFromString(raw)
                cn != null && cn == expected
            }
        }

        fun isConnected(): Boolean = instance != null

        fun lockScreen(): Boolean {
            val service = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        /**
         * Captures a one-shot software ARGB_8888 bitmap of the default display on Android 11+ (API 30+)
         * when the user has enabled Seedbed's Accessibility Service. Returns null safely on older OS
         * versions, rate-limit errors, or when the service isn't connected.
         */
        suspend fun captureCleanScreenBitmap(context: Context): Bitmap? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
            val service = instance ?: return null
            return withTimeoutOrNull(2_000L) {
                suspendCancellableCoroutine { cont ->
                    val result = runCatching {
                        service.takeScreenshot(
                            Display.DEFAULT_DISPLAY,
                            context.mainExecutor,
                            object : TakeScreenshotCallback {
                                override fun onSuccess(screenshotResult: ScreenshotResult) {
                                    val softwareCopy = runCatching {
                                        screenshotResult.hardwareBuffer.use { hb ->
                                            val hw = Bitmap.wrapHardwareBuffer(
                                                hb,
                                                screenshotResult.colorSpace
                                            ) ?: return@use null
                                            try {
                                                hw.copy(Bitmap.Config.ARGB_8888, false)
                                            } finally {
                                                hw.recycle()
                                            }
                                        }
                                    }.getOrNull()
                                    if (cont.isActive) cont.resume(softwareCopy)
                                }

                                override fun onFailure(errorCode: Int) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    }
                    if (result.isFailure && cont.isActive) {
                        cont.resume(null)
                    }
                }
            }
        }

        @SuppressLint("WrongConstant")
        fun expandNotifications(context: Context): Boolean {
            val service = instance
            if (service != null) {
                if (service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)) return true
            }
            return runCatching {
                val sbService = context.getSystemService("statusbar") ?: return false
                val statusBarManager = Class.forName("android.app.StatusBarManager")
                val method = statusBarManager.getMethod("expandNotificationsPanel")
                method.invoke(sbService)
                true
            }.getOrDefault(false)
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
