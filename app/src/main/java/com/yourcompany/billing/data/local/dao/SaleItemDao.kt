package com.yourcompany.billing.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.yourcompany.billing.data.local.entity.SaleItem
import com.yourcompany.billing.data.local.relation.SaleItemWithProduct

@Dao
interface SaleItemDao {
    @Insert
    suspend fun insert(saleItem: SaleItem)

    @Insert
    suspend fun insertAll(saleItems: List<SaleItem>)

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getItemsForSale(saleId: Int): List<SaleItem>

    @Transaction
    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getSaleItemsWithProduct(saleId: Int): List<SaleItemWithProduct>
}
