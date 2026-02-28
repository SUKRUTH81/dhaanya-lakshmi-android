package com.yourcompany.billing.farmer.util

import android.content.Context
import com.yourcompany.billing.R
import java.text.NumberFormat
import java.util.Locale

object Formatters {
    fun currency(value: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        formatter.maximumFractionDigits = 2
        return formatter.format(value)
    }

    fun netLabel(context: Context, net: Double): String {
        val state = if (net >= 0) context.getString(R.string.profit) else context.getString(R.string.loss)
        return "${currency(kotlin.math.abs(net))} $state"
    }

    fun percent(value: Double): String = String.format(Locale.US, "%.2f%%", value)
}

