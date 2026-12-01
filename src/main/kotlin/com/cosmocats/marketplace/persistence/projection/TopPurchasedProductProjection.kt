package com.cosmocats.marketplace.persistence.projection

import java.util.UUID

interface TopPurchasedProductProjection {
    val productId: UUID
    val productName: String
    val categoryName: String
    val totalQuantitySold: Long
    val orderCount: Long
}
