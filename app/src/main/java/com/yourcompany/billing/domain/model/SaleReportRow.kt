package com.yourcompany.billing.domain.model

data class SaleReportRow(
    val saleId: Int,
    val saleDate: Long,
    val paymentMethod: String,
    val transactionTotal: Double,
    val saleItemId: Int,
    val productId: Int,
    val productName: String,
    val category: String,
    val barcode: String,
    val quantity: Int,
    val unitPrice: Double,
    val lineAmount: Double,
    val currentProductPrice: Double,
    val currentProductStock: Int,
    val imageUri: String
)
