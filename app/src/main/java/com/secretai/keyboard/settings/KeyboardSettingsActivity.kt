package com.secretai.keyboard.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.secretai.keyboard.R
import com.secretai.keyboard.databinding.ActivityKeyboardSettingsBinding
import com.secretai.keyboard.store.SettingsRepository
import kotlinx.coroutines.launch

class KeyboardSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityKeyboardSettingsBinding
    private lateinit var settings: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityKeyboardSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setTitle(R.string.keyboard_settings)

        settings = SettingsRepository(this)

        binding.sbHeight.max = 2
        binding.sbGestureTimeout.max = SettingsRepository.MAX_GESTURE_TIMEOUT -
            SettingsRepository.MIN_GESTURE_TIMEOUT

        binding.sbHeight.setOnSeekBarChangeListener(simpleSeek { value ->
            lifecycleScope.launch { settings.setKeyboardHeight(value) }
            binding.tvHeightValue.text = heightLabel(value)
        })

        binding.sbGestureTimeout.setOnSeekBarChangeListener(simpleSeek { value ->
            val timeout = value + SettingsRepository.MIN_GESTURE_TIMEOUT
            lifecycleScope.launch { settings.setGestureTimeoutMs(timeout) }
            binding.tvGestureTimeoutValue.text = "$timeout ms"
        })

        binding.swSound.setOnCheckedChangeListener { _, v ->
            lifecycleScope.launch { settings.setSoundEnabled(v) }
        }
        binding.swVibration.setOnCheckedChangeListener { _, v ->
            lifecycleScope.launch { settings.setVibrationEnabled(v) }
        }
        binding.swSuggestions.setOnCheckedChangeListener { _, v ->
            lifecycleScope.launch { settings.setSuggestionsEnabled(v) }
        }
        binding.swAutocorrect.setOnCheckedChangeListener { _, v ->
            lifecycleScope.launch { settings.setAutocorrectEnabled(v) }
        }
        binding.swGesture.setOnCheckedChangeListener { _, v ->
            lifecycleScope.launch { settings.setGestureEnabled(v) }
        }

        binding.btnLangId.setOnClickListener {
            lifecycleScope.launch { settings.setLanguage("id") }
            highlightLanguage("id")
        }
        binding.btnLangEn.setOnClickListener {
            lifecycleScope.launch { settings.setLanguage("en") }
            highlightLanguage("en")
        }

        load()
    }

    private fun load() {
        lifecycleScope.launch {
            val height = settings.keyboardHeight()
            binding.sbHeight.progress = height
            binding.tvHeightValue.text = heightLabel(height)

            val timeout = settings.gestureTimeoutMs()
            binding.sbGestureTimeout.progress = timeout - SettingsRepository.MIN_GESTURE_TIMEOUT
            binding.tvGestureTimeoutValue.text = "$timeout ms"

            binding.swSound.isChecked = settings.soundEnabled()
            binding.swVibration.isChecked = settings.vibrationEnabled()
            binding.swSuggestions.isChecked = settings.suggestionsEnabled()
            binding.swAutocorrect.isChecked = settings.autocorrectEnabled()
            binding.swGesture.isChecked = settings.gestureEnabled()

            highlightLanguage(settings.language())
        }
    }

    private fun highlightLanguage(lang: String) {
        val accent = ContextCompat.getColor(this, R.color.accent)
        val secondary = ContextCompat.getColor(this, R.color.text_secondary)
        binding.btnLangId.setTextColor(if (lang == "id") accent else secondary)
        binding.btnLangEn.setTextColor(if (lang == "en") accent else secondary)
    }

    private fun heightLabel(value: Int): String = when (value) {
        SettingsRepository.HEIGHT_COMPACT -> getString(R.string.height_value_small)
        SettingsRepository.HEIGHT_TALL -> getString(R.string.height_value_large)
        else -> getString(R.string.height_value_medium)
    }

    private fun simpleSeek(onValue: (Int) -> Unit) =
        object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) onValue(progress)
            }
            override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {}
        }
}
