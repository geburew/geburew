package com.secretai.keyboard.settings

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.secretai.keyboard.R
import com.secretai.keyboard.databinding.ItemModelBinding
import com.secretai.keyboard.network.ModelInfo

class ModelAdapter(
    private val onSelect: (ModelInfo) -> Unit
) : RecyclerView.Adapter<ModelAdapter.VH>() {

    private var items: List<ModelInfo> = emptyList()
    private var selectedId: String? = null

    fun submit(list: List<ModelInfo>, selected: String?) {
        items = list
        selectedId = selected
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemModelBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    inner class VH(private val binding: ItemModelBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(model: ModelInfo) {
            val ctx = binding.root.context
            binding.tvModelId.text = model.id
            val selected = model.id == selectedId
            binding.tvModelBadge.visibility = if (selected) View.VISIBLE else View.GONE
            binding.tvModelBadge.text = ctx.getString(R.string.status_active)
            binding.tvModelId.setTextColor(
                if (selected) androidx.core.content.ContextCompat.getColor(ctx, R.color.accent)
                else androidx.core.content.ContextCompat.getColor(ctx, R.color.text_primary)
            )
            binding.root.setOnClickListener { onSelect(model) }
        }
    }
}
