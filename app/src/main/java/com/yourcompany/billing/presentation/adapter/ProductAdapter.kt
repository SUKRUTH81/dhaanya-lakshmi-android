package com.yourcompany.billing.presentation.adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.billing.R
import com.yourcompany.billing.data.local.entity.Product
import com.yourcompany.billing.databinding.ItemProductBinding

class ProductAdapter(
    private val onAddClicked: (Product) -> Unit,
    private val onEditClicked: (Product) -> Unit
) : ListAdapter<Product, ProductAdapter.ProductViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ProductViewHolder(
        private val binding: ItemProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product) {
            val context = binding.root.context
            binding.textProductName.text = product.name
            binding.textProductMeta.text = product.category?.takeIf { it.isNotBlank() } ?: "General"
            binding.textProductPrice.text = context.getString(R.string.price_format, product.price)
            binding.textProductStock.text = context.getString(R.string.stock_format, product.stock)

            val fallback = product.name.ifBlank { context.getString(R.string.no_photo_selected) }.take(24)
            binding.textImageFallback.text = context.getString(R.string.product_image_fallback, fallback)

            val uriText = product.imageUri
            if (uriText.isNullOrBlank()) {
                binding.imageProduct.visibility = View.GONE
                binding.textImageFallback.visibility = View.VISIBLE
            } else {
                runCatching {
                    binding.imageProduct.setImageURI(Uri.parse(uriText))
                }.onSuccess {
                    binding.imageProduct.visibility = View.VISIBLE
                    binding.textImageFallback.visibility = View.GONE
                }.onFailure {
                    binding.imageProduct.visibility = View.GONE
                    binding.textImageFallback.visibility = View.VISIBLE
                }
            }

            binding.buttonAddToCart.isEnabled = product.stock > 0
            binding.buttonAddToCart.setOnClickListener { onAddClicked(product) }
            binding.root.setOnLongClickListener {
                onEditClicked(product)
                true
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<Product>() {
        override fun areItemsTheSame(oldItem: Product, newItem: Product): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Product, newItem: Product): Boolean = oldItem == newItem
    }
}
