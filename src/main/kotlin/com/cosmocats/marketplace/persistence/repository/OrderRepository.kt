package com.cosmocats.marketplace.persistence.repository

import com.cosmocats.marketplace.persistence.entity.OrderEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface OrderRepository : JpaRepository<OrderEntity, Long>, OrderNaturalIdRepository {
    @EntityGraph(attributePaths = ["customer", "items", "items.product"])
    fun findAllByOrderByCreatedAtDescIdDesc(): List<OrderEntity>
}
