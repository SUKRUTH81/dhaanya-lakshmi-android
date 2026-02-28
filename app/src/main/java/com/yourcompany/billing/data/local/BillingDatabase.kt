package com.yourcompany.billing.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.yourcompany.billing.data.local.dao.CustomerDao
import com.yourcompany.billing.data.local.dao.ProductDao
import com.yourcompany.billing.data.local.dao.SaleDao
import com.yourcompany.billing.data.local.dao.SaleItemDao
import com.yourcompany.billing.data.local.entity.Customer
import com.yourcompany.billing.data.local.entity.Product
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.entity.SaleItem

@Database(
    entities = [Product::class, Sale::class, SaleItem::class, Customer::class],
    version = 2,
    exportSchema = false
)
abstract class BillingDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun saleDao(): SaleDao
    abstract fun saleItemDao(): SaleItemDao
    abstract fun customerDao(): CustomerDao

    companion object {
        private const val DATABASE_NAME = "billing_db"

        @Volatile
        private var INSTANCE: BillingDatabase? = null

        fun getInstance(context: Context): BillingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BillingDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun destroyInstance() {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}
