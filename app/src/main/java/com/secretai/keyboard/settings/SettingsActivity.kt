package com.secretai.keyboard.settings

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.secretai.keyboard.R
import com.secretai.keyboard.compatibility.CompatibilityActivity
import com.secretai.keyboard.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setTitle(R.string.settings_title)

        binding.rowKeyboard.setOnClickListener {
            startActivity(Intent(this, KeyboardSettingsActivity::class.java))
        }
        binding.rowApi.setOnClickListener {
            startActivity(Intent(this, APISettingsActivity::class.java))
        }
        binding.rowFloating.setOnClickListener {
            startActivity(Intent(this, FloatingSettingsActivity::class.java))
        }
        binding.rowCompatibility.setOnClickListener {
            startActivity(Intent(this, CompatibilityActivity::class.java))
        }
        binding.rowPrivacy.setOnClickListener {
            startActivity(Intent(this, PrivacyActivity::class.java))
        }
    }
}
