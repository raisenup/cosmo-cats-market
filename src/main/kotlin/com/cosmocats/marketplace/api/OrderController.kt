package com.cosmocats.marketplace.api

import com.cosmocats.marketplace.api.dto.OrderCreateRequest
import com.cosmocats.marketplace.api.dto.OrderResponse
import com.cosmocats.marketplace.api.dto.OrderStatusUpdateRequest
import com.cosmocats.marketplace.api.dto.TopPurchasedProductResponse
import com.cosmocats.marketplace.service.OrderService
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Positive
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.net.URI

@RestController
@RequestMapping("/api/v1/orders")
@Validated
class OrderController(private val orderService: OrderService) {
    @GetMapping
    fun getAll(): List<OrderResponse> = orderService.getAll()

    @GetMapping("/reports/top-products")
    fun getTopPurchasedProducts(
        @RequestParam(defaultValue = "10") @Positive @Max(100) limit: Int
    ): List<TopPurchasedProductResponse> = orderService.getTopPurchasedProducts(limit)

    @GetMapping("/{orderNumber}")
    fun getByOrderNumber(@PathVariable orderNumber: String): OrderResponse =
        orderService.getByOrderNumber(orderNumber)

    @PostMapping
    fun create(@Valid @RequestBody request: OrderCreateRequest): ResponseEntity<OrderResponse> {
        val response = orderService.create(request)
        return ResponseEntity.created(URI.create("/api/v1/orders/${response.orderNumber}")).body(response)
    }

    @PatchMapping("/{orderNumber}/status")
    fun updateStatus(
        @PathVariable orderNumber: String,
        @Valid @RequestBody request: OrderStatusUpdateRequest
    ): OrderResponse = orderService.updateStatus(orderNumber, request.status)

    @DeleteMapping("/{orderNumber}")
    fun delete(@PathVariable orderNumber: String): ResponseEntity<Void> {
        orderService.delete(orderNumber)
        return ResponseEntity.noContent().build()
    }
}
