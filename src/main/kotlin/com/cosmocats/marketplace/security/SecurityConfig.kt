package com.cosmocats.marketplace.security

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.core.annotation.Order
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(ApiKeyProperties::class)
@Profile("!no-auth")
class SecurityConfig(
    private val apiKeyProperties: ApiKeyProperties,
    private val problemSupport: SecurityProblemSupport
) {
    @Bean
    @Order(1)
    fun apiKeySecurityFilterChain(http: HttpSecurity): SecurityFilterChain = http
        .securityMatcher("/api/v1/orders/reports/**")
        .csrf { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .exceptionHandling {
            it.authenticationEntryPoint(problemSupport)
            it.accessDeniedHandler(problemSupport)
        }
        .addFilterBefore(
            ApiKeyAuthenticationFilter(apiKeyProperties, problemSupport),
            UsernamePasswordAuthenticationFilter::class.java
        )
        .authorizeHttpRequests { it.anyRequest().authenticated() }
        .build()

    @Bean
    @Order(2)
    fun oauth2SecurityFilterChain(http: HttpSecurity): SecurityFilterChain = http
        .csrf { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .exceptionHandling {
            it.authenticationEntryPoint(problemSupport)
            it.accessDeniedHandler(problemSupport)
        }
        .authorizeHttpRequests {
            it.requestMatchers("/error").permitAll()
            it.anyRequest().authenticated()
        }
        .oauth2ResourceServer { oauth2 ->
            oauth2.authenticationEntryPoint(problemSupport)
            oauth2.accessDeniedHandler(problemSupport)
            oauth2.jwt { jwt ->
                jwt.jwtAuthenticationConverter(CosmoJwtAuthenticationConverter())
            }
        }
        .build()
}
