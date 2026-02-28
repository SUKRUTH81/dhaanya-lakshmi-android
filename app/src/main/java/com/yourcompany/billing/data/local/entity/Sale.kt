package com.yourcompany.billing.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sales")
data class Sale(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val totalAmount: Double,
    val date: Long,
    val paymentMethod: String? = null
)
