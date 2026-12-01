package com.cosmocats.marketplace.persistence.repository

import com.cosmocats.marketplace.persistence.entity.OrderItemEntity
import com.cosmocats.marketplace.persistence.entity.OrderStatus
import com.cosmocats.marketplace.persistence.projection.TopPurchasedProductProjection
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface OrderItemRepository : JpaRepository<OrderItemEntity, Long> {
    @Query(
        """
        SELECT p.publicId AS productId,
               p.name AS productName,
               c.name AS categoryName,
               SUM(oi.quantity) AS totalQuantitySold,
               COUNT(DISTINCT o.id) AS orderCount
        FROM OrderItemEntity oi
        JOIN oi.product p
        JOIN p.category c
        JOIN oi.order o
        WHERE o.status IN :statuses
        GROUP BY p.publicId, p.name, c.name
        ORDER BY SUM(oi.quantity) DESC, p.name ASC
        """
    )
    fun findTopPurchasedProducts(
        @Param("statuses") statuses: Collection<OrderStatus>,
        pageable: Pageable
    ): List<TopPurchasedProductProjection>
}
