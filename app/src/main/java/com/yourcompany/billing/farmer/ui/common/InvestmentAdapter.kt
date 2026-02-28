package com.yourcompany.billing.farmer.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.databinding.ItemInvestmentBinding
import com.yourcompany.billing.farmer.data.local.entity.InvestmentEntity
import com.yourcompany.billing.farmer.util.DateUtils
import com.yourcompany.billing.farmer.util.Formatters

class InvestmentAdapter : ListAdapter<InvestmentEntity, InvestmentAdapter.InvestmentViewHolder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InvestmentViewHolder {
        val binding = ItemInvestmentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return InvestmentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: InvestmentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class InvestmentViewHolder(private val binding: ItemInvestmentBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: InvestmentEntity) {
            binding.tvTitle.text = item.category
            binding.tvAmount.text = Formatters.currency(item.amount)
            binding.tvMeta.text = DateUtils.toDisplayDate(binding.root.context, item.date)
            binding.tvNote.text = item.note
            binding.tvNote.visibility = if (item.note.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        }
    }

    private object Diff : DiffUtil.ItemCallback<InvestmentEntity>() {
        override fun areItemsTheSame(oldItem: InvestmentEntity, newItem: InvestmentEntity): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: InvestmentEntity, newItem: InvestmentEntity): Boolean = oldItem == newItem
    }
}

