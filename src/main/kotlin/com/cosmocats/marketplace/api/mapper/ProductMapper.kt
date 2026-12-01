package com.cosmocats.marketplace.api.mapper

import com.cosmocats.marketplace.api.dto.CategoryResponse
import com.cosmocats.marketplace.api.dto.ProductCreateRequest
import com.cosmocats.marketplace.api.dto.ProductResponse
import com.cosmocats.marketplace.persistence.entity.CategoryEntity
import com.cosmocats.marketplace.persistence.entity.ProductEntity

class ProductMapper {
    fun toDto(entity: ProductEntity): ProductResponse = ProductResponse(
        id = entity.publicId,
        name = entity.name,
        description = entity.description,
        price = entity.price,
        category = toCategoryDto(entity.category),
        stock = entity.stock,
        createdAt = entity.createdAt
    )

    fun toCategoryDto(entity: CategoryEntity): CategoryResponse = CategoryResponse(
        id = entity.publicId,
        name = entity.name,
        code = entity.code
    )

    fun toEntity(dto: ProductCreateRequest, category: CategoryEntity): ProductEntity = ProductEntity(
        name = dto.name,
        description = dto.description,
        price = dto.price,
        category = category,
        stock = dto.stock
    )
}
