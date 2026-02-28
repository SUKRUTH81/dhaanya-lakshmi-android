package com.yourcompany.billing.farmer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.yourcompany.billing.farmer.data.local.dao.FarmerDao
import com.yourcompany.billing.farmer.data.local.entity.CropEntity
import com.yourcompany.billing.farmer.data.local.entity.FarmerEntity
import com.yourcompany.billing.farmer.data.local.entity.IncomeEntity
import com.yourcompany.billing.farmer.data.local.entity.InvestmentEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanPaymentEntity
import com.yourcompany.billing.farmer.data.local.entity.MasterCategoryEntity

@Database(
    entities = [
        FarmerEntity::class,
        CropEntity::class,
        InvestmentEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        IncomeEntity::class,
        MasterCategoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FarmerDatabase : RoomDatabase() {
    abstract fun farmerDao(): FarmerDao

    companion object {
        @Volatile
        private var INSTANCE: FarmerDatabase? = null

        fun getInstance(context: Context): FarmerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FarmerDatabase::class.java,
                    "dhaanya_lakshmi.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

