package com.cosmocats.marketplace.api.mapper

import com.cosmocats.marketplace.api.dto.ProductCreateRequest
import com.cosmocats.marketplace.persistence.entity.CategoryEntity
import com.cosmocats.marketplace.persistence.entity.ProductEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class ProductMapperTest {
    private val mapper = ProductMapper()
    private val category = CategoryEntity(
        name = "Cosmic yarns",
        code = "YARN",
        publicId = UUID.fromString("00000000-0000-0000-0000-000000000001"),
        id = 1L
    )

    @Test
    fun `toDto maps all product and category fields`() {
        val publicId = UUID.randomUUID()
        val createdAt = Instant.parse("2026-10-10T12:00:00Z")
        val product = ProductEntity(
            name = "Anti-gravity star yarn",
            description = "A weightless yarn spun from stellar silk.",
            price = BigDecimal("42.50"),
            category = category,
            stock = 18,
            publicId = publicId,
            createdAt = createdAt,
            id = 10L
        )

        val dto = mapper.toDto(product)

        assertEquals(publicId, dto.id)
        assertEquals("Anti-gravity star yarn", dto.name)
        assertEquals("A weightless yarn spun from stellar silk.", dto.description)
        assertEquals(BigDecimal("42.50"), dto.price)
        assertEquals(category.publicId, dto.category.id)
        assertEquals(category.name, dto.category.name)
        assertEquals(category.code, dto.category.code)
        assertEquals(18, dto.stock)
        assertEquals(createdAt, dto.createdAt)
    }

    @Test
    fun `toEntity maps request and category and populates generated metadata`() {
        val request = ProductCreateRequest(
            name = "Nebula catnip pillow",
            description = "Plush nebula pillow infused with lunar catnip.",
            price = BigDecimal("24.99"),
            categoryId = category.publicId,
            stock = 9
        )

        val entity = mapper.toEntity(request, category)

        assertNotNull(entity.publicId)
        assertNotNull(entity.createdAt)
        assertEquals(request.name, entity.name)
        assertEquals(request.description, entity.description)
        assertEquals(request.price, entity.price)
        assertEquals(category, entity.category)
        assertEquals(request.stock, entity.stock)
    }
}
