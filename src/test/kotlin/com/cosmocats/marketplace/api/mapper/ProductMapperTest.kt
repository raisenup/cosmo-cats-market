package com.cosmocats.marketplace.api.mapper

import com.cosmocats.marketplace.api.dto.ProductCreateRequest
import com.cosmocats.marketplace.domain.model.Category
import com.cosmocats.marketplace.domain.model.Product
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class ProductMapperTest {
    private val mapper = ProductMapper()
    private val category = Category(
        id = UUID.fromString("00000000-0000-0000-0000-000000000001"),
        name = "Cosmic yarns",
        code = "YARN"
    )

    @Test
    fun `toDto maps all product and category fields`() {
        val id = UUID.randomUUID()
        val createdAt = Instant.parse("2026-10-10T12:00:00Z")
        val product = Product(
            id = id,
            name = "Anti-gravity star yarn",
            description = "A weightless yarn spun from stellar silk.",
            price = BigDecimal("42.50"),
            category = category,
            stock = 18,
            createdAt = createdAt
        )

        val dto = mapper.toDto(product)

        assertEquals(id, dto.id)
        assertEquals("Anti-gravity star yarn", dto.name)
        assertEquals("A weightless yarn spun from stellar silk.", dto.description)
        assertEquals(BigDecimal("42.50"), dto.price)
        assertEquals(category.id, dto.category.id)
        assertEquals(category.name, dto.category.name)
        assertEquals(category.code, dto.category.code)
        assertEquals(18, dto.stock)
        assertEquals(createdAt, dto.createdAt)
    }

    @Test
    fun `toDomain maps request and category and populates generated metadata`() {
        val request = ProductCreateRequest(
            name = "Nebula catnip pillow",
            description = "Plush nebula pillow infused with lunar catnip.",
            price = BigDecimal("24.99"),
            categoryId = category.id,
            stock = 9
        )

        val domain = mapper.toDomain(request, category)

        assertNotNull(domain.id)
        assertNotNull(domain.createdAt)
        assertEquals(request.name, domain.name)
        assertEquals(request.description, domain.description)
        assertEquals(request.price, domain.price)
        assertEquals(category, domain.category)
        assertEquals(request.stock, domain.stock)
    }
}
