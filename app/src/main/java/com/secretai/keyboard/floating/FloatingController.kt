package com.secretai.keyboard.floating

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Helpers to start/stop the floating assistant. */
object FloatingController {

    const val ACTION_START = "com.secretai.keyboard.action.START_FLOATING"
    const val ACTION_STOP = "com.secretai.keyboard.action.STOP_FLOATING"
    /** Dismisses the bubble and disables the feature (used by notification swipe). */
    const val ACTION_REMOVE_BUBBLE = "com.secretai.keyboard.action.REMOVE_BUBBLE"

    fun start(context: Context) {
        val intent = Intent(context, SecretFloatingService::class.java).setAction(ACTION_START)
        ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
        val intent = Intent(context, SecretFloatingService::class.java).setAction(ACTION_STOP)
        context.startService(intent)
    }
}
