package com.cosmocats.marketplace.api

import com.cosmocats.marketplace.api.dto.CategoryRequest
import com.cosmocats.marketplace.api.dto.CategoryResponse
import com.cosmocats.marketplace.security.SecurityConfig
import com.cosmocats.marketplace.security.SecurityProblemSupport
import com.cosmocats.marketplace.service.CategoryNotFoundException
import com.cosmocats.marketplace.service.CategoryService
import com.cosmocats.marketplace.service.DuplicateResourceException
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

@WebMvcTest(CategoryController::class)
@Import(SecurityConfig::class, SecurityProblemSupport::class)
@WithMockUser(roles = ["ADMIN"])
class CategoryControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var categoryService: CategoryService

    @MockitoBean
    private lateinit var jwtDecoder: JwtDecoder

    private val categoryId = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val sampleCategory = CategoryResponse(categoryId, "Cosmic yarns", "YARN")
    private val dummyRequest = CategoryRequest("", "")

    @Test
    fun `getAll returns categories from service`() {
        `when`(categoryService.getAll()).thenReturn(listOf(sampleCategory))

        mockMvc.perform(get("/api/v1/categories"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].code").value("YARN"))
    }

    @Test
    fun `getById returns category from service`() {
        `when`(categoryService.getById(categoryId)).thenReturn(sampleCategory)

        mockMvc.perform(get("/api/v1/categories/$categoryId"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Cosmic yarns"))
    }

    @Test
    fun `getById returns 404 when category is missing`() {
        `when`(categoryService.getById(categoryId)).thenThrow(CategoryNotFoundException(categoryId))

        mockMvc.perform(get("/api/v1/categories/$categoryId"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.title").value("Resource not found"))
    }

    @Test
    fun `create returns 201 and forwards parsed request`() {
        `when`(categoryService.create(anyObject(dummyRequest))).thenReturn(sampleCategory)

        mockMvc.perform(
            post("/api/v1/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Cosmic yarns","code":"YARN"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(header().string("Location", "/api/v1/categories/$categoryId"))

        val captor = ArgumentCaptor.forClass(CategoryRequest::class.java)
        verify(categoryService).create(capture(captor, dummyRequest))
        assertEquals("Cosmic yarns", captor.value.name)
        assertEquals("YARN", captor.value.code)
    }

    @Test
    fun `create returns 409 on duplicate category code`() {
        `when`(categoryService.create(anyObject(dummyRequest)))
            .thenThrow(DuplicateResourceException("Category with code 'YARN' already exists"))

        mockMvc.perform(
            post("/api/v1/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Cosmic yarns","code":"YARN"}""")
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.title").value("Resource conflict"))
    }

    @Test
    fun `update returns 200 and forwards id and parsed request`() {
        `when`(categoryService.update(eqNonNull(categoryId), anyObject(dummyRequest))).thenReturn(sampleCategory)

        mockMvc.perform(
            put("/api/v1/categories/$categoryId")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Star yarns","code":"STAR"}""")
        )
            .andExpect(status().isOk)

        val captor = ArgumentCaptor.forClass(CategoryRequest::class.java)
        verify(categoryService).update(eqNonNull(categoryId), capture(captor, dummyRequest))
        assertEquals("Star yarns", captor.value.name)
        assertEquals("STAR", captor.value.code)
    }

    @Test
    fun `delete returns 204 and delegates id`() {
        mockMvc.perform(delete("/api/v1/categories/$categoryId"))
            .andExpect(status().isNoContent)

        verify(categoryService).delete(categoryId)
    }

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
