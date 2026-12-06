package com.cosmocats.marketplace.security

import com.cosmocats.marketplace.api.OrderController
import com.cosmocats.marketplace.api.ProductController
import com.cosmocats.marketplace.api.dto.PagedResponse
import com.cosmocats.marketplace.api.dto.TopPurchasedProductResponse
import com.cosmocats.marketplace.service.OrderService
import com.cosmocats.marketplace.service.ProductService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

@WebMvcTest(ProductController::class, OrderController::class)
@Import(SecurityConfig::class, SecurityProblemSupport::class)
class SecurityFilterChainTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var productService: ProductService

    @MockitoBean
    private lateinit var orderService: OrderService

    @MockitoBean
    private lateinit var jwtDecoder: JwtDecoder

    @Test
    fun `products endpoint rejects unauthenticated requests with 401 problem details`() {
        mockMvc.perform(get("/api/v1/products"))
            .andExpect(status().isUnauthorized)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Authentication failed"))
            .andExpect(jsonPath("$.status").value(401))
    }

    @Test
    fun `products endpoint allows request authenticated with mock JWT`() {
        `when`(productService.getAll(0, 20)).thenReturn(PagedResponse(emptyList(), 0, 20, 0, 0))

        mockMvc.perform(
            get("/api/v1/products")
                .with(
                    jwt().jwt { builder ->
                        builder.subject("luna-cat")
                        builder.claim("roles", listOf("USER"))
                    }
                )
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.page").value(0))
    }

    @Test
    fun `reports endpoint rejects requests without X-API-Key header`() {
        mockMvc.perform(get("/api/v1/orders/reports/top-products"))
            .andExpect(status().isUnauthorized)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Missing API key in header 'X-API-Key'."))
    }

    @Test
    fun `reports endpoint rejects requests with invalid X-API-Key header`() {
        mockMvc.perform(
            get("/api/v1/orders/reports/top-products")
                .header("X-API-Key", "invalid-intruder-key")
        )
            .andExpect(status().isUnauthorized)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Invalid API key."))
    }

    @Test
    fun `reports endpoint allows requests with valid X-API-Key header`() {
        val productId = UUID.fromString("11111111-1111-1111-1111-111111111111")
        `when`(orderService.getTopPurchasedProducts(10)).thenReturn(
            listOf(TopPurchasedProductResponse(productId, "Star yarn", "Cosmic yarns", 9L, 3L))
        )

        mockMvc.perform(
            get("/api/v1/orders/reports/top-products")
                .header("X-API-Key", "cosmo-cats-committee-key")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].productName").value("Star yarn"))
    }
}
