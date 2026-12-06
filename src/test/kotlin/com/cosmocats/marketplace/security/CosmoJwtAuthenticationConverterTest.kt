package com.cosmocats.marketplace.security

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.jwt.Jwt
import java.time.Instant

class CosmoJwtAuthenticationConverterTest {
    private val converter = CosmoJwtAuthenticationConverter()

    @Test
    fun `extracts scope and role claims with ROLE prefix normalization`() {
        val jwt = Jwt.withTokenValue("mock-token")
            .header("alg", "RS256")
            .subject("luna-cat")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600))
            .claim("scope", "marketplace.read marketplace.write")
            .claim("roles", listOf("user", " ROLE_ADMIN ", "", "USER"))
            .build()

        val auth = converter.convert(jwt)
        val authorities = auth.authorities.map { it.authority }.toSet()

        assertEquals("luna-cat", auth.name)
        assertTrue(authorities.contains("SCOPE_marketplace.read"))
        assertTrue(authorities.contains("SCOPE_marketplace.write"))
        assertTrue(authorities.contains("ROLE_USER"))
        assertTrue(authorities.contains("ROLE_ADMIN"))
        assertEquals(4, authorities.size)
    }

    @Test
    fun `handles token without roles claim gracefully`() {
        val jwt = Jwt.withTokenValue("mock-token")
            .header("alg", "RS256")
            .subject("minimal-cat")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600))
            .build()

        val auth = converter.convert(jwt)

        assertEquals("minimal-cat", auth.name)
        assertTrue(auth.authorities.isEmpty())
    }
}
