package com.yourcompany.billing.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.entity.SaleItem

data class SaleWithItems(
    @Embedded val sale: Sale,
    @Relation(
        parentColumn = "id",
        entityColumn = "saleId"
    )
    val items: List<SaleItem>
)
