package com.cosmocats.marketplace

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import

@SpringBootTest
@Import(TestcontainersConfiguration::class)
class CosmoCatsApiApplicationIT {
    @Test
    fun `application context loads with Liquibase and PostgreSQL`() {
    }
}
