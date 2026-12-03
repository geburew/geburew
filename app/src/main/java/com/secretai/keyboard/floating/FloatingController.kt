package com.secretai.keyboard.floating

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Helpers to start/stop the floating assistant. */
object FloatingController {

    const val ACTION_START = "com.secretai.keyboard.action.START_FLOATING"
    const val ACTION_STOP = "com.secretai.keyboard.action.STOP_FLOATING"
    /** Dismisses the bubble and disables the feature (used by notification swipe). */
    const val ACTION_REMOVE_BUBBLE = "com.secretai.keyboard.action.REMOVE_BUBBLE"

    /**
     * Starts the overlay service.
     *
     * Returns false when the system refuses to start it (overlay permission
     * revoked, or Android 12+ "foreground service start not allowed"). Callers
     * can then show an explanation instead of leaving a dead switch on screen.
     */
    fun start(context: Context): Boolean {
        if (!Settings.canDrawOverlays(context)) return false
        val intent = Intent(context, SecretFloatingService::class.java).setAction(ACTION_START)
        return runCatching { ContextCompat.startForegroundService(context, intent) }.isSuccess
    }

    fun stop(context: Context) {
        val intent = Intent(context, SecretFloatingService::class.java).setAction(ACTION_STOP)
        runCatching { context.startService(intent) }
    }
}
