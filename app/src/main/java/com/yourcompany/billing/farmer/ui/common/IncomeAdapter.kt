package com.yourcompany.billing.farmer.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.databinding.ItemIncomeBinding
import com.yourcompany.billing.farmer.data.local.entity.IncomeEntity
import com.yourcompany.billing.farmer.util.DateUtils
import com.yourcompany.billing.farmer.util.Formatters

class IncomeAdapter : ListAdapter<IncomeEntity, IncomeAdapter.IncomeViewHolder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IncomeViewHolder {
        val binding = ItemIncomeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return IncomeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: IncomeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class IncomeViewHolder(private val binding: ItemIncomeBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: IncomeEntity) {
            binding.tvAmount.text = Formatters.currency(item.amount)
            binding.tvDate.text = DateUtils.toDisplayDate(binding.root.context, item.date)
            binding.tvSource.text = item.source
            binding.tvNote.text = item.note
            binding.tvNote.visibility = if (item.note.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        }
    }

    private object Diff : DiffUtil.ItemCallback<IncomeEntity>() {
        override fun areItemsTheSame(oldItem: IncomeEntity, newItem: IncomeEntity): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: IncomeEntity, newItem: IncomeEntity): Boolean = oldItem == newItem
    }
}

