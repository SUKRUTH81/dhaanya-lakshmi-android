package com.yourcompany.billing.presentation.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.ItemCartBinding
import com.yourcompany.billing.domain.model.CartItem

class CartAdapter(
    private val onIncrease: (CartItem) -> Unit,
    private val onDecrease: (CartItem) -> Unit,
    private val onRemove: (CartItem) -> Unit
) : ListAdapter<CartItem, CartAdapter.CartViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CartViewHolder(private val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CartItem) {
            val context = binding.root.context
            val amount = item.product.price * item.quantity
            val qty = context.getString(R.string.qty_format, item.quantity)
            val lineTotal = context.getString(R.string.price_format, amount)
            binding.textCartName.text = item.product.name
            binding.textCartMeta.text = "$qty  |  $lineTotal"
            binding.buttonIncrease.setOnClickListener { onIncrease(item) }
            binding.buttonDecrease.setOnClickListener { onDecrease(item) }
            binding.buttonRemove.setOnClickListener { onRemove(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem.product.id == newItem.product.id
        }

        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem == newItem
        }
    }
}
