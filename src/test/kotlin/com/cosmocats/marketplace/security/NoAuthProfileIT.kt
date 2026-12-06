package com.cosmocats.marketplace.security

import com.cosmocats.marketplace.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("no-auth")
@Import(TestcontainersConfiguration::class)
class NoAuthProfileIT {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun `no-auth profile permits all endpoints and disables method security for local development`() {
        mockMvc.perform(get("/api/v1/products"))
            .andExpect(status().isOk)

        mockMvc.perform(get("/api/v1/orders/reports/top-products"))
            .andExpect(status().isOk)

        val location = mockMvc.perform(
            post("/api/v1/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Local Dev Toys","code":"DEV_TOY"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.code").value("DEV_TOY"))
            .andReturn()
            .response
            .getHeader("Location")!!

        mockMvc.perform(delete(location))
            .andExpect(status().isNoContent)
    }
}
