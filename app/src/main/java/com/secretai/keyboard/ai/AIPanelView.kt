package com.secretai.keyboard.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.secretai.keyboard.R
import com.secretai.keyboard.databinding.AiPanelBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The AI panel embedded inside the keyboard. Binds to a single [AIController]
 * so it can never duplicate the panel.
 */
class AIPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val binding: AiPanelBinding = AiPanelBinding.inflate(
        LayoutInflater.from(context), this, true
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null
    private var controller: AIController? = null
    private var onCloseRequested: (() -> Unit)? = null

    init {
        binding.btnAiClose.setOnClickListener {
            onCloseRequested?.invoke()
        }
        binding.btnAiSend.setOnClickListener { send() }
        binding.btnAiCopy.setOnClickListener { copyResponse() }
        binding.btnAiClear.setOnClickListener { controller?.clear() }
        binding.etAiInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                send()
                true
            } else {
                false
            }
        }
    }

    fun attach(controller: AIController, onCloseRequested: () -> Unit) {
        this.controller = controller
        this.onCloseRequested = onCloseRequested
        collectJob?.cancel()
        collectJob = scope.launch {
            controller.state.collectLatest { render(it) }
        }
    }

    fun detach() {
        collectJob?.cancel()
        collectJob = null
        controller = null
        onCloseRequested = null
    }

    fun setPanelHeightPx(px: Int) {
        layoutParams = layoutParams?.apply { height = px } ?: LayoutParams(
            LayoutParams.MATCH_PARENT, px
        ).also { layoutParams = it }
    }

    private fun send() {
        val text = binding.etAiInput.text?.toString().orEmpty().trim()
        if (text.isEmpty()) return
        binding.etAiInput.setText("")
        controller?.submit(text)
    }

    private fun copyResponse() {
        val state = controller?.state?.value ?: return
        val text = state.response
            ?: state.history.lastOrNull { it.answer != null }?.answer
            ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Secret AI", text))
        showState(context.getString(R.string.ai_copied), isError = false)
    }

    private fun render(state: AIUiState) {
        // Connection indicator.
        if (state.error != null) {
            binding.tvAiStatus.text = context.getString(R.string.ai_status_delayed)
            binding.tvAiStatus.setTextColor(ContextCompat.getColor(context, R.color.error))
        } else {
            binding.tvAiStatus.text = context.getString(R.string.ai_status_live)
            binding.tvAiStatus.setTextColor(ContextCompat.getColor(context, R.color.accent))
        }

        // Loading / error line.
        when (state.status) {
            PanelStatus.LOADING -> {
                binding.tvAiState.visibility = VISIBLE
                binding.tvAiState.text = context.getString(R.string.ai_loading)
                binding.tvAiState.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            }
            PanelStatus.ERROR -> {
                binding.tvAiState.visibility = VISIBLE
                binding.tvAiState.text = state.error ?: context.getString(R.string.ai_error_generic)
                binding.tvAiState.setTextColor(ContextCompat.getColor(context, R.color.error))
            }
            else -> {
                binding.tvAiState.visibility = GONE
            }
        }

        // Messages.
        binding.llMessages.removeAllViews()
        if (state.history.isEmpty()) {
            addBubble(
                context.getString(R.string.ai_placeholder_greeting),
                isUser = false, isError = false
            )
        } else {
            state.history.forEach { entry ->
                addBubble(entry.question, isUser = true, isError = false)
                entry.answer?.let { addBubble(it, isUser = false, isError = entry.isError) }
            }
        }
        binding.scrollMessages.post {
            binding.scrollMessages.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun addBubble(text: String, isUser: Boolean, isError: Boolean) {
        val tv = TextView(context)
        tv.text = text
        tv.textSize = 13f
        tv.setTextColor(
            if (isUser) ContextCompat.getColor(context, R.color.bg_primary)
            else ContextCompat.getColor(context, R.color.text_primary)
        )
        tv.setPadding(dp(10), dp(7), dp(10), dp(7))
        tv.maxWidth = dp(300)
        val bg = ContextCompat.getDrawable(
            context,
            if (isUser) R.drawable.bg_bubble_user else R.drawable.bg_bubble_ai
        )?.mutate()
        if (isError) {
            val shape = bg as? GradientDrawable
            shape?.setColor(ContextCompat.getColor(context, R.color.bg_key_special))
            tv.setTextColor(ContextCompat.getColor(context, R.color.error))
        }
        tv.background = bg

        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(4)
        lp.bottomMargin = dp(4)
        lp.gravity = if (isUser) Gravity.END else Gravity.START
        binding.llMessages.addView(tv, lp)
    }

    private fun showState(message: String, isError: Boolean) {
        binding.tvAiState.visibility = VISIBLE
        binding.tvAiState.text = message
        binding.tvAiState.setTextColor(
            ContextCompat.getColor(
                context,
                if (isError) R.color.error else R.color.accent
            )
        )
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
