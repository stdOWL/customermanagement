package com.allica.customermanagement.security

import com.allica.customermanagement.ratelimit.RateLimitProperties
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.convert.converter.Converter
import org.springframework.http.HttpMethod
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.reactive.CorsConfigurationSource
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource
import reactor.core.publisher.Mono
import java.nio.charset.StandardCharsets
import javax.crypto.spec.SecretKeySpec

/**
 * Central WebFlux security configuration. Wires up stateless JWT resource-server
 * authentication, declares the publicly accessible endpoints, and enables method-level
 * authorization (`@PreAuthorize`).
 */
@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
@EnableConfigurationProperties(JwtProperties::class, RateLimitProperties::class)
class SecurityConfig {

    /**
     * Builds the security filter chain: disables session-based mechanisms (CSRF, basic, form
     * login, logout), permits the login endpoint plus API docs and health checks, requires
     * authentication for everything else, and validates bearer JWTs via the resource server.
     *
     * @param jwtDecoder the decoder used to verify incoming bearer tokens.
     * @return the configured filter chain.
     */
    @Bean
    fun securityWebFilterChain(
        http: ServerHttpSecurity,
        jwtDecoder: ReactiveJwtDecoder,
        corsConfigurationSource: CorsConfigurationSource,
    ): SecurityWebFilterChain {
        http
            .csrf { it.disable() }
            .cors { it.configurationSource(corsConfigurationSource) }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .logout { it.disable() }
            .authorizeExchange {
                it.pathMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                it.pathMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs",
                    "/v3/api-docs/**",
                    "/webjars/**",
                    "/actuator/health",
                    "/actuator/health/**",
                ).permitAll()
                // Static assets of the bundled SPA (navigation routes are rewritten to
                // /index.html by SpaWebFilter before this runs).
                it.pathMatchers(
                    HttpMethod.GET,
                    "/",
                    "/index.html",
                    "/assets/**",
                    "/vite.svg",
                    "/favicon.ico",
                ).permitAll()
                // Per-endpoint role checks live on the controllers via @PreAuthorize.
                it.anyExchange().authenticated()
            }
            .oauth2ResourceServer { resourceServer ->
                resourceServer.jwt { jwt ->
                    jwt.jwtDecoder(jwtDecoder)
                    jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())
                }
            }
        return http.build()
    }

    /**
     * Creates the reactive JWT decoder for HS256-signed tokens. Beyond the default signature
     * and expiry checks, it also enforces that the `iss` claim matches the configured issuer.
     *
     * @return a decoder that validates signature, expiry, and issuer.
     */
    @Bean
    fun reactiveJwtDecoder(properties: JwtProperties): ReactiveJwtDecoder {
        val key = SecretKeySpec(properties.secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        val decoder = NimbusReactiveJwtDecoder.withSecretKey(key)
            .macAlgorithm(MacAlgorithm.HS256)
            .build()
        // Enforce the issuer we mint, on top of the default signature + expiry validation.
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer))
        return decoder
    }

    /** Provides the BCrypt password encoder used for hashing and verifying user passwords. */
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    /**
     * CORS policy for the browser SPA. Allowed origins come from `cors.allowed-origins`
     * (defaulting to the Vite dev server). Auth is via the Authorization header, not cookies,
     * so credentials are not allowed.
     *
     * @param allowedOrigins the exact browser origins permitted to call the API.
     * @return the CORS configuration source applied to every path.
     */
    @Bean
    fun corsConfigurationSource(
        @Value("\${cors.allowed-origins:http://localhost:5173}") allowedOrigins: List<String>,
    ): CorsConfigurationSource {
        val config = CorsConfiguration().apply {
            this.allowedOrigins = allowedOrigins
            allowedMethods = listOf("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
            allowedHeaders = listOf("Authorization", "Content-Type")
            allowCredentials = false
            maxAge = 3600
        }
        return UrlBasedCorsConfigurationSource().apply { registerCorsConfiguration("/**", config) }
    }

    /** Maps the JWT `roles` claim (e.g. ["ADMIN"]) to Spring authorities (ROLE_ADMIN). */
    private fun jwtAuthenticationConverter(): Converter<Jwt, out Mono<out AbstractAuthenticationToken>> {
        val authorities = JwtGrantedAuthoritiesConverter().apply {
            setAuthorityPrefix("ROLE_")
            setAuthoritiesClaimName("roles")
        }
        val converter = JwtAuthenticationConverter().apply {
            setJwtGrantedAuthoritiesConverter(authorities)
        }
        return ReactiveJwtAuthenticationConverterAdapter(converter)
    }
}
