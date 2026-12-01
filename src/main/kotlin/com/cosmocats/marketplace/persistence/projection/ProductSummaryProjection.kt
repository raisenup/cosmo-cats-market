package com.cosmocats.marketplace.persistence.projection

import java.math.BigDecimal
import java.util.UUID

interface ProductSummaryProjection {
    val id: UUID
    val name: String
    val price: BigDecimal
    val categoryName: String
}
