package com.yourcompany.billing.domain.model

import com.yourcompany.billing.data.local.entity.Product

data class CartItem(
    val product: Product,
    val quantity: Int
)
