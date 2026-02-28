package com.yourcompany.billing.presentation.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import com.yourcompany.billing.data.local.entity.Product
import com.yourcompany.billing.domain.model.CartItem

class CartViewModel : ViewModel() {
    private val _cartItems = MutableLiveData<List<CartItem>>(emptyList())
    val cartItems: LiveData<List<CartItem>> = _cartItems

    val total: LiveData<Double> = _cartItems.map { items ->
        items.sumOf { it.product.price * it.quantity }
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        if (quantity <= 0) return
        val mutable = _cartItems.value.orEmpty().toMutableList()
        val index = mutable.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            val current = mutable[index]
            mutable[index] = current.copy(quantity = current.quantity + quantity)
        } else {
            mutable.add(CartItem(product, quantity))
        }
        _cartItems.value = mutable
    }

    fun removeFromCart(product: Product) {
        _cartItems.value = _cartItems.value.orEmpty().filterNot { it.product.id == product.id }
    }

    fun updateQuantity(product: Product, quantity: Int) {
        val mutable = _cartItems.value.orEmpty().toMutableList()
        val index = mutable.indexOfFirst { it.product.id == product.id }
        if (index == -1) return
        if (quantity <= 0) {
            mutable.removeAt(index)
        } else {
            mutable[index] = mutable[index].copy(quantity = quantity)
        }
        _cartItems.value = mutable
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }
}
