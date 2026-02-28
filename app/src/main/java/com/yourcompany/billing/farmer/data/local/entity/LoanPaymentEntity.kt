package com.yourcompany.billing.farmer.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "loan_payments",
    foreignKeys = [
        ForeignKey(
            entity = LoanEntity::class,
            parentColumns = ["id"],
            childColumns = ["loan_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("loan_id")]
)
data class LoanPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "loan_id")
    val loanId: Long,
    val amount: Double,
    @ColumnInfo(name = "payment_date")
    val paymentDate: Long,
    @ColumnInfo(name = "income_source")
    val incomeSource: String,
    val note: String = "",
    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,
    @ColumnInfo(name = "last_synced_at")
    val lastSyncedAt: Long? = null
)

