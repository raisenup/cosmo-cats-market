package com.cosmocats.marketplace.security

import com.cosmocats.marketplace.TestcontainersConfiguration
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.net.InetSocketAddress
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.time.Instant
import java.util.Base64
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
class SecurityIntegrationIT {
    @Autowired
    private lateinit var mockMvc: MockMvc

    private val yarnCategoryId = UUID.fromString("00000000-0000-0000-0000-000000000001")

    @Test
    fun `rejects missing and tampered Bearer JWT tokens with 401`() {
        mockMvc.perform(get("/api/v1/products"))
            .andExpect(status().isUnauthorized)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Authentication failed"))

        mockMvc.perform(
            get("/api/v1/products")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token")
        )
            .andExpect(status().isUnauthorized)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
    }

    @Test
    fun `valid RS256 JWT with USER role allows reads but method security blocks ADMIN writes with 403`() {
        val userToken = signJwt(subject = "luna-user", roles = listOf("USER"))

        mockMvc.perform(
            get("/api/v1/products")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $userToken")
        )
            .andExpect(status().isOk)

        mockMvc.perform(
            get("/api/v1/categories")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $userToken")
        )
            .andExpect(status().isOk)

        mockMvc.perform(
            post("/api/v1/products")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $userToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productPayload("Galaxy laser pointer"))
        )
            .andExpect(status().isForbidden)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Access denied"))
            .andExpect(jsonPath("$.status").value(403))

        mockMvc.perform(
            get("/api/v1/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $userToken")
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `valid RS256 JWT with ADMIN role satisfies method security for product creation and deletion`() {
        val adminToken = signJwt(subject = "commander-whiskers", roles = listOf("ADMIN"))

        val location = mockMvc.perform(
            post("/api/v1/products")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $adminToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productPayload("Nebula scratching post"))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.name").value("Nebula scratching post"))
            .andReturn()
            .response
            .getHeader("Location")!!

        mockMvc.perform(
            delete(location)
                .header(HttpHeaders.AUTHORIZATION, "Bearer $adminToken")
        )
            .andExpect(status().isNoContent)
    }

    @Test
    fun `API key filter protects reports endpoint and grants REPORT_VIEWER access end to end`() {
        mockMvc.perform(get("/api/v1/orders/reports/top-products"))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.detail").value("Missing API key in header 'X-API-Key'."))

        mockMvc.perform(
            get("/api/v1/orders/reports/top-products")
                .header("X-API-Key", "wrong-secret")
        )
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.detail").value("Invalid API key."))

        mockMvc.perform(
            get("/api/v1/orders/reports/top-products")
                .header("X-API-Key", "cosmo-cats-committee-key")
        )
            .andExpect(status().isOk)
    }

    private fun productPayload(name: String) = """
        {
          "name": "$name",
          "description": "Protected intergalactic product for loyal cosmo cats.",
          "price": 29.99,
          "categoryId": "$yarnCategoryId",
          "stock": 5
        }
    """.trimIndent()

    companion object {
        private val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        private val privateKey: RSAPrivateKey = keyPair.private as RSAPrivateKey
        private val publicKey: RSAPublicKey = keyPair.public as RSAPublicKey

        private val jwksServer: HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            val jwksBytes = buildJwksJson(publicKey).toByteArray(Charsets.UTF_8)
            createContext("/.well-known/jwks.json") { exchange ->
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, jwksBytes.size.toLong())
                exchange.responseBody.use { it.write(jwksBytes) }
            }
            start()
        }

        @JvmStatic
        @DynamicPropertySource
        fun registerJwksProperty(registry: DynamicPropertyRegistry) {
            registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri") {
                "http://127.0.0.1:${jwksServer.address.port}/.well-known/jwks.json"
            }
        }

        @JvmStatic
        @AfterAll
        fun stopJwksServer() {
            jwksServer.stop(0)
        }

        private fun buildJwksJson(key: RSAPublicKey): String {
            val encoder = Base64.getUrlEncoder().withoutPadding()
            val n = encoder.encodeToString(key.modulus.toByteArray().dropWhile { it == 0.toByte() }.toByteArray())
            val e = encoder.encodeToString(key.publicExponent.toByteArray().dropWhile { it == 0.toByte() }.toByteArray())
            return """{"keys":[{"kty":"RSA","use":"sig","alg":"RS256","kid":"cosmo-cats-test-key","n":"$n","e":"$e"}]}"""
        }

        private fun signJwt(subject: String, roles: List<String>): String {
            val encoder = Base64.getUrlEncoder().withoutPadding()
            val now = Instant.now().epochSecond
            val rolesJson = roles.joinToString(",") { "\"$it\"" }
            val header = """{"alg":"RS256","typ":"JWT","kid":"cosmo-cats-test-key"}"""
            val payload = """{"sub":"$subject","iss":"http://localhost:8081","iat":$now,"exp":${now + 3600},"roles":[$rolesJson]}"""
            val signingInput = "${encoder.encodeToString(header.toByteArray())}.${encoder.encodeToString(payload.toByteArray())}"
            val signer = Signature.getInstance("SHA256withRSA")
            signer.initSign(privateKey)
            signer.update(signingInput.toByteArray())
            val signature = encoder.encodeToString(signer.sign())
            return "$signingInput.$signature"
        }
    }
}
