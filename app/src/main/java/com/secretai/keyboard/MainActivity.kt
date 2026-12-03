package com.secretai.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.secretai.keyboard.ai.AIRepository
import com.secretai.keyboard.compatibility.CompatibilityActivity
import com.secretai.keyboard.databinding.ActivityMainBinding
import com.secretai.keyboard.floating.SecretFloatingService
import com.secretai.keyboard.network.NetworkErrors
import com.secretai.keyboard.network.NetworkResult
import com.secretai.keyboard.security.SecureStorage
import com.secretai.keyboard.settings.APISettingsActivity
import com.secretai.keyboard.settings.FloatingSettingsActivity
import com.secretai.keyboard.settings.PrivacyActivity
import com.secretai.keyboard.settings.SettingsActivity
import com.secretai.keyboard.store.SettingsRepository
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var secure: SecureStorage
    private lateinit var settings: SettingsRepository
    private val repository by lazy { AIRepository(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        secure = SecureStorage(this)
        settings = SettingsRepository(this)

        binding.btnEnableKeyboard.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        binding.btnTestConnection.setOnClickListener { testConnection() }
        binding.btnOpenCompatibility.setOnClickListener {
            startActivity(Intent(this, CompatibilityActivity::class.java))
        }
        binding.btnOpenApiSettings.setOnClickListener {
            startActivity(Intent(this, APISettingsActivity::class.java))
        }
        binding.btnOpenFloating.setOnClickListener {
            startActivity(Intent(this, FloatingSettingsActivity::class.java))
        }
        binding.btnOpenSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.btnOpenPrivacy.setOnClickListener {
            startActivity(Intent(this, PrivacyActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatuses()
    }

    private fun refreshStatuses() {
        lifecycleScope.launch {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            val keyboardEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
            binding.statusKeyboardValue.text =
                getString(if (keyboardEnabled) R.string.status_active else R.string.status_inactive)

            val hasKey = secure.hasApiKey()
            val model = settings.selectedModel()

            binding.statusEnraiValue.text =
                getString(if (hasKey) R.string.status_connected else R.string.status_not_configured)
            binding.statusEnraiValue.setTextColor(
                ContextCompat.getColor(this@MainActivity, if (hasKey) R.color.accent else R.color.text_secondary)
            )

            binding.statusModelValue.text =
                model ?: getString(R.string.status_no_model)

            val running = SecretFloatingService.running
            binding.statusFloatingValue.text =
                getString(if (running) R.string.status_active else R.string.status_inactive)
            binding.statusFloatingValue.setTextColor(
                ContextCompat.getColor(this@MainActivity, if (running) R.color.accent else R.color.text_secondary)
            )
        }
    }

    private fun testConnection() {
        if (!secure.hasApiKey()) {
            showToast(getString(R.string.msg_enter_key))
            return
        }
        binding.btnTestConnection.isEnabled = false
        showToast(getString(R.string.status_testing))
        lifecycleScope.launch {
            when (val result = repository.fetchModels()) {
                is NetworkResult.Success -> showToast(getString(R.string.status_connected))
                is NetworkResult.Error ->
                    showToast(NetworkErrors.message(this@MainActivity, result.kind))
            }
            binding.btnTestConnection.isEnabled = true
        }
    }

    private fun showToast(text: String) {
        binding.tvToast.visibility = View.VISIBLE
        binding.tvToast.text = text
        binding.tvToast.postDelayed({ binding.tvToast.visibility = View.GONE }, 3000)
    }
}
