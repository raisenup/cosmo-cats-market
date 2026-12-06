package com.cosmocats.marketplace.api

import com.cosmocats.marketplace.api.dto.CategoryResponse
import com.cosmocats.marketplace.api.dto.PagedResponse
import com.cosmocats.marketplace.api.dto.ProductCreateRequest
import com.cosmocats.marketplace.api.dto.ProductResponse
import com.cosmocats.marketplace.api.dto.ProductSummaryResponse
import com.cosmocats.marketplace.api.dto.ProductUpdateRequest
import com.cosmocats.marketplace.security.SecurityConfig
import com.cosmocats.marketplace.security.SecurityProblemSupport
import com.cosmocats.marketplace.service.DuplicateResourceException
import com.cosmocats.marketplace.service.InvalidPaginationException
import com.cosmocats.marketplace.service.ProductNotFoundException
import com.cosmocats.marketplace.service.ProductService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@WebMvcTest(ProductController::class)
@Import(SecurityConfig::class, SecurityProblemSupport::class)
@WithMockUser(roles = ["ADMIN"])
class ProductControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var productService: ProductService

    @MockitoBean
    private lateinit var jwtDecoder: JwtDecoder

    private val categoryId = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val sampleId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    private val sampleResponse = ProductResponse(
        id = sampleId,
        name = "Galaxy cat collar",
        description = "A durable collar for intergalactic cats.",
        price = BigDecimal("14.50"),
        category = CategoryResponse(categoryId, "Cosmic yarns", "YARN"),
        stock = 12,
        createdAt = Instant.parse("2026-10-10T12:00:00Z")
    )

    @Test
    fun `getAll delegates pagination query parameters to service`() {
        `when`(productService.getAll(1, 10))
            .thenReturn(PagedResponse(listOf(sampleResponse), 1, 10, 11, 2))

        mockMvc.perform(get("/api/v1/products").param("page", "1").param("size", "10"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.size").value(10))
            .andExpect(jsonPath("$.content[0].id").value(sampleId.toString()))

        verify(productService).getAll(1, 10)
    }

    @Test
    fun `getAll uses default pagination parameters when omitted`() {
        `when`(productService.getAll(0, 20))
            .thenReturn(PagedResponse(listOf(sampleResponse), 0, 20, 1, 1))

        mockMvc.perform(get("/api/v1/products"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(20))

        verify(productService).getAll(0, 20)
    }

    @Test
    fun `getAll returns 400 problem details when query parameters violate constraints`() {
        mockMvc.perform(get("/api/v1/products").param("page", "-1").param("size", "10"))
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Validation failed"))
            .andExpect(jsonPath("$.status").value(400))

        verifyNoInteractions(productService)
    }

    @Test
    fun `getAll returns 400 problem details when service throws InvalidPaginationException`() {
        `when`(productService.getAll(0, 20))
            .thenThrow(InvalidPaginationException("Size must be greater than 0"))

        mockMvc.perform(get("/api/v1/products"))
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Validation failed"))
            .andExpect(jsonPath("$.detail").value("Size must be greater than 0"))
            .andExpect(jsonPath("$.instance").value("/api/v1/products"))
    }

    @Test
    fun `getById returns product from service`() {
        `when`(productService.getById(sampleId)).thenReturn(sampleResponse)

        mockMvc.perform(get("/api/v1/products/$sampleId"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(sampleId.toString()))
            .andExpect(jsonPath("$.name").value("Galaxy cat collar"))

        verify(productService).getById(sampleId)
    }

    @Test
    fun `getById returns 404 problem details when product is not found`() {
        `when`(productService.getById(sampleId)).thenThrow(ProductNotFoundException(sampleId))

        mockMvc.perform(get("/api/v1/products/$sampleId"))
            .andExpect(status().isNotFound)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Resource not found"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.detail").value("Product '$sampleId' was not found"))
            .andExpect(jsonPath("$.instance").value("/api/v1/products/$sampleId"))
    }

    @Test
    fun `getById returns 400 problem details for malformed product id`() {
        mockMvc.perform(get("/api/v1/products/not-a-uuid"))
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Validation failed"))
            .andExpect(jsonPath("$.status").value(400))

        verifyNoInteractions(productService)
    }

    @Test
    fun `create returns 201 with location and passes parsed request to service`() {
        `when`(productService.create(anyObject(dummyCreateRequest))).thenReturn(sampleResponse)

        mockMvc.perform(
            post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJson())
        )
            .andExpect(status().isCreated)
            .andExpect(header().string("Location", "/api/v1/products/$sampleId"))
            .andExpect(jsonPath("$.id").value(sampleId.toString()))

        val captor = ArgumentCaptor.forClass(ProductCreateRequest::class.java)
        verify(productService).create(capture(captor, dummyCreateRequest))
        val captured = captor.value
        assertEquals("Galaxy cat collar", captured.name)
        assertEquals("A durable collar for intergalactic cats.", captured.description)
        assertEquals(BigDecimal("14.50"), captured.price)
        assertEquals(categoryId, captured.categoryId)
        assertEquals(12, captured.stock)
    }

    @Test
    fun `create returns 400 problem details when name lacks a cosmic word`() {
        mockMvc.perform(
            post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJson().replace("Galaxy cat collar", "ordinary collar"))
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Validation failed"))
            .andExpect(jsonPath("$.status").value(400))

        verifyNoInteractions(productService)
    }

    @Test
    fun `create returns 400 problem details for malformed json body`() {
        mockMvc.perform(
            post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{not-valid-json")
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Validation failed"))
            .andExpect(jsonPath("$.status").value(400))

        verifyNoInteractions(productService)
    }

    @Test
    fun `update returns 200 and passes id and parsed request to service`() {
        val updatedResponse = sampleResponse.copy(name = "Comet cat collar", price = BigDecimal("19.99"), stock = 7)
        `when`(productService.update(eqNonNull(sampleId), anyObject(dummyUpdateRequest))).thenReturn(updatedResponse)

        val updateJson = """
            {
              "name": "Comet cat collar",
              "description": "A durable collar made for comet chasers.",
              "price": 19.99,
              "categoryId": "$categoryId",
              "stock": 7
            }
        """.trimIndent()

        mockMvc.perform(
            put("/api/v1/products/$sampleId")
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Comet cat collar"))

        val captor = ArgumentCaptor.forClass(ProductUpdateRequest::class.java)
        verify(productService).update(eqNonNull(sampleId), capture(captor, dummyUpdateRequest))
        val captured = captor.value
        assertEquals("Comet cat collar", captured.name)
        assertEquals("A durable collar made for comet chasers.", captured.description)
        assertEquals(BigDecimal("19.99"), captured.price)
        assertEquals(categoryId, captured.categoryId)
        assertEquals(7, captured.stock)
    }

    @Test
    fun `search delegates query and returns projected summaries`() {
        val summary = ProductSummaryResponse(sampleId, "Galaxy cat collar", BigDecimal("14.50"), "Cosmic yarns")
        `when`(productService.searchByName("galaxy")).thenReturn(listOf(summary))

        mockMvc.perform(get("/api/v1/products/search").param("query", "galaxy"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(sampleId.toString()))
            .andExpect(jsonPath("$[0].categoryName").value("Cosmic yarns"))

        verify(productService).searchByName("galaxy")
    }

    @Test
    fun `create returns 409 problem details on duplicate product conflict`() {
        `when`(productService.create(anyObject(dummyCreateRequest)))
            .thenThrow(DuplicateResourceException("Product already exists in category"))

        mockMvc.perform(
            post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJson())
        )
            .andExpect(status().isConflict)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Resource conflict"))
            .andExpect(jsonPath("$.status").value(409))
    }

    @Test
    fun `create returns 409 with generic detail on data integrity violation`() {
        `when`(productService.create(anyObject(dummyCreateRequest)))
            .thenThrow(DataIntegrityViolationException("ERROR: duplicate key value violates unique constraint uq_products_category_name"))

        mockMvc.perform(
            post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJson())
        )
            .andExpect(status().isConflict)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Resource conflict"))
            .andExpect(jsonPath("$.detail").value("Request conflicts with existing data."))
    }

    @Test
    fun `delete returns 204 and delegates id to service`() {
        mockMvc.perform(delete("/api/v1/products/$sampleId"))
            .andExpect(status().isNoContent)

        verify(productService).delete(sampleId)
    }

    private fun validJson() = """
        {
          "name": "Galaxy cat collar",
          "description": "A durable collar for intergalactic cats.",
          "price": 14.50,
          "categoryId": "$categoryId",
          "stock": 12
        }
    """.trimIndent()

    private val dummyCreateRequest = ProductCreateRequest("", "", BigDecimal.ZERO, UUID(0, 0), 0)
    private val dummyUpdateRequest = ProductUpdateRequest("", "", BigDecimal.ZERO, UUID(0, 0), 0)

    private fun <T> anyObject(fallback: T): T {
        Mockito.any<T>()
        return fallback
    }

    private fun <T> eqNonNull(value: T): T {
        Mockito.eq(value)
        return value
    }

    private fun <T> capture(captor: ArgumentCaptor<T>, fallback: T): T {
        captor.capture()
        return fallback
    }
}
