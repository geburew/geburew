package com.secretai.keyboard.compatibility

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.secretai.keyboard.R
import com.secretai.keyboard.databinding.ActivityCompatibilityBinding
import kotlinx.coroutines.launch

class CompatibilityActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCompatibilityBinding
    private lateinit var tester: CompatibilityTester
    private lateinit var repository: TestHistoryRepository
    private val adapter = HistoryAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCompatibilityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setTitle(R.string.compatibility_test)

        tester = CompatibilityTester(this)
        repository = TestHistoryRepository(this)

        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        binding.rvHistory.adapter = adapter

        binding.btnTestKeyboardCompat.setOnClickListener { runTest { tester.testKeyboard() } }
        binding.btnTestOverlayCompat.setOnClickListener { runTest { tester.testOverlay() } }
        binding.btnTestCeb.setOnClickListener { showCebManualDialog() }
        binding.btnExportReport.setOnClickListener { exportReport() }

        reloadHistory()
    }

    private fun runTest(test: suspend () -> TestRecord) {
        lifecycleScope.launch {
            binding.tvCompatStatus.visibility = View.VISIBLE
            binding.tvCompatStatus.text = getString(R.string.status_testing)
            val record = test()
            repository.add(record)
            binding.tvCompatStatus.text = "${record.status.name}: ${record.message}"
            reloadHistory()
        }
    }

    private fun showCebManualDialog() {
        val options = arrayOf(
            getString(R.string.status_allowed),
            getString(R.string.status_blocked),
            getString(R.string.status_inconclusive)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.test_ceb)
            .setMessage(R.string.compat_ceb_manual_hint)
            .setItems(options) { _, which ->
                val status = when (which) {
                    0 -> TestStatus.ALLOWED
                    1 -> TestStatus.BLOCKED
                    else -> TestStatus.INCONCLUSIVE
                }
                val msg = when (status) {
                    TestStatus.ALLOWED -> getString(R.string.compat_msg_ceb_manual_allowed)
                    TestStatus.BLOCKED -> getString(R.string.compat_msg_ceb_manual_blocked)
                    else -> getString(R.string.compat_msg_ceb_inconclusive)
                }
                val record = tester.recordManual(CompatibilityTester.TYPE_CEB, status, msg)
                lifecycleScope.launch {
                    repository.add(record)
                    binding.tvCompatStatus.visibility = View.VISIBLE
                    binding.tvCompatStatus.text = "${record.status.name}: $msg"
                    reloadHistory()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun reloadHistory() {
        lifecycleScope.launch {
            val records = repository.load()
            adapter.submit(records)
            val empty = records.isEmpty()
            binding.tvHistoryEmpty.visibility = if (empty) View.VISIBLE else View.GONE
            binding.rvHistory.visibility = if (empty) View.GONE else View.VISIBLE
        }
    }

    private fun exportReport() {
        lifecycleScope.launch {
            val records = repository.load()
            val text = tester.reportText(records)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, "Secret AI Keyboard — Compatibility Report")
            }
            startActivity(Intent.createChooser(send, getString(R.string.export_report)))
        }
    }
}
