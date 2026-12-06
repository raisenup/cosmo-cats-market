package com.cosmocats.marketplace.service

import com.cosmocats.marketplace.api.dto.OrderCreateRequest
import com.cosmocats.marketplace.api.dto.OrderItemResponse
import com.cosmocats.marketplace.api.dto.OrderResponse
import com.cosmocats.marketplace.api.dto.TopPurchasedProductResponse
import com.cosmocats.marketplace.persistence.entity.CustomerEntity
import com.cosmocats.marketplace.persistence.entity.OrderEntity
import com.cosmocats.marketplace.persistence.entity.OrderStatus
import com.cosmocats.marketplace.persistence.repository.CustomerRepository
import com.cosmocats.marketplace.persistence.repository.OrderItemRepository
import com.cosmocats.marketplace.persistence.repository.OrderRepository
import com.cosmocats.marketplace.persistence.repository.ProductRepository
import org.springframework.data.domain.PageRequest
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional(readOnly = true)
class OrderService(
    private val orderRepository: OrderRepository,
    private val orderItemRepository: OrderItemRepository,
    private val productRepository: ProductRepository,
    private val customerRepository: CustomerRepository
) {
    @Transactional
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    fun create(request: OrderCreateRequest): OrderResponse {
        val orderNumber = request.orderNumber?.takeIf { it.isNotBlank() }
            ?: "ORD-${UUID.randomUUID().toString().take(8).uppercase()}"
        if (orderRepository.findByNaturalId(orderNumber) != null) {
            throw DuplicateResourceException("Order '$orderNumber' already exists")
        }

        val customer = customerRepository.findByEmail(request.customerEmail)
            ?: customerRepository.save(CustomerEntity(email = request.customerEmail, fullName = request.customerName))

        val order = OrderEntity(orderNumber = orderNumber, customer = customer)
        val quantitiesByProductId = request.items
            .groupBy { it.productId }
            .mapValues { (_, items) -> items.sumOf { it.quantity } }

        for ((productId, quantity) in quantitiesByProductId) {
            val product = productRepository.findByPublicId(productId)
                ?: throw ProductNotFoundException(productId)
            if (product.stock < quantity) {
                throw InsufficientStockException(product.name, quantity, product.stock)
            }
            product.stock -= quantity
            productRepository.save(product)
            order.addItem(product, quantity, product.price)
        }

        return toDto(orderRepository.save(order))
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    fun getByOrderNumber(orderNumber: String): OrderResponse =
        toDto(findByNaturalId(orderNumber))

    @PreAuthorize("hasRole('ADMIN')")
    fun getAll(): List<OrderResponse> =
        orderRepository.findAllByOrderByCreatedAtDescIdDesc().map(::toDto)

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    fun updateStatus(orderNumber: String, status: OrderStatus): OrderResponse {
        val order = findByNaturalId(orderNumber)
        order.status = status
        return toDto(orderRepository.save(order))
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    fun delete(orderNumber: String) {
        orderRepository.delete(findByNaturalId(orderNumber))
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'REPORT_VIEWER')")
    fun getTopPurchasedProducts(limit: Int = 10): List<TopPurchasedProductResponse> {
        if (limit <= 0) throw InvalidPaginationException("Limit must be greater than 0")
        val completedStatuses = listOf(OrderStatus.NEW, OrderStatus.PAID, OrderStatus.SHIPPED)
        return orderItemRepository.findTopPurchasedProducts(completedStatuses, PageRequest.of(0, limit)).map {
            TopPurchasedProductResponse(
                productId = it.productId,
                productName = it.productName,
                categoryName = it.categoryName,
                totalQuantitySold = it.totalQuantitySold,
                orderCount = it.orderCount
            )
        }
    }

    private fun findByNaturalId(orderNumber: String): OrderEntity =
        orderRepository.findByNaturalId(orderNumber) ?: throw OrderNotFoundException(orderNumber)

    private fun toDto(order: OrderEntity): OrderResponse = OrderResponse(
        orderNumber = order.orderNumber,
        customerEmail = order.customer.email,
        customerName = order.customer.fullName,
        status = order.status,
        items = order.items.map {
            OrderItemResponse(
                productId = it.product.publicId,
                productName = it.product.name,
                quantity = it.quantity,
                unitPrice = it.unitPrice
            )
        },
        createdAt = order.createdAt
    )
}
