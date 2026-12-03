package com.secretai.keyboard.compatibility

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.secretai.keyboard.BuildConfig
import com.secretai.keyboard.R

/**
 * Transparent compatibility checks against the CEB - CBT Exam Browser target.
 *
 * This module intentionally does NOT attempt to bypass exam protection. It
 * only reports what Android reports to us, and records manual observations the
 * user makes during an official session.
 */
class CompatibilityTester(private val context: Context) {

    companion object {
        const val TARGET_PACKAGE = "com.cbt.exam.browser"
        const val TYPE_KEYBOARD = "keyboard"
        const val TYPE_OVERLAY = "overlay"
        const val TYPE_CEB = "ceb"
    }

    suspend fun testKeyboard(): TestRecord {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == context.packageName }
        val status = if (enabled) TestStatus.ALLOWED else TestStatus.BLOCKED
        val message = if (enabled) {
            context.getString(R.string.compat_msg_keyboard_allowed)
        } else {
            context.getString(R.string.compat_msg_keyboard_blocked)
        }
        return record(TYPE_KEYBOARD, status, message)
    }

    fun testOverlay(): TestRecord {
        val granted = Settings.canDrawOverlays(context)
        val status = if (granted) TestStatus.ALLOWED else TestStatus.BLOCKED
        val message = if (granted) {
            context.getString(R.string.compat_msg_overlay_allowed)
        } else {
            context.getString(R.string.compat_msg_overlay_blocked)
        }
        // Note: permission granted does not prove the overlay is actually shown
        // inside CEB; a manual check is needed. We record ALLOWED only for the
        // permission itself and mark the result accordingly.
        return record(TYPE_OVERLAY, status, message)
    }

    /**
     * We cannot and must not probe the CEB process programmatically. The result
     * is INCONCLUSIVE until the user records a manual observation from an
     * official session.
     */
    fun testCEB(): TestRecord =
        record(TYPE_CEB, TestStatus.INCONCLUSIVE, context.getString(R.string.compat_msg_ceb_inconclusive))

    fun recordManual(type: String, status: TestStatus, message: String): TestRecord =
        record(type, status, message)

    private fun record(type: String, status: TestStatus, message: String): TestRecord =
        TestRecord(
            timestamp = System.currentTimeMillis(),
            androidVersion = Build.VERSION.RELEASE,
            appVersion = BuildConfig.VERSION_NAME,
            targetPackage = TARGET_PACKAGE,
            testType = type,
            status = status,
            message = message
        )

    fun reportText(records: List<TestRecord>): String = buildString {
        appendLine("SECRET AI KEYBOARD — COMPATIBILITY REPORT")
        appendLine("Target: $TARGET_PACKAGE")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("App version: ${BuildConfig.VERSION_NAME}")
        appendLine("Date: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
        appendLine("--------------------------------------------------")
        if (records.isEmpty()) {
            appendLine("No tests recorded.")
        } else {
            records.forEach { r ->
                appendLine("[${r.status}] ${r.testType} — ${r.message}")
                appendLine("   ${r.timestamp}")
            }
        }
        appendLine("--------------------------------------------------")
        appendLine("This report is for transparency only. No exam protection was bypassed.")
    }
}
