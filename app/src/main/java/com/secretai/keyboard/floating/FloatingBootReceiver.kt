package com.secretai.keyboard.floating

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.secretai.keyboard.store.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores the floating assistant after a reboot, but only when the user opted in
 * (Settings > Floating > auto start) and overlay permission is already granted.
 * It never starts on its own without those two explicit conditions.
 */
class FloatingBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val app = context.applicationContext
        val pending = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch {
            try {
                val repo = SettingsRepository(app)
                if (repo.floatingAutoStart() &&
                    repo.floatingEnabled() &&
                    Settings.canDrawOverlays(app)
                ) {
                    FloatingController.start(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
