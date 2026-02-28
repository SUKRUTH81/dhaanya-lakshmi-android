package com.yourcompany.billing.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.relation.SaleWithItems

@Dao
interface SaleDao {
    @Insert
    suspend fun insert(sale: Sale): Long

    @Query("SELECT * FROM sales ORDER BY date DESC")
    fun getAllSales(): LiveData<List<Sale>>

    @Query("SELECT * FROM sales WHERE date BETWEEN :start AND :end ORDER BY date DESC")
    suspend fun getSalesBetween(start: Long, end: Long): List<Sale>

    @Query("SELECT SUM(totalAmount) FROM sales WHERE date BETWEEN :start AND :end")
    suspend fun getTotalSalesBetween(start: Long, end: Long): Double?

    @Transaction
    @Query("SELECT * FROM sales WHERE id = :saleId")
    suspend fun getSaleWithItems(saleId: Int): SaleWithItems?
}
