package com.cosmocats.marketplace.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

class ApiKeyAuthenticationFilter(
    private val apiKeyProperties: ApiKeyProperties,
    private val problemSupport: SecurityProblemSupport
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val existingAuth = SecurityContextHolder.getContext().authentication
        if (existingAuth != null && existingAuth.isAuthenticated) {
            filterChain.doFilter(request, response)
            return
        }

        val rawKey = request.getHeader(apiKeyProperties.headerName)
        if (rawKey.isNullOrBlank()) {
            problemSupport.writeUnauthorized(
                request = request,
                response = response,
                detail = "Missing API key in header '${apiKeyProperties.headerName}'."
            )
            return
        }

        val clientName = apiKeyProperties.findClientByApiKey(rawKey)
        if (clientName == null) {
            problemSupport.writeUnauthorized(
                request = request,
                response = response,
                detail = "Invalid API key."
            )
            return
        }

        val authorities = listOf(
            SimpleGrantedAuthority("ROLE_REPORT_VIEWER"),
            SimpleGrantedAuthority("ROLE_USER")
        )
        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken(clientName, null, authorities)

        filterChain.doFilter(request, response)
    }
}
