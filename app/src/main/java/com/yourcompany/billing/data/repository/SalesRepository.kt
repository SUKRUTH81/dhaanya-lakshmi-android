package com.yourcompany.billing.data.repository

import androidx.lifecycle.LiveData
import com.yourcompany.billing.data.local.dao.SaleDao
import com.yourcompany.billing.data.local.dao.SaleItemDao
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.relation.SaleItemWithProduct
import com.yourcompany.billing.domain.model.SaleReportRow

class SalesRepository(
    private val saleDao: SaleDao,
    private val saleItemDao: SaleItemDao
) {
    fun getAllSales(): LiveData<List<Sale>> = saleDao.getAllSales()

    suspend fun getSalesBetween(start: Long, end: Long): List<Sale> {
        return saleDao.getSalesBetween(start, end)
    }

    suspend fun getTotalSalesBetween(start: Long, end: Long): Double {
        return saleDao.getTotalSalesBetween(start, end) ?: 0.0
    }

    suspend fun getSaleItemsWithProduct(saleId: Int): List<SaleItemWithProduct> {
        return saleItemDao.getSaleItemsWithProduct(saleId)
    }

    suspend fun getDetailedReportRows(sales: List<Sale>): List<SaleReportRow> {
        val rows = mutableListOf<SaleReportRow>()
        sales.forEach { sale ->
            val items = saleItemDao.getSaleItemsWithProduct(sale.id)
            if (items.isEmpty()) {
                rows.add(
                    SaleReportRow(
                        saleId = sale.id,
                        saleDate = sale.date,
                        paymentMethod = sale.paymentMethod.orEmpty(),
                        transactionTotal = sale.totalAmount,
                        saleItemId = 0,
                        productId = 0,
                        productName = "",
                        category = "",
                        barcode = "",
                        quantity = 0,
                        unitPrice = 0.0,
                        lineAmount = 0.0,
                        currentProductPrice = 0.0,
                        currentProductStock = 0,
                        imageUri = ""
                    )
                )
            } else {
                items.forEach { item ->
                    rows.add(
                        SaleReportRow(
                            saleId = sale.id,
                            saleDate = sale.date,
                            paymentMethod = sale.paymentMethod.orEmpty(),
                            transactionTotal = sale.totalAmount,
                            saleItemId = item.saleItem.id,
                            productId = item.product.id,
                            productName = item.product.name,
                            category = item.product.category.orEmpty(),
                            barcode = item.product.barcode.orEmpty(),
                            quantity = item.saleItem.quantity,
                            unitPrice = item.saleItem.priceAtSale,
                            lineAmount = item.saleItem.quantity * item.saleItem.priceAtSale,
                            currentProductPrice = item.product.price,
                            currentProductStock = item.product.stock,
                            imageUri = item.product.imageUri.orEmpty()
                        )
                    )
                }
            }
        }
        return rows
    }
}
