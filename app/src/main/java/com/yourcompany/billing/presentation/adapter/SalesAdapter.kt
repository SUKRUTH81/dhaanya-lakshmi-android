package com.yourcompany.billing.presentation.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.R
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.relation.SaleItemWithProduct
import com.yourcompany.billing.databinding.ItemSaleBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SalesAdapter(
    private val onSaleClicked: (Sale) -> Unit
) : ListAdapter<Sale, SalesAdapter.SaleViewHolder>(DiffCallback) {

    private var saleItemsBySaleId: Map<Int, List<SaleItemWithProduct>> = emptyMap()

    fun submitSaleItems(map: Map<Int, List<SaleItemWithProduct>>) {
        saleItemsBySaleId = map
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SaleViewHolder {
        val binding = ItemSaleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SaleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SaleViewHolder, position: Int) {
        holder.bind(getItem(position), saleItemsBySaleId[getItem(position).id].orEmpty())
    }

    inner class SaleViewHolder(private val binding: ItemSaleBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Sale, lines: List<SaleItemWithProduct>) {
            val context = binding.root.context
            val dateText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(item.date))
            binding.textSaleId.text = "Sale #${item.id}"
            binding.textSaleDate.text = dateText
            binding.textSaleTotal.text = context.getString(R.string.price_format, item.totalAmount)
            binding.textSalePayment.text = item.paymentMethod.orEmpty().ifBlank { "N/A" }.uppercase()

            val summary = if (lines.isEmpty()) {
                "Items unavailable"
            } else {
                val preview = lines.take(2).joinToString(" , ") {
                    "${it.product.name} x${it.saleItem.quantity}"
                }
                if (lines.size > 2) "$preview +${lines.size - 2} more" else preview
            }
            binding.textSaleItemsSummary.text = summary

            binding.root.setOnClickListener { onSaleClicked(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<Sale>() {
        override fun areItemsTheSame(oldItem: Sale, newItem: Sale): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Sale, newItem: Sale): Boolean = oldItem == newItem
    }
}
