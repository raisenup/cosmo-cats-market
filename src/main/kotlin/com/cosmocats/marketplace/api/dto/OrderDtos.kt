package com.cosmocats.marketplace.api.dto

import com.cosmocats.marketplace.persistence.entity.OrderStatus
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class OrderItemRequest(
    val productId: UUID,
    @field:Positive
    val quantity: Int
)

data class OrderCreateRequest(
    @field:Size(max = 64)
    val orderNumber: String? = null,
    @field:NotBlank
    @field:Email
    val customerEmail: String,
    @field:NotBlank
    @field:Size(min = 2, max = 120)
    val customerName: String,
    @field:NotEmpty
    @field:Valid
    val items: List<OrderItemRequest>
)

data class OrderStatusUpdateRequest(
    val status: OrderStatus
)

data class OrderItemResponse(
    val productId: UUID,
    val productName: String,
    val quantity: Int,
    val unitPrice: BigDecimal
)

data class OrderResponse(
    val orderNumber: String,
    val customerEmail: String,
    val customerName: String,
    val status: OrderStatus,
    val items: List<OrderItemResponse>,
    val createdAt: Instant
)

data class TopPurchasedProductResponse(
    val productId: UUID,
    val productName: String,
    val categoryName: String,
    val totalQuantitySold: Long,
    val orderCount: Long
)

data class ProductSummaryResponse(
    val id: UUID,
    val name: String,
    val price: BigDecimal,
    val categoryName: String
)
