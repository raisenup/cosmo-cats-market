package com.cosmocats.marketplace.security

import com.cosmocats.marketplace.api.ProblemDetails
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper

@Component
class SecurityProblemSupport(
    private val objectMapper: ObjectMapper
) : AuthenticationEntryPoint, AccessDeniedHandler {

    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException
    ) {
        writeUnauthorized(
            request = request,
            response = response,
            detail = "Valid authentication credentials are required to access this resource."
        )
    }

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException
    ) {
        writeProblem(
            request = request,
            response = response,
            status = HttpStatus.FORBIDDEN,
            type = "https://cosmo-cats.market/errors/forbidden",
            title = "Access denied",
            detail = "You do not have sufficient permissions to perform this action."
        )
    }

    fun writeUnauthorized(
        request: HttpServletRequest,
        response: HttpServletResponse,
        detail: String
    ) {
        writeProblem(
            request = request,
            response = response,
            status = HttpStatus.UNAUTHORIZED,
            type = "https://cosmo-cats.market/errors/unauthorized",
            title = "Authentication failed",
            detail = detail
        )
    }

    private fun writeProblem(
        request: HttpServletRequest,
        response: HttpServletResponse,
        status: HttpStatus,
        type: String,
        title: String,
        detail: String
    ) {
        response.status = status.value()
        response.contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        val body = ProblemDetails(
            type = type,
            title = title,
            status = status.value(),
            detail = detail,
            instance = request.requestURI
        )
        objectMapper.writeValue(response.outputStream, body)
    }
}
