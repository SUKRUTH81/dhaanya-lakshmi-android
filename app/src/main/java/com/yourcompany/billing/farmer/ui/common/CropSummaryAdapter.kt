package com.yourcompany.billing.farmer.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.ItemCropOverviewBinding
import com.yourcompany.billing.farmer.domain.CropFinancialSummary
import com.yourcompany.billing.farmer.util.Formatters

class CropSummaryAdapter(
    private val onClick: (CropFinancialSummary) -> Unit,
    private val showTapHint: Boolean
) : ListAdapter<CropFinancialSummary, CropSummaryAdapter.CropSummaryViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CropSummaryViewHolder {
        val binding = ItemCropOverviewBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CropSummaryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CropSummaryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CropSummaryViewHolder(
        private val binding: ItemCropOverviewBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CropFinancialSummary) {
            binding.tvCropName.text = item.crop.cropName
            binding.tvSeason.text = item.crop.season
            binding.tvInvestment.text = Formatters.currency(item.totalInvestment)
            binding.tvDebt.text = Formatters.currency(item.outstandingDebt)
            binding.tvInterest.text = Formatters.currency(item.outstandingInterest)
            binding.tvIncome.text = Formatters.currency(item.totalIncome)
            binding.tvNet.text = Formatters.netLabel(binding.root.context, item.netResult)

            val isPositiveRevenue = item.revenueAboveInvestment
            binding.ivTrend.setImageResource(if (isPositiveRevenue) R.drawable.ic_trending_up else R.drawable.ic_trending_down)
            binding.ivTrend.setColorFilter(
                ContextCompat.getColor(
                    binding.root.context,
                    if (isPositiveRevenue) R.color.colorSuccess else R.color.colorDanger
                )
            )

            binding.tvTrend.text = if (isPositiveRevenue) {
                binding.root.context.getString(R.string.revenue_above_investment)
            } else {
                binding.root.context.getString(R.string.revenue_below_investment)
            }
            binding.tvTrend.setTextColor(
                ContextCompat.getColor(
                    binding.root.context,
                    if (isPositiveRevenue) R.color.colorSuccess else R.color.colorDanger
                )
            )

            binding.tvTapHint.visibility = if (showTapHint) android.view.View.VISIBLE else android.view.View.GONE
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CropFinancialSummary>() {
        override fun areItemsTheSame(oldItem: CropFinancialSummary, newItem: CropFinancialSummary): Boolean {
            return oldItem.crop.id == newItem.crop.id
        }

        override fun areContentsTheSame(oldItem: CropFinancialSummary, newItem: CropFinancialSummary): Boolean {
            return oldItem == newItem
        }
    }
}

