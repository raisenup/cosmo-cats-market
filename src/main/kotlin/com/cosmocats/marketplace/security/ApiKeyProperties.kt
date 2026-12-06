package com.cosmocats.marketplace.security

import org.springframework.boot.context.properties.ConfigurationProperties
import java.security.MessageDigest

@ConfigurationProperties(prefix = "cosmo.security.api-key")
data class ApiKeyProperties(
    val headerName: String = "X-API-Key",
    val keys: Map<String, String> = emptyMap()
) {
    fun findClientByApiKey(rawKey: String): String? {
        val candidate = rawKey.toByteArray(Charsets.UTF_8)
        return keys.entries.firstOrNull { (_, expectedKey) ->
            expectedKey.isNotBlank() && MessageDigest.isEqual(candidate, expectedKey.toByteArray(Charsets.UTF_8))
        }?.key
    }
}
