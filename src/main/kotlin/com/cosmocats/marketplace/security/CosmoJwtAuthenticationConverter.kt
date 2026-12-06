package com.cosmocats.marketplace.security

import org.springframework.core.convert.converter.Converter
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter

class CosmoJwtAuthenticationConverter : Converter<Jwt, AbstractAuthenticationToken> {
    private val defaultScopeConverter = JwtGrantedAuthoritiesConverter()

    override fun convert(jwt: Jwt): AbstractAuthenticationToken {
        val scopeAuthorities = defaultScopeConverter.convert(jwt).orEmpty()
        val roleAuthorities = extractRoles(jwt)
        val authorities = (scopeAuthorities + roleAuthorities).distinct()
        return JwtAuthenticationToken(jwt, authorities)
    }

    private fun extractRoles(jwt: Jwt): List<GrantedAuthority> {
        val rawRoles = jwt.getClaim<Any>("roles") as? Collection<*> ?: return emptyList()
        return rawRoles
            .mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .map { role ->
                val normalized = role.uppercase()
                val authority = if (normalized.startsWith("ROLE_")) normalized else "ROLE_$normalized"
                SimpleGrantedAuthority(authority)
            }
    }
}
