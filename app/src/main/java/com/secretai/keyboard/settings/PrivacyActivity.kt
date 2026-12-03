package com.secretai.keyboard.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.secretai.keyboard.R
import com.secretai.keyboard.databinding.ActivityPrivacyBinding

class PrivacyActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityPrivacyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setTitle(R.string.privacy_title)
    }
}
