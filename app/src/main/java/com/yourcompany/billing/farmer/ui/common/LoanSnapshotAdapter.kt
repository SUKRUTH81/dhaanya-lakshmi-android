package com.yourcompany.billing.farmer.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.ItemLoanBinding
import com.yourcompany.billing.farmer.domain.LoanSnapshot
import com.yourcompany.billing.farmer.util.DateUtils
import com.yourcompany.billing.farmer.util.Formatters

class LoanSnapshotAdapter : ListAdapter<LoanSnapshot, LoanSnapshotAdapter.LoanViewHolder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LoanViewHolder {
        val binding = ItemLoanBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LoanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LoanViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class LoanViewHolder(private val binding: ItemLoanBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: LoanSnapshot) {
            binding.tvSource.text = item.loan.source
            binding.tvPrincipal.text = binding.root.context.getString(
                R.string.principal_with_value,
                Formatters.currency(item.loan.principal)
            )
            binding.tvRemaining.text = binding.root.context.getString(
                R.string.remaining_with_value,
                Formatters.currency(item.outstandingPrincipal)
            )
            binding.tvInterest.text = binding.root.context.getString(
                R.string.interest_with_value,
                Formatters.currency(item.outstandingInterest)
            )
            binding.tvDate.text = DateUtils.toDisplayDate(binding.root.context, item.loan.dateTaken)
            binding.tvRate.text = Formatters.percent(item.loan.interestRate)
            binding.tvStatus.text = if (item.isClosed) {
                binding.root.context.getString(R.string.loan_closed)
            } else {
                binding.root.context.getString(R.string.loan_open)
            }
            binding.tvStatus.setTextColor(
                androidx.core.content.ContextCompat.getColor(
                    binding.root.context,
                    if (item.isClosed) R.color.colorSuccess else R.color.colorWarning
                )
            )
        }
    }

    private object Diff : DiffUtil.ItemCallback<LoanSnapshot>() {
        override fun areItemsTheSame(oldItem: LoanSnapshot, newItem: LoanSnapshot): Boolean = oldItem.loan.id == newItem.loan.id
        override fun areContentsTheSame(oldItem: LoanSnapshot, newItem: LoanSnapshot): Boolean = oldItem == newItem
    }
}

