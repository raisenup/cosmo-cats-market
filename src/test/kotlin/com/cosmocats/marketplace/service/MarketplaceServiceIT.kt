package com.cosmocats.marketplace.service

import com.cosmocats.marketplace.TestcontainersConfiguration
import com.cosmocats.marketplace.api.dto.CategoryRequest
import com.cosmocats.marketplace.api.dto.OrderCreateRequest
import com.cosmocats.marketplace.api.dto.OrderItemRequest
import com.cosmocats.marketplace.api.dto.ProductCreateRequest
import com.cosmocats.marketplace.api.dto.ProductUpdateRequest
import com.cosmocats.marketplace.api.mapper.ProductMapperConfiguration
import com.cosmocats.marketplace.persistence.entity.OrderStatus
import com.cosmocats.marketplace.persistence.repository.OrderRepository
import com.cosmocats.marketplace.persistence.repository.ProductRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(
    TestcontainersConfiguration::class,
    ProductMapperConfiguration::class,
    JpaProductService::class,
    CategoryService::class,
    OrderService::class
)
class MarketplaceServiceIT {
    @Autowired
    private lateinit var productService: ProductService

    @Autowired
    private lateinit var categoryService: CategoryService

    @Autowired
    private lateinit var orderService: OrderService

    @Autowired
    private lateinit var productRepository: ProductRepository

    @Autowired
    private lateinit var orderRepository: OrderRepository

    private val yarnCategoryId = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val treatsCategoryId = UUID.fromString("00000000-0000-0000-0000-000000000002")

    @Test
    fun `categoryService creates and retrieves a category`() {
        val created = categoryService.create(CategoryRequest(name = "Cosmo beds", code = "BED"))

        assertEquals(created, categoryService.getById(created.id))
        assertTrue(categoryService.getAll().any { it.id == created.id })
    }

    @Test
    fun `categoryService rejects duplicate category code on create`() {
        assertThrows(DuplicateResourceException::class.java) {
            categoryService.create(CategoryRequest(name = "Duplicate yarn", code = "YARN"))
        }
    }

    @Test
    fun `categoryService updates category name and code`() {
        val created = categoryService.create(CategoryRequest(name = "Cosmo beds", code = "BED"))

        val updated = categoryService.update(created.id, CategoryRequest(name = "Star beds", code = "STAR_BED"))

        assertEquals("Star beds", updated.name)
        assertEquals("STAR_BED", updated.code)
    }

    @Test
    fun `categoryService rejects duplicate code on update`() {
        val created = categoryService.create(CategoryRequest(name = "Cosmo beds", code = "BED"))

        assertThrows(DuplicateResourceException::class.java) {
            categoryService.update(created.id, CategoryRequest(name = "Conflict", code = "YARN"))
        }
    }

    @Test
    fun `categoryService deletes an existing category`() {
        val created = categoryService.create(CategoryRequest(name = "Cosmo beds", code = "BED"))

        categoryService.delete(created.id)

        assertThrows(CategoryNotFoundException::class.java) { categoryService.getById(created.id) }
    }

    @Test
    fun `productService creates and retrieves a product`() {
        val created = productService.create(createProductRequest("Galaxy collar"))

        assertEquals(created.id, productService.getById(created.id).id)
        assertEquals("Galaxy collar", productService.getById(created.id).name)
    }

    @Test
    fun `productService rejects unknown category on create`() {
        assertThrows(CategoryNotFoundException::class.java) {
            productService.create(createProductRequest("Star hat", categoryId = UUID.randomUUID()))
        }
    }

    @Test
    fun `productService returns paginated products`() {
        productService.create(createProductRequest("Galaxy collar"))
        productService.create(createProductRequest("Comet bowl", categoryId = treatsCategoryId))

        val page = productService.getAll(page = 0, size = 1)

        assertEquals(1, page.content.size)
        assertEquals(2, page.totalElements)
        assertEquals(2, page.totalPages)
    }

    @Test
    fun `productService rejects negative page number`() {
        assertThrows(InvalidPaginationException::class.java) { productService.getAll(-1, 5) }
    }

    @Test
    fun `productService rejects non-positive page size`() {
        assertThrows(InvalidPaginationException::class.java) { productService.getAll(0, 0) }
    }

    @Test
    fun `productService searches product summaries via JPQL projection`() {
        productService.create(createProductRequest("Galaxy collar"))
        productService.create(createProductRequest("Comet bowl", categoryId = treatsCategoryId))

        val results = productService.searchByName("galaxy")

        assertEquals(1, results.size)
        assertEquals("Galaxy collar", results[0].name)
        assertEquals("Cosmic yarns", results[0].categoryName)
    }

    @Test
    fun `productService updates mutable product fields`() {
        val created = productService.create(createProductRequest("Galaxy collar"))

        val updated = productService.update(
            created.id,
            ProductUpdateRequest("Orbit collar", "Updated orbit collar.", BigDecimal("16.00"), treatsCategoryId, 20)
        )

        assertEquals("Orbit collar", updated.name)
        assertEquals(treatsCategoryId, updated.category.id)
        assertEquals(20, updated.stock)
    }

    @Test
    fun `productService deletes an existing product`() {
        val created = productService.create(createProductRequest("Comet bowl"))

        productService.delete(created.id)

        assertThrows(ProductNotFoundException::class.java) { productService.getById(created.id) }
    }

    @Test
    fun `orderService creates order, decrements stock, and looks it up by Natural ID`() {
        val yarn = productService.create(createProductRequest("Star yarn pack", stock = 15))

        val created = orderService.create(
            OrderCreateRequest(
                orderNumber = "ORD-SVC-001",
                customerEmail = "luna@cosmocats.space",
                customerName = "Luna Cat",
                items = listOf(OrderItemRequest(yarn.id, 4))
            )
        )

        assertEquals("ORD-SVC-001", created.orderNumber)
        assertEquals(OrderStatus.NEW, created.status)
        assertEquals(11, productService.getById(yarn.id).stock)
        assertEquals("ORD-SVC-001", orderService.getByOrderNumber("ORD-SVC-001").orderNumber)
        assertTrue(orderService.getAll().any { it.orderNumber == "ORD-SVC-001" })
    }

    @Test
    fun `orderService merges duplicate product lines within the same order`() {
        val yarn = productService.create(createProductRequest("Star yarn merge", stock = 10))

        val created = orderService.create(
            OrderCreateRequest(
                orderNumber = "ORD-MERGE-001",
                customerEmail = "merge@cosmocats.space",
                customerName = "Merge Cat",
                items = listOf(
                    OrderItemRequest(yarn.id, 2),
                    OrderItemRequest(yarn.id, 3)
                )
            )
        )

        assertEquals(1, created.items.size)
        assertEquals(5, created.items[0].quantity)
        assertEquals(5, productService.getById(yarn.id).stock)
    }

    @Test
    fun `orderService generates orderNumber when omitted`() {
        val yarn = productService.create(createProductRequest("Star yarn auto", stock = 5))

        val created = orderService.create(
            OrderCreateRequest(
                orderNumber = null,
                customerEmail = "auto@cosmocats.space",
                customerName = "Auto Cat",
                items = listOf(OrderItemRequest(yarn.id, 1))
            )
        )

        assertTrue(created.orderNumber.startsWith("ORD-"))
    }

    @Test
    fun `orderService rejects duplicate orderNumber`() {
        val yarn = productService.create(createProductRequest("Star yarn dup", stock = 10))
        val request = OrderCreateRequest(
            orderNumber = "ORD-DUP-001",
            customerEmail = "dup@cosmocats.space",
            customerName = "Dup Cat",
            items = listOf(OrderItemRequest(yarn.id, 1))
        )
        orderService.create(request)

        assertThrows(DuplicateResourceException::class.java) { orderService.create(request) }
    }

    @Test
    fun `orderService rejects unknown product in order items`() {
        assertThrows(ProductNotFoundException::class.java) {
            orderService.create(
                OrderCreateRequest(
                    orderNumber = "ORD-MISS-001",
                    customerEmail = "miss@cosmocats.space",
                    customerName = "Miss Cat",
                    items = listOf(OrderItemRequest(UUID.randomUUID(), 1))
                )
            )
        }
    }

    @Test
    fun `orderService updates order status via Natural ID`() {
        val yarn = productService.create(createProductRequest("Star yarn status", stock = 10))
        orderService.create(
            OrderCreateRequest(
                orderNumber = "ORD-STAT-001",
                customerEmail = "status@cosmocats.space",
                customerName = "Status Cat",
                items = listOf(OrderItemRequest(yarn.id, 2))
            )
        )

        val paid = orderService.updateStatus("ORD-STAT-001", OrderStatus.PAID)

        assertEquals(OrderStatus.PAID, paid.status)
    }

    @Test
    fun `orderService returns top purchased products report`() {
        val yarn = productService.create(createProductRequest("Star yarn report", stock = 20))
        orderService.create(
            OrderCreateRequest(
                orderNumber = "ORD-TOP-001",
                customerEmail = "report@cosmocats.space",
                customerName = "Report Cat",
                items = listOf(OrderItemRequest(yarn.id, 6))
            )
        )

        val topProducts = orderService.getTopPurchasedProducts(5)

        assertEquals(1, topProducts.size)
        assertEquals(yarn.id, topProducts[0].productId)
        assertEquals(6L, topProducts[0].totalQuantitySold)
    }

    @Test
    fun `orderService rejects non-positive report limit`() {
        assertThrows(InvalidPaginationException::class.java) { orderService.getTopPurchasedProducts(0) }
    }

    @Test
    fun `orderService deletes order by Natural ID`() {
        val yarn = productService.create(createProductRequest("Star yarn del", stock = 10))
        orderService.create(
            OrderCreateRequest(
                orderNumber = "ORD-DEL-001",
                customerEmail = "del@cosmocats.space",
                customerName = "Delete Cat",
                items = listOf(OrderItemRequest(yarn.id, 1))
            )
        )

        orderService.delete("ORD-DEL-001")

        assertThrows(OrderNotFoundException::class.java) { orderService.getByOrderNumber("ORD-DEL-001") }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    fun `orderService rolls back stock decrements when a later item has insufficient stock`() {
        val available = productService.create(createProductRequest("Cosmo bell", stock = 5))
        val scarce = productService.create(createProductRequest("Nebula gem", categoryId = treatsCategoryId, stock = 1))

        try {
            assertThrows(InsufficientStockException::class.java) {
                orderService.create(
                    OrderCreateRequest(
                        orderNumber = "ORD-ROLLBACK-1",
                        customerEmail = "rollback@cosmocats.space",
                        customerName = "Rollback Cat",
                        items = listOf(
                            OrderItemRequest(available.id, 3),
                            OrderItemRequest(scarce.id, 5)
                        )
                    )
                )
            }

            assertEquals(5, productService.getById(available.id).stock)
            assertEquals(1, productService.getById(scarce.id).stock)
            assertNull(orderRepository.findByNaturalId("ORD-ROLLBACK-1"))
        } finally {
            productService.delete(available.id)
            productService.delete(scarce.id)
            assertEquals(0, productRepository.count())
        }
    }

    private fun createProductRequest(
        name: String,
        categoryId: UUID = yarnCategoryId,
        stock: Int = 12
    ) = ProductCreateRequest(
        name = name,
        description = "Intergalactic product description for $name.",
        price = BigDecimal("19.50"),
        categoryId = categoryId,
        stock = stock
    )
}
