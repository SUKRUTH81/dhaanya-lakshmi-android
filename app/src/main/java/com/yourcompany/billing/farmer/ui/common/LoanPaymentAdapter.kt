package com.yourcompany.billing.farmer.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.databinding.ItemLoanPaymentBinding
import com.yourcompany.billing.farmer.data.local.entity.LoanPaymentEntity
import com.yourcompany.billing.farmer.util.DateUtils
import com.yourcompany.billing.farmer.util.Formatters

class LoanPaymentAdapter : ListAdapter<LoanPaymentEntity, LoanPaymentAdapter.PaymentViewHolder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PaymentViewHolder {
        val binding = ItemLoanPaymentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PaymentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PaymentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PaymentViewHolder(private val binding: ItemLoanPaymentBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: LoanPaymentEntity) {
            binding.tvAmount.text = Formatters.currency(item.amount)
            binding.tvDate.text = DateUtils.toDisplayDate(binding.root.context, item.paymentDate)
            binding.tvSource.text = item.incomeSource
            binding.tvNote.text = item.note
            binding.tvNote.visibility = if (item.note.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        }
    }

    private object Diff : DiffUtil.ItemCallback<LoanPaymentEntity>() {
        override fun areItemsTheSame(oldItem: LoanPaymentEntity, newItem: LoanPaymentEntity): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: LoanPaymentEntity, newItem: LoanPaymentEntity): Boolean = oldItem == newItem
    }
}

