package com.secretai.keyboard.floating

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.secretai.keyboard.MainActivity
import com.secretai.keyboard.R
import com.secretai.keyboard.ai.ChatEntry
import com.secretai.keyboard.ai.AIRepository
import com.secretai.keyboard.ai.QuickAction
import com.secretai.keyboard.network.NetworkErrors
import com.secretai.keyboard.network.NetworkResult
import com.secretai.keyboard.store.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Foreground service that hosts the floating AI bubble + panel.
 *
 * Requires SYSTEM_ALERT_WINDOW (granted by the user through the system
 * settings screen). It never hides itself from other apps' overlay detection
 * and follows standard background/foreground service rules.
 */
class SecretFloatingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val settings by lazy { SettingsRepository(this) }
    private val repository by lazy { AIRepository(this) }

    private lateinit var windowManager: WindowManager
    private var bubble: FloatingBubble? = null
    private var panel: FloatingPanel? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var history: List<ChatEntry> = emptyList()
    private var loading = false
    private var errorMessage: String? = null
    private var requestJob: Job? = null

    // Per-instance drag state (never static — a service may be restarted).
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var dragged = false
    private var velocityTracker: VelocityTracker? = null
    private var snapAnimator: ValueAnimator? = null
    private var hapticsEnabled = true
    private var snapToEdgeEnabled = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForegroundWithNotification()
        running = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            FloatingController.ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            FloatingController.ACTION_REMOVE_BUBBLE -> {
                scope.launch { settings.setFloatingEnabled(false) }
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                if (!canDrawOverlays()) {
                    Toast.makeText(
                        this,
                        getString(R.string.floating_service_required),
                        Toast.LENGTH_LONG
                    ).show()
                    stopSelf()
                    return START_NOT_STICKY
                }
                showBubble()
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Rotation / fold / multi-window: keep the bubble inside the visible screen.
        scope.launch {
            bubbleParams?.let { params ->
                clampToScreen(params)
                runCatching { windowManager.updateViewLayout(bubble?.view, params) }
            }
            if (panel != null) {
                hidePanel()
                showPanel()
            }
        }
    }

    override fun onDestroy() {
        requestJob?.cancel()
        snapAnimator?.cancel()
        velocityTracker?.recycle()
        velocityTracker = null
        hidePanel()
        bubble?.let { runCatching { windowManager.removeView(it.view) } }
        bubble = null
        bubbleParams = null
        running = false
        scope.cancel()
        super.onDestroy()
    }

    // ---- Bubble -----------------------------------------------------------

    private fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(this)

    private fun showBubble() {
        if (bubble != null) return // never create a duplicate bubble

        val b = FloatingBubble(this)
        val params = b.newLayoutParams()
        restorePosition(params)

        b.view.setOnTouchListener { v, event -> handleBubbleTouch(b, v, event) }

        // addView can throw even when canDrawOverlays() is true: some OEMs
        // (MIUI, One UI) block background overlay draws or revoke the token
        // while we are starting. Crashing the whole service here is what used
        // to make the bubble "never appear" + force close.
        val added = runCatching { windowManager.addView(b.view, params) }.isSuccess
        if (!added) {
            Toast.makeText(this, getString(R.string.floating_service_required), Toast.LENGTH_LONG)
                .show()
            stopSelf()
            return
        }
        bubble = b
        bubbleParams = params
        scope.launch {
            // Snapshot user prefs once per bubble lifetime; these are read on the
            // main thread during touches so they must be plain fields.
            hapticsEnabled = settings.bubbleHaptics()
            snapToEdgeEnabled = settings.bubbleSnapToEdge()
            b.setSize(settings.bubbleSize())
            b.setOpacity(settings.bubbleOpacity())
            b.setStatus(if (loading) BubbleStatus.THINKING else BubbleStatus.IDLE)
        }
    }

    private fun handleBubbleTouch(
        bubble: FloatingBubble,
        view: View,
        event: MotionEvent
    ): Boolean {
        val params = bubbleParams ?: return false
        val slop = ViewConfiguration.get(this).scaledTouchSlop

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snapAnimator?.cancel()
                downRawX = event.rawX
                downRawY = event.rawY
                startX = params.x
                startY = params.y
                dragged = false
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain()
                velocityTracker?.addMovement(event)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(event)
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragged && (abs(dx) > slop || abs(dy) > slop)) {
                    dragged = true
                    if (panel != null) hidePanel() // hide panel while dragging
                }
                if (dragged) {
                    params.x = (startX + dx).roundToInt()
                    params.y = (startY + dy).roundToInt()
                    clampToScreen(params)
                    runCatching { windowManager.updateViewLayout(view, params) }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                velocityTracker?.addMovement(event)
                if (!dragged) {
                    togglePanel()
                } else {
                    velocityTracker?.computeCurrentVelocity(1000)
                    if (snapToEdgeEnabled) {
                        snapToEdge(view, params)
                    } else {
                        clampToScreen(params)
                        runCatching { windowManager.updateViewLayout(view, params) }
                        persistPosition(params.x, params.y)
                    }
                }
                velocityTracker?.recycle()
                velocityTracker = null
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                dragged = false
                velocityTracker?.recycle()
                velocityTracker = null
                return true
            }
        }
        return false
    }

    /**
     * Magnetic snap: glide the bubble to the nearest vertical edge. A quick fling
     * overrides the proximity rule, so flinging left always lands on the left edge.
     */
    private fun snapToEdge(view: View, params: WindowManager.LayoutParams) {
        val size = bubble?.sizePx() ?: return
        val maxX = max(0, screenWidth() - size)
        val maxY = max(0, screenHeight() - size)

        val velocityX = velocityTracker?.xVelocity ?: 0f
        val targetX = when {
            velocityX < -SNAP_VELOCITY -> 0                       // flung left
            velocityX > SNAP_VELOCITY -> maxX                     // flung right
            params.x + size / 2 < screenWidth() / 2 -> 0          // nearer left
            else -> maxX                                          // nearer right
        }
        params.y = params.y.coerceIn(0, maxY)

        val startX = params.x
        val distance = abs(startX - targetX).coerceAtLeast(1)
        val durationMs = (140 + (distance.toFloat() / screenWidth().coerceAtLeast(1)) * 200)
            .toInt().coerceIn(140, 340)

        snapAnimator?.cancel()
        // Animate an Int property via ValueAnimator; LayoutParams.x has no setter
        // usable by ObjectAnimator's reflection-based property lookup.
        snapAnimator = ValueAnimator.ofInt(startX, targetX).apply {
            duration = durationMs.toLong()
            interpolator = android.view.animation.DecelerateInterpolator(1.4f)
            addUpdateListener { animator ->
                params.x = animator.animatedValue as Int
                clampToScreen(params)
                runCatching { windowManager.updateViewLayout(view, params) }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    clampToScreen(params)
                    runCatching { windowManager.updateViewLayout(view, params) }
                    persistPosition(params.x, params.y)
                }
            })
            start()
        }
        if (hapticsEnabled) {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    // ---- Panel ------------------------------------------------------------

    private fun togglePanel() {
        if (panel != null) hidePanel() else showPanel()
    }

    private fun showPanel() {
        if (!canDrawOverlays()) return
        if (panel != null) return

        // The panel layout uses ?attr/... theme attributes. A bare Service context
        // has no Material theme, so inflating with it throws InflateException.
        // Wrapping in the app theme fixes the crash when opening the panel.
        val themed = ContextThemeWrapper(this, R.style.Theme_SecretAIKeyboard)
        val p = runCatching { FloatingPanel(themed) }.getOrElse {
            // Never let a layout problem take the whole service (and the bubble)
            // down in flames.
            Toast.makeText(this, getString(R.string.ai_error_generic), Toast.LENGTH_SHORT).show()
            return
        }
        p.onSend = ::send
        p.onStop = ::cancelRequest
        p.onMinimize = { hidePanel() }
        p.onClose = { hidePanel() }
        p.onCopy = ::copyText
        p.onClear = {
            history = emptyList()
            errorMessage = null
            p.render(loading, errorMessage, history)
        }
        p.onExport = ::exportConversation
        p.onQuickAction = ::runQuickAction

        val bp = bubbleParams
        val panelW = (PANEL_WIDTH_DP * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(
            panelW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
            // Panel opens above the bubble, clamped to the screen.
            x = (bp?.x ?: 0).coerceIn(0, max(0, screenWidth() - panelW))
            y = max(0, ((bp?.y ?: 0) - panelHeightEstimate()).toInt())
        }
        runCatching { windowManager.addView(p, params) }
            .getOrElse { return } // overlay revoked while the panel was opening
        panel = p
        panelParams = params

        p.scrollView().setOnScrollChangeListener { _, _, _, _, _ ->
            p.updateScrollButton()
        }
        p.render(loading, errorMessage, history)
    }

    private fun hidePanel() {
        panel?.let { runCatching { windowManager.removeView(it) } }
        panel = null
        panelParams = null
    }

    private fun panelHeightEstimate(): Float =
        PANEL_HEIGHT_ESTIMATE_DP * resources.displayMetrics.density

    // ---- AI ---------------------------------------------------------------

    private fun send(question: String) {
        if (loading) return
        startRequest(question)
    }

    private fun runQuickAction(action: QuickAction, text: String) {
        if (loading) return
        startRequest(action.buildPrompt(text), typedQuestion = text, fromAction = action)
    }

    private fun startRequest(
        prompt: String,
        typedQuestion: String = prompt,
        fromAction: QuickAction? = null
    ) {
        loading = true
        errorMessage = null
        val priorTurns = history
        // Store the typed question so history stays readable; actions show their label.
        val display = if (fromAction != null) {
            "${getString(labelForAction(fromAction))}: $typedQuestion"
        } else {
            prompt
        }
        val entry = ChatEntry(question = display, answer = null)
        history = history + entry
        panel?.render(loading, errorMessage, history)
        bubble?.setStatus(BubbleStatus.THINKING)

        requestJob = scope.launch {
            val result = repository.ask(prompt, priorTurns)
            loading = false
            when (result) {
                is NetworkResult.Success -> {
                    errorMessage = null
                    history = history.map {
                        if (it.id == entry.id) it.copy(answer = result.data) else it
                    }
                }
                is NetworkResult.Error -> {
                    errorMessage = NetworkErrors.message(this@SecretFloatingService, result.kind)
                    history = history.map {
                        if (it.id == entry.id) {
                            it.copy(answer = errorMessage, isError = true)
                        } else it
                    }
                }
            }
            bubble?.setStatus(if (errorMessage != null) BubbleStatus.ERROR else BubbleStatus.IDLE)
            panel?.render(loading, errorMessage, history)
        }
    }

    private fun labelForAction(action: QuickAction): Int = when (action) {
        QuickAction.SUMMARIZE -> R.string.float_summarize
        QuickAction.TRANSLATE -> R.string.float_translate
        QuickAction.FIX_GRAMMAR -> R.string.float_fix_grammar
    }

    private fun cancelRequest() {
        requestJob?.cancel()
        requestJob = null
        if (loading) {
            loading = false
            errorMessage = null
            history = history.map {
                if (it.answer == null) {
                    it.copy(answer = getString(R.string.float_stopped), isError = false)
                } else it
            }
            bubble?.setStatus(BubbleStatus.IDLE)
            panel?.render(loading, errorMessage, history)
        }
    }

    private fun copyText(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Secret AI", text))
        panel?.showTransientStatus(getString(R.string.ai_copied), isError = false)
    }

    private fun exportConversation() {
        if (history.isEmpty()) {
            panel?.showTransientStatus(
                getString(R.string.float_export_empty), isError = true
            )
            return
        }
        val header = buildString {
            append("Secret AI — Percakapan\n")
            append("========================\n\n")
        }
        val body = history.joinToString("\n\n") { turn ->
            buildString {
                append("Anda: ${turn.question}\n")
                append("Secret AI: ${turn.answer ?: "(tanpa jawaban)"}")
            }
        }
        val text = header + body
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Secret AI — Percakapan", text))
        panel?.showTransientStatus(getString(R.string.float_exported), isError = false)
    }

    // ---- Window helpers ---------------------------------------------------

    private fun restorePosition(params: WindowManager.LayoutParams) {
        scope.launch {
            val x = settings.bubbleX()
            val y = settings.bubbleY()
            val size = bubble?.sizePx() ?: (56 * resources.displayMetrics.density).toInt()
            val maxX = max(0, screenWidth() - size)
            val maxY = max(0, screenHeight() - size)
            if (x != Int.MIN_VALUE && y != Int.MIN_VALUE) {
                params.x = x.coerceIn(0, maxX)
                params.y = y.coerceIn(0, maxY)
            } else {
                val isRight = settings.bubblePosition() == "right"
                params.x = if (isRight) maxX - marginPx() else marginPx()
                params.y = (screenHeight() / 2).coerceIn(0, maxY)
            }
            bubble?.let { runCatching { windowManager.updateViewLayout(it.view, params) } }
        }
    }

    private fun persistPosition(x: Int, y: Int) {
        scope.launch {
            settings.setBubblePosition(x, y)
        }
    }

    private fun clampToScreen(params: WindowManager.LayoutParams) {
        val size = bubble?.sizePx() ?: (56 * resources.displayMetrics.density).toInt()
        params.x = params.x.coerceIn(0, max(0, screenWidth() - size))
        params.y = params.y.coerceIn(0, max(0, screenHeight() - size))
    }

    private fun screenWidth(): Int = resources.displayMetrics.widthPixels
    private fun screenHeight(): Int = resources.displayMetrics.heightPixels
    private fun marginPx(): Int = (12 * resources.displayMetrics.density).toInt()

    // ---- Foreground notification -----------------------------------------

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun startForegroundWithNotification() {
        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val deleteIntent = PendingIntent.getService(
            this, 1,
            Intent(this, SecretFloatingService::class.java)
                .setAction(FloatingController.ACTION_REMOVE_BUBBLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_ai)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.float_running_notif))
            .setContentIntent(contentIntent)
            .setDeleteIntent(deleteIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "secret_ai_floating"
        const val NOTIFICATION_ID = 1001

        private const val SNAP_VELOCITY = 700f // px/s
        private const val PANEL_WIDTH_DP = 300
        private const val PANEL_HEIGHT_ESTIMATE_DP = 340f

        @Volatile
        var running: Boolean = false
    }
}
