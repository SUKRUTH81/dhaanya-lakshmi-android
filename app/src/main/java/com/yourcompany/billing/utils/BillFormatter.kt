package com.yourcompany.billing.utils

import com.yourcompany.billing.domain.model.CartItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BillFormatter {
    private const val LINE_WIDTH = 32

    fun buildBillText(
        shopName: String,
        saleId: Long,
        items: List<CartItem>,
        total: Double,
        dateMillis: Long
    ): String {
        val dateText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(dateMillis))
        return buildString {
            appendLine(center(shopName, LINE_WIDTH))
            appendLine("=".repeat(LINE_WIDTH))
            appendLine("Bill #: $saleId")
            appendLine("Date: $dateText")
            appendLine("-".repeat(LINE_WIDTH))
            appendLine(String.format(Locale.getDefault(), "%-16s %4s %8s", "Item", "Qty", "Amount"))
            items.forEach { item ->
                val amount = item.product.price * item.quantity
                appendLine(
                    String.format(
                        Locale.getDefault(),
                        "%-16s %4d %8.2f",
                        item.product.name.take(16),
                        item.quantity,
                        amount
                    )
                )
            }
            appendLine("-".repeat(LINE_WIDTH))
            appendLine(String.format(Locale.getDefault(), "%-16s %4s %8.2f", "TOTAL", "", total))
            appendLine("=".repeat(LINE_WIDTH))
            appendLine("Thank you, visit again!")
        }
    }

    private fun center(text: String, width: Int): String {
        if (text.length >= width) return text.take(width)
        val leftPadding = (width - text.length) / 2
        return " ".repeat(leftPadding) + text
    }
}
