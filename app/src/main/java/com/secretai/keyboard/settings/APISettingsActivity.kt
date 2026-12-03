package com.secretai.keyboard.settings

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.secretai.keyboard.R
import com.secretai.keyboard.ai.AIRepository
import com.secretai.keyboard.databinding.ActivityApiSettingsBinding
import com.secretai.keyboard.network.NetworkErrors
import com.secretai.keyboard.network.NetworkResult
import com.secretai.keyboard.security.SecureStorage
import com.secretai.keyboard.store.SettingsRepository
import kotlinx.coroutines.launch

class APISettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityApiSettingsBinding
    private lateinit var secure: SecureStorage
    private lateinit var settings: SettingsRepository
    private val repository by lazy { AIRepository(this) }
    private val adapter = ModelAdapter { model -> selectModel(model.id) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityApiSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setTitle(R.string.enrai_api_settings)

        secure = SecureStorage(this)
        settings = SettingsRepository(this)

        binding.rvModels.layoutManager = LinearLayoutManager(this)
        binding.rvModels.adapter = adapter

        loadApiKey()
        binding.btnToggleKey.setOnClickListener { toggleKeyVisibility() }
        binding.btnSaveKey.setOnClickListener { saveKey() }
        binding.btnDeleteKey.setOnClickListener { deleteKey() }
        binding.btnTestApi.setOnClickListener { testConnection() }
        binding.btnRefreshModels.setOnClickListener { loadModels() }

        refreshSelectedModelLabel()
    }

    private fun loadApiKey() {
        binding.etApiKey.setText(secure.getApiKey().orEmpty())
    }

    private fun toggleKeyVisibility() {
        val et = binding.etApiKey
        val visible = et.inputType and InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD != 0
        if (visible) {
            et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.btnToggleKey.setImageResource(R.drawable.ic_visibility)
        } else {
            et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            binding.btnToggleKey.setImageResource(R.drawable.ic_visibility_off)
        }
        et.setSelection(et.text.length)
    }

    private fun saveKey() {
        val key = binding.etApiKey.text?.toString().orEmpty().trim()
        if (key.isBlank()) {
            toast(getString(R.string.msg_enter_key))
            return
        }
        secure.saveApiKey(key)
        toast(getString(R.string.msg_key_saved))
        showStatus(getString(R.string.status_api_ok), ok = true)
    }

    private fun deleteKey() {
        AlertDialog.Builder(this)
            .setTitle(R.string.btn_delete)
            .setMessage(R.string.msg_enter_key)
            .setPositiveButton(R.string.yes) { _, _ ->
                secure.deleteApiKey()
                binding.etApiKey.setText("")
                refreshSelectedModelLabel()
                toast(getString(R.string.msg_key_deleted))
                showStatus(getString(R.string.status_not_configured), ok = false)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun testConnection() {
        val key = binding.etApiKey.text?.toString().orEmpty().trim()
            .ifEmpty { secure.getApiKey().orEmpty() }
        if (key.isBlank()) {
            showStatus(getString(R.string.msg_enter_key), ok = false)
            return
        }
        binding.btnTestApi.isEnabled = false
        showStatus(getString(R.string.status_testing), ok = true)
        lifecycleScope.launch {
            val result = repository.fetchModelsWith(key)
            binding.btnTestApi.isEnabled = true
            when (result) {
                is NetworkResult.Success -> {
                    showStatus(getString(R.string.status_api_ok), ok = true)
                    binding.rvModels.visibility = View.VISIBLE
                    binding.tvModelsStatus.text = getString(R.string.msg_models_loaded)
                    currentModels = result.data
                    adapter.submit(result.data, settings.selectedModel())
                }
                is NetworkResult.Error -> {
                    showStatus(NetworkErrors.message(this@APISettingsActivity, result.kind), ok = false)
                }
            }
        }
    }

    private fun loadModels() {
        lifecycleScope.launch {
            binding.tvModelsStatus.text = getString(R.string.model_loading)
            when (val result = repository.fetchModels()) {
                is NetworkResult.Success -> {
                    binding.rvModels.visibility = View.VISIBLE
                    binding.tvModelsStatus.text = getString(R.string.msg_models_loaded)
                    currentModels = result.data
                    adapter.submit(result.data, settings.selectedModel())
                }
                is NetworkResult.Error -> {
                    binding.tvModelsStatus.text =
                        NetworkErrors.message(this@APISettingsActivity, result.kind)
                }
            }
        }
    }

    private fun selectModel(id: String) {
        lifecycleScope.launch {
            settings.setSelectedModel(id)
            adapter.submit(currentModels, id)
            refreshSelectedModelLabel()
        }
    }

    private var currentModels: List<com.secretai.keyboard.network.ModelInfo> = emptyList()

    private fun refreshSelectedModelLabel() {
        lifecycleScope.launch {
            val model = settings.selectedModel()
            binding.tvModelsStatus.text = model?.let { "Model: $it" }
                ?: getString(R.string.status_no_model)
        }
    }

    private fun showStatus(text: String, ok: Boolean) {
        binding.tvApiStatus.visibility = View.VISIBLE
        binding.tvApiStatus.text = text
        binding.tvApiStatus.setTextColor(
            if (ok) androidx.core.content.ContextCompat.getColor(this, R.color.accent)
            else androidx.core.content.ContextCompat.getColor(this, R.color.error)
        )
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}
