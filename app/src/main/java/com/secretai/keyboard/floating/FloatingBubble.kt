package com.secretai.keyboard.floating

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.secretai.keyboard.R

/** Visual state of the floating bubble. */
enum class BubbleStatus { IDLE, THINKING, ERROR }

/**
 * The draggable floating bubble.
 *
 * It is a small, non-focusable overlay view so it never steals input focus from
 * the app underneath. The bubble itself is a gradient circle with an accent ring
 * plus a tiny status badge that shows whether the assistant is idle, thinking,
 * or reporting an error.
 */
class FloatingBubble(private val context: Context) {

    private var sizeLevel = 1
    private var opacityPercent = 90

    val view: FrameLayout = FrameLayout(context).apply {
        background = ContextCompat.getDrawable(context, R.drawable.bg_bubble)?.mutate()
        contentDescription = context.getString(R.string.bubble_desc)
    }

    private val icon: ImageView = ImageView(context).apply {
        setImageResource(R.drawable.ic_ai)
        imageTintList = ContextCompat.getColorStateList(context, R.color.accent)
        val pad = context.dp(15)
        setPadding(pad, pad, pad, pad)
    }

    private val ring: View = View(context).apply {
        background = ContextCompat.getDrawable(context, R.drawable.bg_bubble_ring)
        visibility = View.INVISIBLE
    }

    private val badge: ImageView = ImageView(context).apply {
        background = ContextCompat.getDrawable(context, R.drawable.bg_badge)
        setImageResource(R.drawable.ic_sparkle)
        imageTintList = ContextCompat.getColorStateList(context, R.color.bg_primary)
        visibility = View.GONE
        val pad = context.dp(3)
        setPadding(pad, pad, pad, pad)
    }

    init {
        view.addView(
            icon,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        view.addView(
            ring,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        view.addView(
            badge,
            FrameLayout.LayoutParams(context.dp(16), context.dp(16)).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = -context.dp(1)
                marginEnd = -context.dp(1)
            }
        )
    }

    fun setStatus(status: BubbleStatus) {
        when (status) {
            BubbleStatus.IDLE -> {
                ring.visibility = View.INVISIBLE
                badge.visibility = View.GONE
                icon.imageTintList = ContextCompat.getColorStateList(context, R.color.accent)
            }
            BubbleStatus.THINKING -> {
                ring.visibility = View.VISIBLE
                badge.visibility = View.VISIBLE
                badge.setImageResource(R.drawable.ic_sparkle)
                badge.imageTintList = ContextCompat.getColorStateList(context, R.color.bg_primary)
                icon.imageTintList = ContextCompat.getColorStateList(context, R.color.accent)
            }
            BubbleStatus.ERROR -> {
                ring.visibility = View.VISIBLE
                badge.visibility = View.VISIBLE
                badge.setImageResource(R.drawable.ic_close)
                badge.imageTintList = ContextCompat.getColorStateList(context, R.color.bg_primary)
                icon.imageTintList = ContextCompat.getColorStateList(context, R.color.error)
            }
        }
    }

    fun setSize(level: Int) {
        sizeLevel = level.coerceIn(0, 2)
        val s = sizePx()
        view.layoutParams = view.layoutParams?.apply {
            width = s
            height = s
        }
        view.requestLayout()
    }

    fun setOpacity(percent: Int) {
        opacityPercent = percent.coerceIn(30, 100)
        view.alpha = opacityPercent / 100f
    }

    fun sizePx(): Int = when (sizeLevel) {
        0 -> context.dp(44)
        2 -> context.dp(68)
        else -> context.dp(56)
    }

    fun newLayoutParams(): WindowManager.LayoutParams = WindowManager.LayoutParams(
        sizePx(),
        sizePx(),
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
    }
}

internal fun Context.dp(value: Int): Int =
    (value * resources.displayMetrics.density).toInt()
