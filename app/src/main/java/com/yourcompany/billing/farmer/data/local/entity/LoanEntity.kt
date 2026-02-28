package com.yourcompany.billing.farmer.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "loans",
    foreignKeys = [
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["crop_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("crop_id")]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "crop_id")
    val cropId: Long,
    val source: String,
    val principal: Double,
    @ColumnInfo(name = "interest_rate")
    val interestRate: Double,
    @ColumnInfo(name = "date_taken")
    val dateTaken: Long,
    @ColumnInfo(name = "remaining_principal")
    val remainingPrincipal: Double,
    @ColumnInfo(name = "is_closed")
    val isClosed: Boolean = false,
    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,
    @ColumnInfo(name = "last_synced_at")
    val lastSyncedAt: Long? = null,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

