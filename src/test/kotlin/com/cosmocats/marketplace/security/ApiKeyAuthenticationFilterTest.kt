package com.cosmocats.marketplace.security

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import tools.jackson.databind.ObjectMapper

class ApiKeyAuthenticationFilterTest {
    private val properties = ApiKeyProperties(
        headerName = "X-API-Key",
        keys = mapOf(
            "intergalactic-committee" to "super-secret-cat-key",
            "disabled-client" to ""
        )
    )
    private val problemSupport = SecurityProblemSupport(ObjectMapper())
    private val filter = ApiKeyAuthenticationFilter(properties, problemSupport)

    @AfterEach
    fun clearContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `rejects request when API key header is missing`() {
        val request = MockHttpServletRequest("GET", "/api/v1/orders/reports/top-products")
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        assertEquals(401, response.status)
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON_VALUE, response.contentType)
        assertTrue(response.contentAsString.contains("Missing API key in header 'X-API-Key'."))
        assertNull(chain.request)
        assertNull(SecurityContextHolder.getContext().authentication)
    }

    @Test
    fun `rejects request when API key is invalid`() {
        val request = MockHttpServletRequest("GET", "/api/v1/orders/reports/top-products")
        request.addHeader("X-API-Key", "wrong-key")
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        assertEquals(401, response.status)
        assertTrue(response.contentAsString.contains("Invalid API key."))
        assertNull(chain.request)
        assertNull(SecurityContextHolder.getContext().authentication)
    }

    @Test
    fun `authenticates client and delegates chain when API key is valid`() {
        val request = MockHttpServletRequest("GET", "/api/v1/orders/reports/top-products")
        request.addHeader("X-API-Key", "super-secret-cat-key")
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        assertEquals(200, response.status)
        assertNotNull(chain.request)
        val auth = SecurityContextHolder.getContext().authentication
        assertNotNull(auth)
        assertEquals("intergalactic-committee", auth?.name)
        assertTrue(auth!!.authorities.any { it.authority == "ROLE_REPORT_VIEWER" })
    }

    @Test
    fun `passes through when security context already has an authenticated user`() {
        val preAuth = UsernamePasswordAuthenticationToken(
            "existing-admin",
            null,
            listOf(SimpleGrantedAuthority("ROLE_ADMIN"))
        )
        SecurityContextHolder.getContext().authentication = preAuth

        val request = MockHttpServletRequest("GET", "/api/v1/orders/reports/top-products")
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        assertEquals(200, response.status)
        assertNotNull(chain.request)
        assertEquals("existing-admin", SecurityContextHolder.getContext().authentication?.name)
    }

    @Test
    fun `findClientByApiKey ignores blank configured keys`() {
        assertNull(properties.findClientByApiKey(""))
        assertEquals("intergalactic-committee", properties.findClientByApiKey("super-secret-cat-key"))
        assertFalse(properties.findClientByApiKey("other") != null)
    }
}
