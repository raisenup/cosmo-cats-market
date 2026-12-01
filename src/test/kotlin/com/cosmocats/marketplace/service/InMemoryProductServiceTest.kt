package com.cosmocats.marketplace.service

import com.cosmocats.marketplace.api.dto.ProductCreateRequest
import com.cosmocats.marketplace.api.dto.ProductUpdateRequest
import com.cosmocats.marketplace.api.mapper.ProductMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.UUID

class InMemoryProductServiceTest {
    private val service = InMemoryProductService(ProductMapper())
    private val yarnCategory = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val treatsCategory = UUID.fromString("00000000-0000-0000-0000-000000000002")

    @Test
    fun `create stores and returns new product`() {
        val response = service.create(createRequest())

        assertEquals("Galaxy cat collar", response.name)
        assertEquals(yarnCategory, response.category.id)
        assertEquals(response, service.getById(response.id))
    }

    @Test
    fun `create throws when category does not exist`() {
        assertThrows(NoSuchElementException::class.java) {
            service.create(createRequest(categoryId = UUID.randomUUID()))
        }
    }

    @Test
    fun `getById returns stored product`() {
        val created = service.create(createRequest())

        assertEquals(created, service.getById(created.id))
    }

    @Test
    fun `getById throws ProductNotFoundException for unknown product`() {
        assertThrows(ProductNotFoundException::class.java) {
            service.getById(UUID.randomUUID())
        }
    }

    @Test
    fun `getAll returns requested page slice and metadata`() {
        val firstPage = service.getAll(page = 0, size = 1)

        assertEquals(1, firstPage.content.size)
        assertEquals(0, firstPage.page)
        assertEquals(1, firstPage.size)
        assertEquals(2, firstPage.totalElements)
        assertEquals(2, firstPage.totalPages)
    }

    @Test
    fun `getAll returns empty page when requested page exceeds total`() {
        val emptyPage = service.getAll(page = 5, size = 10)

        assertTrue(emptyPage.content.isEmpty())
        assertEquals(2, emptyPage.totalElements)
        assertEquals(1, emptyPage.totalPages)
    }

    @Test
    fun `getAll orders products deterministically by createdAt then id`() {
        val all = service.getAll(page = 0, size = 10).content
        val expected = all.sortedWith(compareBy({ it.createdAt }, { it.id }))

        assertEquals(expected, all)
    }

    @Test
    fun `getAll throws InvalidPaginationException when page is negative`() {
        assertThrows(InvalidPaginationException::class.java) {
            service.getAll(page = -1, size = 1)
        }
    }

    @Test
    fun `getAll throws InvalidPaginationException when size is non-positive`() {
        assertThrows(InvalidPaginationException::class.java) {
            service.getAll(page = 0, size = 0)
        }
    }

    @Test
    fun `update modifies all mutable product fields`() {
        val product = service.create(createRequest())
        val request = ProductUpdateRequest(
            name = "Comet cat collar",
            description = "A durable collar made for comet chasers.",
            price = BigDecimal("19.99"),
            categoryId = treatsCategory,
            stock = 7
        )

        val updated = service.update(product.id, request)

        assertEquals(request.name, updated.name)
        assertEquals(request.description, updated.description)
        assertEquals(request.price, updated.price)
        assertEquals(request.categoryId, updated.category.id)
        assertEquals(request.stock, updated.stock)
    }

    @Test
    fun `update throws ProductNotFoundException for unknown product`() {
        val request = ProductUpdateRequest(
            name = "Comet cat collar",
            description = "A durable collar made for comet chasers.",
            price = BigDecimal("19.99"),
            categoryId = treatsCategory,
            stock = 7
        )

        assertThrows(ProductNotFoundException::class.java) {
            service.update(UUID.randomUUID(), request)
        }
    }

    @Test
    fun `update throws when category does not exist`() {
        val product = service.create(createRequest())
        val request = ProductUpdateRequest(
            name = "Comet cat collar",
            description = "A durable collar made for comet chasers.",
            price = BigDecimal("19.99"),
            categoryId = UUID.randomUUID(),
            stock = 7
        )

        assertThrows(NoSuchElementException::class.java) {
            service.update(product.id, request)
        }
    }

    @Test
    fun `delete removes existing product`() {
        val product = service.create(createRequest())

        service.delete(product.id)

        assertThrows(ProductNotFoundException::class.java) {
            service.getById(product.id)
        }
    }

    @Test
    fun `delete throws ProductNotFoundException for unknown product`() {
        assertThrows(ProductNotFoundException::class.java) {
            service.delete(UUID.randomUUID())
        }
    }

    private fun createRequest(categoryId: UUID = yarnCategory) = ProductCreateRequest(
        name = "Galaxy cat collar",
        description = "A durable collar for intergalactic cats.",
        price = BigDecimal("14.50"),
        categoryId = categoryId,
        stock = 12
    )
}
