package com.yourcompany.billing.farmer.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "income",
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
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "crop_id")
    val cropId: Long,
    val amount: Double,
    val date: Long,
    val source: String,
    val note: String = "",
    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,
    @ColumnInfo(name = "last_synced_at")
    val lastSyncedAt: Long? = null
)

