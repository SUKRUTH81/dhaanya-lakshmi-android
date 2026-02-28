package com.yourcompany.billing.farmer.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "masters")
data class MasterCategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "category_name")
    val categoryName: String,
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean = false
)

