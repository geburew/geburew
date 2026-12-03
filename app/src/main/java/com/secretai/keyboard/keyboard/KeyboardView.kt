package com.secretai.keyboard.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat

/**
 * Renders the key rows and handles raw multi-touch input.
 *
 * Touch policy:
 * - A letter/symbol is committed on ACTION_UP only when the finger releases
 *   over the key (slide-off cancels the press, like a normal keyboard).
 * - A quick double-tap of SPACE toggles the AI panel. The first space commits
 *   normally; the completing second space is not committed and the first is
 *   undone, so no stray space reaches the target app.
 * - Backspace repeats while held after a short delay.
 */
class KeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var prefs: KeyboardPrefs = KeyboardPrefs()
    var onKey: ((Key) -> Unit)? = null
    var onGestureTriggered: (() -> Unit)? = null

    private var rows: List<List<Key>> = emptyList()
    private var shiftState: ShiftState = ShiftState.OFF

    private val keyRects = mutableMapOf<Key, RectF>()
    private val pressedPointers = mutableMapOf<Int, Key>()
    private val pressedKeys = mutableSetOf<Key>()

    // The AI panel opens on a quick double-tap of SPACE. A single space commits
    // normally, so normal typing is unaffected. The detector is kept pure: it
    // reports completion via its return value, and the trigger is fired exactly
    // once from handleUp (never via the callback, or it would toggle twice).
    private val doubleSpaceDetector = DoubleSpaceDetector(
        windowMs = { prefs.gestureTimeoutMs.toLong() },
        onTriggered = { /* handled by the return value in handleUp */ }
    )

    private val gapPx = dp(6f)
    private val hPadPx = dp(6f)
    private val vPadPx = dp(6f)
    private val radiusPx = dp(10f)

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = 0xFFFFFFFF.toInt()
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var iconDrawable: Drawable? = null

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var repeatKey: Key? = null
    private var repeatRunnable: Runnable? = null

    // ---- Public API -------------------------------------------------------

    fun setContent(newRows: List<List<Key>>, shift: ShiftState) {
        rows = newRows
        shiftState = shift
        if (width > 0 && height > 0) {
            layoutKeys(width)
        }
        requestLayout()
        invalidate()
    }

    fun setGestureEnabled(enabled: Boolean) {
        prefs = prefs.copy(gestureEnabled = enabled)
        if (!enabled) doubleSpaceDetector.reset()
    }

    // ---- Measurement ------------------------------------------------------

    private fun keyHeightPx(): Float = when (prefs.height) {
        SettingsHeight.COMPACT -> dp(44f)
        SettingsHeight.TALL -> dp(60f)
        else -> dp(52f)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = if (rows.isEmpty()) 0 else computeHeight()
        setMeasuredDimension(
            resolveSize(w, widthMeasureSpec),
            resolveSize(h, heightMeasureSpec)
        )
    }

    private fun computeHeight(): Int {
        if (rows.isEmpty()) return 0
        val rh = keyHeightPx()
        return (vPadPx * 2 + rows.size * rh + (rows.size - 1) * gapPx).toInt()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        layoutKeys(w)
    }

    private fun layoutKeys(width: Int) {
        keyRects.clear()
        val rh = keyHeightPx()
        rows.forEachIndexed { r, row ->
            val totalWeight = row.sumOf { it.widthWeight.toDouble() }.toFloat()
            val available = width - 2 * hPadPx - gapPx * (row.size - 1)
            val unit = if (totalWeight > 0) available / totalWeight else 0f
            var x = hPadPx
            row.forEach { key ->
                val kw = unit * key.widthWeight
                keyRects[key] = RectF(
                    x,
                    vPadPx + r * (rh + gapPx),
                    x + kw,
                    vPadPx + r * (rh + gapPx) + rh
                )
                x += kw + gapPx
            }
        }
    }

    // ---- Touch ------------------------------------------------------------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        lastEventTime = event.eventTime
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> handleDown(
                event.getPointerId(0), event.getX(0), event.getY(0), event.eventTime
            )
            MotionEvent.ACTION_POINTER_DOWN -> {
                val i = event.actionIndex
                handleDown(event.getPointerId(i), event.getX(i), event.getY(i), event.eventTime)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val i = event.actionIndex
                handleUp(event.getPointerId(i), event.getX(i), event.getY(i), false)
            }
            MotionEvent.ACTION_UP -> handleUp(event.getPointerId(0), event.getX(0), event.getY(0), false)
            MotionEvent.ACTION_CANCEL -> handleCancel()
        }
        return true
    }

    private fun handleDown(pointerId: Int, x: Float, y: Float, eventTime: Long) {
        val key = findKey(x, y) ?: return
        pressedPointers[pointerId] = key
        pressedKeys.add(key)
        lastEventTime = eventTime

        if (key.type == KeyType.BACKSPACE) {
            scheduleRepeat(key)
        }
        invalidate()
    }

    private fun handleUp(pointerId: Int, x: Float, y: Float, cancelled: Boolean) {
        val key = pressedPointers.remove(pointerId) ?: return
        pressedKeys.remove(key)
        stopRepeat()

        if (!cancelled && keyRects[key]?.let { containsLoose(it, x, y) } == true) {
            if (key.type == KeyType.SPACE && prefs.gestureEnabled) {
                val completed = doubleSpaceDetector.onSpacePress(lastEventTime)
                if (completed) {
                    // Undo the FIRST space (it already committed) so the double-tap
                    // leaves no stray space, THEN fire the AI toggle. Undo must run
                    // first: onGestureTriggered hides this view, and the controller
                    // (not the view) performs the backspace via InputConnection.
                    onKey?.invoke(Key("back", type = KeyType.BACKSPACE))
                    onGestureTriggered?.invoke()
                } else {
                    onKey?.invoke(key)
                }
            } else {
                onKey?.invoke(key)
                doubleSpaceDetector.onOtherKey() // non-space cancels any primed space
            }
        }
        invalidate()
    }

    private var lastEventTime: Long = 0L

    private fun handleCancel() {
        pressedPointers.clear()
        pressedKeys.clear()
        stopRepeat()
        doubleSpaceDetector.reset()
        invalidate()
    }

    private fun findKey(x: Float, y: Float): Key? =
        keyRects.entries.firstOrNull { it.value.contains(x, y) }?.key

    private fun containsLoose(rect: RectF, x: Float, y: Float): Boolean {
        val expand = gapPx / 2f
        return rect.left - expand <= x && x <= rect.right + expand &&
            rect.top - expand <= y && y <= rect.bottom + expand
    }

    // ---- Repeat -----------------------------------------------------------

    private fun scheduleRepeat(key: Key) {
        stopRepeat()
        val runnable = object : Runnable {
            override fun run() {
                onKey?.invoke(Key("back", type = KeyType.BACKSPACE))
                repeatHandler.postDelayed(this, REPEAT_INTERVAL_MS)
            }
        }
        repeatRunnable = runnable
        repeatKey = key
        repeatHandler.postDelayed(runnable, REPEAT_DELAY_MS)
    }

    private fun stopRepeat() {
        repeatRunnable?.let { repeatHandler.removeCallbacks(it) }
        repeatRunnable = null
        repeatKey = null
    }

    // ---- Drawing ----------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        textPaint.textSize = dp(18f)
        rows.forEach { row ->
            row.forEach { key ->
                val rect = keyRects[key] ?: return@forEach
                drawKey(canvas, key, rect)
            }
        }
    }

    private fun drawKey(canvas: Canvas, key: Key, rect: RectF) {
        val pressed = pressedKeys.contains(key)
        val shiftActive = key.type == KeyType.SHIFT && shiftState != ShiftState.OFF
        val special = key.type == KeyType.BACKSPACE || key.type == KeyType.ENTER ||
            key.type == KeyType.MODE_SYMBOLS || key.type == KeyType.MODE_ABC ||
            key.type == KeyType.MODE_EMOJI

        val bgColor = when {
            shiftActive -> COLOR_ACCENT
            pressed -> COLOR_PRESSED
            special -> COLOR_KEY_SPECIAL
            else -> COLOR_KEY
        }
        bgPaint.color = bgColor
        canvas.drawRoundRect(rect, radiusPx, radiusPx, bgPaint)

        val darkText = shiftActive
        textPaint.color = if (darkText) COLOR_BG else COLOR_TEXT

        if (key.iconRes != 0) {
            drawIcon(canvas, key, rect, darkText)
        } else {
            val cx = rect.centerX()
            val baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(key.label, cx, baseline, textPaint)
        }
    }

    private fun drawIcon(canvas: Canvas, key: Key, rect: RectF, dark: Boolean) {
        val d = ContextCompat.getDrawable(context, key.iconRes) ?: return
        val size = dp(22f).toInt()
        val left = (rect.centerX() - size / 2f).toInt()
        val top = (rect.centerY() - size / 2f).toInt()
        iconDrawable = d.mutate()
        iconDrawable?.setBounds(left, top, left + size, top + size)
        iconDrawable?.setTint(if (dark) COLOR_BG else COLOR_TEXT)
        iconDrawable?.draw(canvas)
    }

    private fun dp(value: Float): Float =
        value * resources.displayMetrics.density

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private object SettingsHeight {
        const val COMPACT = 0
        const val TALL = 2
    }

    companion object {
        private const val REPEAT_DELAY_MS = 400L
        private const val REPEAT_INTERVAL_MS = 50L

        private const val COLOR_BG = 0xFF101114.toInt()
        private const val COLOR_TEXT = 0xFFFFFFFF.toInt()
        private const val COLOR_KEY = 0xFF292C33.toInt()
        private const val COLOR_KEY_SPECIAL = 0xFF383C45.toInt()
        private const val COLOR_PRESSED = 0xFF3A3E48.toInt()
        private const val COLOR_ACCENT = 0xFFA6FF4D.toInt()
    }
}
