package com.cosmocats.marketplace.persistence.repository

import com.cosmocats.marketplace.persistence.entity.ProductEntity
import com.cosmocats.marketplace.persistence.projection.ProductSummaryProjection
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ProductRepository : JpaRepository<ProductEntity, Long> {
    @EntityGraph(attributePaths = ["category"])
    fun findByPublicId(publicId: UUID): ProductEntity?

    @EntityGraph(attributePaths = ["category"])
    override fun findAll(pageable: Pageable): Page<ProductEntity>

    @Query(
        """
        SELECT p.publicId AS id,
               p.name AS name,
               p.price AS price,
               c.name AS categoryName
        FROM ProductEntity p
        JOIN p.category c
        WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
        ORDER BY p.name ASC, p.publicId ASC
        """
    )
    fun searchSummaryByName(@Param("query") query: String): List<ProductSummaryProjection>
}
