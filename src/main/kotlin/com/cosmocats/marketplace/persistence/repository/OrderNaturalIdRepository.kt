package com.cosmocats.marketplace.persistence.repository

import com.cosmocats.marketplace.persistence.entity.OrderEntity

interface OrderNaturalIdRepository {
    fun findByNaturalId(orderNumber: String): OrderEntity?
}
