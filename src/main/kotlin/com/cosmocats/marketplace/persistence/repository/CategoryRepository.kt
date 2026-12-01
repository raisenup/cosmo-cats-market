package com.cosmocats.marketplace.persistence.repository

import com.cosmocats.marketplace.persistence.entity.CategoryEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CategoryRepository : JpaRepository<CategoryEntity, Long> {
    fun findByPublicId(publicId: UUID): CategoryEntity?
    fun findByCode(code: String): CategoryEntity?
    fun existsByCode(code: String): Boolean
}
