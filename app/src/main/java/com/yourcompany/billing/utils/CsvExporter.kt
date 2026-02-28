package com.yourcompany.billing.utils

import android.content.Context
import com.opencsv.CSVWriter
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.domain.model.SaleReportRow
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {
    fun exportSalesToCsv(context: Context, sales: List<Sale>): File {
        val dir = File(context.getExternalFilesDir(null), "BillingExports")
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, "sales_${System.currentTimeMillis()}.csv")
        CSVWriter(FileWriter(file)).use { writer ->
            writer.writeNext(arrayOf("ID", "Date", "Total", "Payment"))
            sales.forEach { sale ->
                writer.writeNext(
                    arrayOf(
                        sale.id.toString(),
                        formatDate(sale.date),
                        "%.2f".format(Locale.getDefault(), sale.totalAmount),
                        sale.paymentMethod.orEmpty()
                    )
                )
            }
        }
        return file
    }

    fun exportDetailedSalesToCsv(context: Context, rows: List<SaleReportRow>): File {
        val dir = File(context.getExternalFilesDir(null), "BillingExports")
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, "sales_detailed_${System.currentTimeMillis()}.csv")
        CSVWriter(FileWriter(file)).use { writer ->
            writer.writeNext(
                arrayOf(
                    "Sale ID",
                    "Sale Date",
                    "Payment",
                    "Transaction Total",
                    "Sale Item ID",
                    "Product ID",
                    "Product Name",
                    "Category",
                    "Barcode",
                    "Quantity",
                    "Unit Price",
                    "Line Amount",
                    "Current Product Price",
                    "Current Product Stock",
                    "Image URI"
                )
            )
            rows.forEach { row ->
                writer.writeNext(
                    arrayOf(
                        row.saleId.toString(),
                        formatDate(row.saleDate),
                        row.paymentMethod,
                        "%.2f".format(Locale.getDefault(), row.transactionTotal),
                        row.saleItemId.toString(),
                        row.productId.toString(),
                        row.productName,
                        row.category,
                        row.barcode,
                        row.quantity.toString(),
                        "%.2f".format(Locale.getDefault(), row.unitPrice),
                        "%.2f".format(Locale.getDefault(), row.lineAmount),
                        "%.2f".format(Locale.getDefault(), row.currentProductPrice),
                        row.currentProductStock.toString(),
                        row.imageUri
                    )
                )
            }
        }
        return file
    }

    private fun formatDate(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(millis))
    }
}
