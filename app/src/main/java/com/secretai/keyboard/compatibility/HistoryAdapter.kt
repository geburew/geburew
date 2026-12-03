package com.secretai.keyboard.compatibility

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.secretai.keyboard.R
import com.secretai.keyboard.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter : RecyclerView.Adapter<HistoryAdapter.VH>() {

    private var items: List<TestRecord> = emptyList()

    fun submit(list: List<TestRecord>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    class VH(private val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: TestRecord) {
            val ctx = binding.root.context
            binding.tvHistoryTitle.text = "${record.testType} • ${record.targetPackage}"
            binding.tvHistoryStatus.text = record.status.name
            binding.tvHistoryStatus.setTextColor(
                ContextCompat.getColor(
                    ctx,
                    when (record.status) {
                        TestStatus.ALLOWED -> R.color.accent
                        TestStatus.BLOCKED -> R.color.error
                        else -> R.color.text_secondary
                    }
                )
            )
            binding.tvHistoryMessage.text = record.message
            val time = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
                .format(Date(record.timestamp))
            binding.tvHistoryMeta.text = "Android ${record.androidVersion} • v${record.appVersion} • $time"
        }
    }
}
