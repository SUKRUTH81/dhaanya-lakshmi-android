package com.yourcompany.billing.data.repository

import androidx.room.withTransaction
import com.yourcompany.billing.data.local.BillingDatabase
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.entity.SaleItem
import com.yourcompany.billing.domain.model.CartItem
import com.yourcompany.billing.domain.model.SaleCompletionResult

class BillingRepository(private val database: BillingDatabase) {

    suspend fun completeSale(
        cartItems: List<CartItem>,
        paymentMethod: String
    ): SaleCompletionResult {
        require(cartItems.isNotEmpty()) { "Cart must contain at least one item" }

        val totalAmount = cartItems.sumOf { it.product.price * it.quantity }
        val saleId = database.withTransaction {
            cartItems.forEach { item ->
                require(item.quantity > 0) { "Quantity must be positive" }
                require(item.product.stock >= item.quantity) {
                    "Insufficient stock for ${item.product.name}"
                }
            }

            val sale = Sale(
                totalAmount = totalAmount,
                date = System.currentTimeMillis(),
                paymentMethod = paymentMethod
            )
            val insertedSaleId = database.saleDao().insert(sale)

            val saleItems = cartItems.map { item ->
                SaleItem(
                    saleId = insertedSaleId.toInt(),
                    productId = item.product.id,
                    quantity = item.quantity,
                    priceAtSale = item.product.price
                )
            }
            database.saleItemDao().insertAll(saleItems)

            cartItems.forEach { item ->
                val newStock = item.product.stock - item.quantity
                database.productDao().updateStock(item.product.id, newStock)
            }

            insertedSaleId
        }

        return SaleCompletionResult(
            saleId = saleId,
            totalAmount = totalAmount
        )
    }
}
