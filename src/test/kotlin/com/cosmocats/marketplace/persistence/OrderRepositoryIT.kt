package com.cosmocats.marketplace.persistence

import com.cosmocats.marketplace.TestcontainersConfiguration
import com.cosmocats.marketplace.persistence.entity.CustomerEntity
import com.cosmocats.marketplace.persistence.entity.OrderEntity
import com.cosmocats.marketplace.persistence.entity.OrderStatus
import com.cosmocats.marketplace.persistence.entity.ProductEntity
import com.cosmocats.marketplace.persistence.repository.CategoryRepository
import com.cosmocats.marketplace.persistence.repository.CustomerRepository
import com.cosmocats.marketplace.persistence.repository.OrderItemRepository
import com.cosmocats.marketplace.persistence.repository.OrderRepository
import com.cosmocats.marketplace.persistence.repository.ProductRepository
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.data.domain.PageRequest
import java.math.BigDecimal

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration::class)
class OrderRepositoryIT {
    @Autowired
    private lateinit var categoryRepository: CategoryRepository

    @Autowired
    private lateinit var productRepository: ProductRepository

    @Autowired
    private lateinit var customerRepository: CustomerRepository

    @Autowired
    private lateinit var orderRepository: OrderRepository

    @Autowired
    private lateinit var orderItemRepository: OrderItemRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Test
    fun `findByNaturalId loads persisted order by orderNumber`() {
        val yarn = categoryRepository.findByCode("YARN")!!
        val product = productRepository.saveAndFlush(
            ProductEntity("Comet yarn", "Bright comet yarn.", BigDecimal("21.00"), yarn, 25)
        )
        val customer = customerRepository.saveAndFlush(
            CustomerEntity(email = "captain@cosmocats.space", fullName = "Captain Whiskers")
        )
        val order = OrderEntity(orderNumber = "ORD-NAT-001", customer = customer, status = OrderStatus.PAID)
        order.addItem(product, 3, product.price)
        orderRepository.saveAndFlush(order)

        entityManager.clear()

        val found = orderRepository.findByNaturalId("ORD-NAT-001")
        assertNotNull(found)
        assertEquals("ORD-NAT-001", found!!.orderNumber)
        assertEquals(OrderStatus.PAID, found.status)
        assertEquals(1, found.items.size)
        assertEquals(3, found.items[0].quantity)
    }

    @Test
    fun `findByNaturalId returns null for unknown orderNumber`() {
        assertNull(orderRepository.findByNaturalId("ORD-UNKNOWN-999"))
    }

    @Test
    fun `findTopPurchasedProducts aggregates non-cancelled orders in descending quantity order`() {
        val yarn = categoryRepository.findByCode("YARN")!!
        val treats = categoryRepository.findByCode("TREAT")!!
        val starYarn = productRepository.saveAndFlush(
            ProductEntity("Star yarn", "Silky star yarn.", BigDecimal("40.00"), yarn, 100)
        )
        val cometMilk = productRepository.saveAndFlush(
            ProductEntity("Comet milk", "Creamy comet milk.", BigDecimal("12.00"), treats, 100)
        )
        val orbitBiscuit = productRepository.saveAndFlush(
            ProductEntity("Orbit biscuit", "Crunchy orbit biscuit.", BigDecimal("8.00"), treats, 100)
        )
        val customer = customerRepository.saveAndFlush(
            CustomerEntity(email = "committee@cosmocats.space", fullName = "Committee Cat")
        )

        val order1 = OrderEntity(orderNumber = "ORD-RPT-1", customer = customer, status = OrderStatus.PAID)
        order1.addItem(cometMilk, 5, cometMilk.price)
        order1.addItem(starYarn, 2, starYarn.price)

        val order2 = OrderEntity(orderNumber = "ORD-RPT-2", customer = customer, status = OrderStatus.SHIPPED)
        order2.addItem(cometMilk, 4, cometMilk.price)
        order2.addItem(orbitBiscuit, 6, orbitBiscuit.price)

        val cancelled = OrderEntity(orderNumber = "ORD-RPT-3", customer = customer, status = OrderStatus.CANCELLED)
        cancelled.addItem(starYarn, 50, starYarn.price)

        orderRepository.saveAllAndFlush(listOf(order1, order2, cancelled))
        entityManager.clear()

        val report = orderItemRepository.findTopPurchasedProducts(
            listOf(OrderStatus.NEW, OrderStatus.PAID, OrderStatus.SHIPPED),
            PageRequest.of(0, 2)
        )

        assertEquals(2, report.size)
        assertEquals("Comet milk", report[0].productName)
        assertEquals("Galactic treats", report[0].categoryName)
        assertEquals(9L, report[0].totalQuantitySold)
        assertEquals(2L, report[0].orderCount)

        assertEquals("Orbit biscuit", report[1].productName)
        assertEquals(6L, report[1].totalQuantitySold)
        assertEquals(1L, report[1].orderCount)
    }
}
