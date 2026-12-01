package com.cosmocats.marketplace.persistence.repository

import com.cosmocats.marketplace.persistence.entity.OrderEntity
import jakarta.persistence.EntityManager
import org.hibernate.KeyType
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
@Transactional(readOnly = true)
class OrderNaturalIdRepositoryImpl(
    private val entityManager: EntityManager
) : OrderNaturalIdRepository {
    override fun findByNaturalId(orderNumber: String): OrderEntity? =
        entityManager.find(OrderEntity::class.java, orderNumber, KeyType.NATURAL)
}
