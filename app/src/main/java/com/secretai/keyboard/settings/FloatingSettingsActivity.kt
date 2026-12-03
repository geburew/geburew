package com.secretai.keyboard.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.secretai.keyboard.R
import com.secretai.keyboard.databinding.ActivityFloatingSettingsBinding
import com.secretai.keyboard.floating.FloatingController
import com.secretai.keyboard.floating.SecretFloatingService
import com.secretai.keyboard.store.SettingsRepository
import kotlinx.coroutines.launch

class FloatingSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFloatingSettingsBinding
    private lateinit var settings: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFloatingSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setTitle(R.string.floating_settings)

        settings = SettingsRepository(this)

        binding.sbBubbleSize.max = 2
        binding.sbBubbleOpacity.max = 70 // 30..100

        binding.sbBubbleSize.setOnSeekBarChangeListener(seek { value ->
            lifecycleScope.launch { settings.setBubbleSize(value) }
        })
        binding.sbBubbleOpacity.setOnSeekBarChangeListener(seek { value ->
            lifecycleScope.launch { settings.setBubbleOpacity(value + 30) }
        })

        binding.swEnableFloating.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch {
                settings.setFloatingEnabled(checked)
                if (checked) enableFloating() else disableFloating()
            }
        }
        binding.swSnapEdges.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { settings.setBubbleSnapToEdge(checked) }
        }
        binding.swHaptics.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { settings.setBubbleHaptics(checked) }
        }
        binding.swAutoStart.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { settings.setFloatingAutoStart(checked) }
        }

        binding.btnGrantOverlay.setOnClickListener { requestOverlayPermission() }

        // Resetting to the default position just clears the remembered spot so the
        // bubble reappears on the last chosen side (left/right) next time it opens.
        binding.btnPosLeft.setOnClickListener {
            lifecycleScope.launch {
                settings.setBubblePosition("left")
                settings.clearBubblePosition()
            }
            highlightPosition("left")
        }
        binding.btnPosRight.setOnClickListener {
            lifecycleScope.launch {
                settings.setBubblePosition("right")
                settings.clearBubblePosition()
            }
            highlightPosition("right")
        }

        load()
    }

    override fun onResume() {
        super.onResume()
        refreshOverlayStatus()
        refreshRunningStatus()
    }

    private fun enableFloating() {
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
            return
        }
        // If the system refuses to start the overlay service, revert the switch so
        // the UI never shows "on" while nothing is running.
        val started = FloatingController.start(this)
        if (!started) {
            Toast.makeText(this, getString(R.string.floating_service_required), Toast.LENGTH_LONG)
                .show()
            binding.swEnableFloating.isChecked = false
            lifecycleScope.launch { settings.setFloatingEnabled(false) }
        }
    }

    private fun disableFloating() {
        stopService(Intent(this, SecretFloatingService::class.java))
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun load() {
        lifecycleScope.launch {
            binding.sbBubbleSize.progress = settings.bubbleSize()
            binding.sbBubbleOpacity.progress = settings.bubbleOpacity() - 30
            binding.swEnableFloating.isChecked = settings.floatingEnabled()
            binding.swSnapEdges.isChecked = settings.bubbleSnapToEdge()
            binding.swHaptics.isChecked = settings.bubbleHaptics()
            binding.swAutoStart.isChecked = settings.floatingAutoStart()
            highlightPosition(settings.bubblePosition())
        }
        refreshOverlayStatus()
        refreshRunningStatus()
    }

    private fun refreshOverlayStatus() {
        val granted = Settings.canDrawOverlays(this)
        binding.tvOverlayStatus.text =
            getString(if (granted) R.string.overlay_granted else R.string.overlay_missing)
        binding.tvOverlayStatus.setTextColor(
            androidx.core.content.ContextCompat.getColor(
                this, if (granted) R.color.accent else R.color.text_secondary
            )
        )
        // The enable switch is meaningless without the overlay permission.
        binding.swEnableFloating.isEnabled = granted
    }

    private fun refreshRunningStatus() {
        val running = SecretFloatingService.running
        binding.tvFloatingStatus.text =
            getString(if (running) R.string.floating_running else R.string.floating_stopped)
    }

    private fun highlightPosition(pos: String) {
        val accent = androidx.core.content.ContextCompat.getColor(this, R.color.accent)
        val secondary = androidx.core.content.ContextCompat.getColor(this, R.color.text_secondary)
        binding.btnPosLeft.setTextColor(if (pos == "left") accent else secondary)
        binding.btnPosRight.setTextColor(if (pos == "right") accent else secondary)
    }

    private fun seek(onValue: (Int) -> Unit) =
        object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) onValue(progress)
            }
            override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {}
        }
}
