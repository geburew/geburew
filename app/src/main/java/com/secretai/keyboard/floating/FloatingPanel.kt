package com.secretai.keyboard.floating

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.secretai.keyboard.R
import com.secretai.keyboard.ai.ChatEntry
import com.secretai.keyboard.ai.QuickAction
import com.secretai.keyboard.databinding.FloatingPanelBinding

/**
 * The floating AI window. Renders messages and exposes button callbacks.
 * Owned by [SecretFloatingService].
 */
class FloatingPanel(context: Context) : FrameLayout(context) {

    private val binding: FloatingPanelBinding = FloatingPanelBinding.inflate(
        LayoutInflater.from(context), this, true
    )

    var onSend: ((String) -> Unit)? = null
    var onStop: (() -> Unit)? = null
    var onMinimize: (() -> Unit)? = null
    var onClose: (() -> Unit)? = null
    var onCopy: ((String) -> Unit)? = null
    var onClear: (() -> Unit)? = null
    var onExport: (() -> Unit)? = null
    var onQuickAction: ((QuickAction, String) -> Unit)? = null

    private var loading = false
    private var lastAnswer: String? = null

    init {
        binding.btnFloatSend.setOnClickListener { sendTyped() }
        binding.btnFloatStop.setOnClickListener { onStop?.invoke() }
        binding.btnFloatMinimize.setOnClickListener { onMinimize?.invoke() }
        binding.btnFloatClose.setOnClickListener { onClose?.invoke() }
        binding.btnFloatCopy.setOnClickListener { copyLatestAnswer() }
        binding.btnFloatClear.setOnClickListener { onClear?.invoke() }
        binding.btnFloatExport.setOnClickListener { onExport?.invoke() }
        binding.btnFloatScrollBottom.setOnClickListener {
            binding.scrollFloatMessages.fullScroll(View.FOCUS_DOWN)
        }
        binding.etFloatInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                sendTyped()
                true
            } else {
                false
            }
        }
        binding.chipSummarize.setOnClickListener { triggerAction(QuickAction.SUMMARIZE) }
        binding.chipTranslate.setOnClickListener { triggerAction(QuickAction.TRANSLATE) }
        binding.chipFixGrammar.setOnClickListener { triggerAction(QuickAction.FIX_GRAMMAR) }
    }

    private fun sendTyped() {
        val text = binding.etFloatInput.text?.toString().orEmpty().trim()
        if (text.isEmpty() || loading) return
        binding.etFloatInput.setText("")
        onSend?.invoke(text)
    }

    /**
     * Quick actions operate on whatever the user has typed, or — when the input
     * is empty — on the clipboard. Clipboard access only happens on an explicit
     * tap, never in the background.
     */
    private fun triggerAction(action: QuickAction) {
        if (loading) return
        val typed = binding.etFloatInput.text?.toString().orEmpty().trim()
        val target = typed.ifEmpty { clipboardText() }
        if (target.isNullOrBlank()) {
            showTransientStatus(context.getString(R.string.float_empty_input), isError = true)
            return
        }
        if (typed.isEmpty()) binding.etFloatInput.setText("")
        onQuickAction?.invoke(action, target)
    }

    private fun clipboardText(): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }

    private fun copyLatestAnswer() {
        val text = lastAnswer ?: return
        onCopy?.invoke(text)
    }

    fun render(loading: Boolean, error: String?, history: List<ChatEntry>) {
        this.loading = loading

        // Status line under the title.
        when {
            loading -> {
                binding.tvFloatStatus.visibility = View.VISIBLE
                binding.tvFloatStatus.text = context.getString(R.string.ai_loading)
                binding.tvFloatStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary)
                )
            }
            error != null -> {
                binding.tvFloatStatus.visibility = View.VISIBLE
                binding.tvFloatStatus.text = error
                binding.tvFloatStatus.setTextColor(ContextCompat.getColor(context, R.color.error))
            }
            else -> binding.tvFloatStatus.visibility = View.GONE
        }

        // Live/delayed badge.
        val badgeText = when {
            error != null -> R.string.float_status_error
            loading -> R.string.float_status_delayed
            else -> R.string.float_status_live
        }
        val badgeColor = when {
            error != null -> R.color.error
            loading -> R.color.text_secondary
            else -> R.color.accent
        }
        binding.tvFloatBadge.setText(badgeText)
        binding.tvFloatBadge.setTextColor(ContextCompat.getColor(context, badgeColor))

        // Send/stop swap.
        binding.btnFloatSend.visibility = if (loading) View.GONE else View.VISIBLE
        binding.btnFloatStop.visibility = if (loading) View.VISIBLE else View.GONE

        // Messages.
        binding.llFloatMessages.removeAllViews()
        lastAnswer = history.lastOrNull { it.answer != null }?.answer
        if (history.isEmpty()) {
            addBubble(
                text = context.getString(R.string.ai_placeholder_greeting),
                isUser = false,
                isError = false,
                copyable = false
            )
        } else {
            history.forEach { entry ->
                addBubble(entry.question, isUser = true, isError = false, copyable = true)
                entry.answer?.let {
                    addBubble(it, isUser = false, isError = entry.isError, copyable = true)
                }
                if (entry.answer == null) {
                    addTypingIndicator()
                }
            }
        }

        binding.scrollFloatMessages.post {
            binding.scrollFloatMessages.fullScroll(View.FOCUS_DOWN)
            updateScrollButton()
        }
    }

    fun showTransientStatus(message: String, isError: Boolean) {
        binding.tvFloatStatus.visibility = View.VISIBLE
        binding.tvFloatStatus.text = message
        binding.tvFloatStatus.setTextColor(
            ContextCompat.getColor(context, if (isError) R.color.error else R.color.accent)
        )
    }

    /** Refresh the "jump to latest" affordance; called on scroll. */
    fun updateScrollButton() {
        val sv = binding.scrollFloatMessages
        val child = sv.getChildAt(0) ?: return
        val canScrollDown = sv.scrollY + sv.height < child.height - context.dp(24)
        binding.btnFloatScrollBottom.visibility = if (canScrollDown) View.VISIBLE else View.GONE
    }

    fun scrollView(): View = binding.scrollFloatMessages

    private fun addTypingIndicator() {
        val tv = TextView(context)
        tv.text = context.getString(R.string.ai_loading)
        tv.textSize = 12f
        tv.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        tv.setPadding(context.dp(10), context.dp(6), context.dp(10), context.dp(6))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = context.dp(2)
        lp.bottomMargin = context.dp(6)
        lp.gravity = Gravity.START
        binding.llFloatMessages.addView(tv, lp)
    }

    private fun addBubble(text: String, isUser: Boolean, isError: Boolean, copyable: Boolean) {
        val tv = TextView(context)
        tv.text = text
        tv.textSize = 13f
        tv.setTextColor(
            if (isUser) ContextCompat.getColor(context, R.color.bg_primary)
            else ContextCompat.getColor(context, R.color.text_primary)
        )
        tv.setPadding(context.dp(10), context.dp(8), context.dp(10), context.dp(8))
        tv.maxWidth = context.dp(280)
        tv.setTextIsSelectable(copyable && !isUser)

        val bg = ContextCompat.getDrawable(
            context,
            if (isUser) R.drawable.bg_bubble_user else R.drawable.bg_bubble_ai
        )?.mutate()
        if (isError) {
            (bg as? GradientDrawable)?.setColor(
                ContextCompat.getColor(context, R.color.bg_key_special)
            )
            tv.setTextColor(ContextCompat.getColor(context, R.color.error))
        }
        tv.background = bg

        if (copyable) {
            tv.setOnLongClickListener {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Secret AI", text))
                showTransientStatus(context.getString(R.string.ai_copied), isError = false)
                true
            }
        }

        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = context.dp(4)
        lp.bottomMargin = context.dp(4)
        lp.gravity = if (isUser) Gravity.END else Gravity.START
        binding.llFloatMessages.addView(tv, lp)
    }
}
