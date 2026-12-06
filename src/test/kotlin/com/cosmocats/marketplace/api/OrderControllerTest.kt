package com.cosmocats.marketplace.api

import com.cosmocats.marketplace.api.dto.OrderCreateRequest
import com.cosmocats.marketplace.api.dto.OrderItemRequest
import com.cosmocats.marketplace.api.dto.OrderItemResponse
import com.cosmocats.marketplace.api.dto.OrderResponse
import com.cosmocats.marketplace.api.dto.TopPurchasedProductResponse
import com.cosmocats.marketplace.persistence.entity.OrderStatus
import com.cosmocats.marketplace.security.SecurityConfig
import com.cosmocats.marketplace.security.SecurityProblemSupport
import com.cosmocats.marketplace.service.InsufficientStockException
import com.cosmocats.marketplace.service.OrderNotFoundException
import com.cosmocats.marketplace.service.OrderService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@WebMvcTest(OrderController::class)
@Import(SecurityConfig::class, SecurityProblemSupport::class)
@WithMockUser(roles = ["ADMIN"])
class OrderControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var orderService: OrderService

    @MockitoBean
    private lateinit var jwtDecoder: JwtDecoder

    private val productId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    private val sampleOrder = OrderResponse(
        orderNumber = "ORD-2026-001",
        customerEmail = "luna@cosmocats.space",
        customerName = "Luna Cat",
        status = OrderStatus.NEW,
        items = listOf(OrderItemResponse(productId, "Star yarn", 2, BigDecimal("42.50"))),
        createdAt = Instant.parse("2026-10-10T12:00:00Z")
    )
    private val dummyCreateRequest = OrderCreateRequest(null, "", "", listOf(OrderItemRequest(UUID(0, 0), 1)))

    @Test
    fun `getAll returns orders from service`() {
        `when`(orderService.getAll()).thenReturn(listOf(sampleOrder))

        mockMvc.perform(get("/api/v1/orders"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].orderNumber").value("ORD-2026-001"))
    }

    @Test
    fun `getByOrderNumber returns order looked up by natural id`() {
        `when`(orderService.getByOrderNumber("ORD-2026-001")).thenReturn(sampleOrder)

        mockMvc.perform(get("/api/v1/orders/ORD-2026-001"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.customerEmail").value("luna@cosmocats.space"))
    }

    @Test
    fun `getByOrderNumber returns 404 when order does not exist`() {
        `when`(orderService.getByOrderNumber("ORD-MISSING")).thenThrow(OrderNotFoundException("ORD-MISSING"))

        mockMvc.perform(get("/api/v1/orders/ORD-MISSING"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.title").value("Resource not found"))
    }

    @Test
    fun `create returns 201 with location and forwards parsed order request`() {
        `when`(orderService.create(anyObject(dummyCreateRequest))).thenReturn(sampleOrder)

        val body = """
            {
              "orderNumber": "ORD-2026-001",
              "customerEmail": "luna@cosmocats.space",
              "customerName": "Luna Cat",
              "items": [
                { "productId": "$productId", "quantity": 2 }
              ]
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(status().isCreated)
            .andExpect(header().string("Location", "/api/v1/orders/ORD-2026-001"))

        val captor = ArgumentCaptor.forClass(OrderCreateRequest::class.java)
        verify(orderService).create(capture(captor, dummyCreateRequest))
        assertEquals("ORD-2026-001", captor.value.orderNumber)
        assertEquals("luna@cosmocats.space", captor.value.customerEmail)
        assertEquals(2, captor.value.items[0].quantity)
    }

    @Test
    fun `create returns 409 when stock is insufficient`() {
        `when`(orderService.create(anyObject(dummyCreateRequest)))
            .thenThrow(InsufficientStockException("Star yarn", 10, 2))

        val body = """
            {
              "customerEmail": "luna@cosmocats.space",
              "customerName": "Luna Cat",
              "items": [
                { "productId": "$productId", "quantity": 10 }
              ]
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.title").value("Resource conflict"))
    }

    @Test
    fun `updateStatus updates order status by natural id`() {
        `when`(orderService.updateStatus("ORD-2026-001", OrderStatus.PAID))
            .thenReturn(sampleOrder.copy(status = OrderStatus.PAID))

        mockMvc.perform(
            patch("/api/v1/orders/ORD-2026-001/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"status":"PAID"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("PAID"))
    }

    @Test
    fun `delete returns 204 and delegates natural id`() {
        mockMvc.perform(delete("/api/v1/orders/ORD-2026-001"))
            .andExpect(status().isNoContent)

        verify(orderService).delete("ORD-2026-001")
    }

    @Test
    fun `getTopPurchasedProducts returns intergalactic committee report`() {
        val row = TopPurchasedProductResponse(productId, "Star yarn", "Cosmic yarns", 42L, 7L)
        `when`(orderService.getTopPurchasedProducts(5)).thenReturn(listOf(row))

        mockMvc.perform(get("/api/v1/orders/reports/top-products").param("limit", "5"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].productName").value("Star yarn"))
            .andExpect(jsonPath("$[0].totalQuantitySold").value(42))

        verify(orderService).getTopPurchasedProducts(5)
    }

    private fun <T> anyObject(fallback: T): T {
        Mockito.any<T>()
        return fallback
    }

    private fun <T> capture(captor: ArgumentCaptor<T>, fallback: T): T {
        captor.capture()
        return fallback
    }
}
