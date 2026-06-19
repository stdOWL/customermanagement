package com.allica.customermanagement.ratelimit

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.core.Ordered
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.server.reactive.ServerHttpRequest
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.WebFilter
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Mono

/**
 * Per-IP rate limiting. Runs before Spring Security (so abusive traffic is rejected early)
 * and applies a strict limit to the auth endpoints and a looser one to everything else.
 * Disabled when `ratelimit.enabled` is false; fails open if the limiter backend is down.
 */
@Component
@ConditionalOnProperty(prefix = "ratelimit", name = ["enabled"], havingValue = "true", matchIfMissing = true)
class RateLimitWebFilter(
    private val rateLimiter: RateLimiter,
    private val properties: RateLimitProperties,
) : WebFilter, Ordered {

    private val log = LoggerFactory.getLogger(javaClass)

    /** Orders this filter just ahead of Spring Security so abusive traffic is rejected early. */
    override fun getOrder(): Int = SECURITY_FILTER_ORDER - 10

    /**
     * Applies per-IP rate limiting to the request. Excluded paths (docs, health, etc.) pass
     * straight through; auth endpoints use the strict tier and everything else the general tier.
     * On success the request continues with an `X-RateLimit-Remaining` header; when the limit is
     * exceeded it short-circuits with a 429 problem-detail response and a `Retry-After` header.
     * If the limiter backend errors, the filter fails open and lets the request through so an
     * unavailable backend does not take the API down.
     *
     * @return a [Mono] completing when the request has been handled or rejected.
     */
    override fun filter(exchange: ServerWebExchange, chain: WebFilterChain): Mono<Void> {
        val path = exchange.request.path.value()
        if (EXCLUDED_PREFIXES.any(path::startsWith)) {
            return chain.filter(exchange)
        }

        val isAuth = path.startsWith("/api/auth/")
        val tier = if (isAuth) properties.auth else properties.general
        val key = (if (isAuth) "auth:" else "general:") + clientIp(exchange.request)

        return rateLimiter.tryConsume(key, tier.capacity, tier.refillPeriod)
            .flatMap { result ->
                val response = exchange.response
                response.headers.add("X-RateLimit-Remaining", result.remaining.coerceAtLeast(0).toString())
                if (result.allowed) {
                    chain.filter(exchange)
                } else {
                    response.statusCode = HttpStatus.TOO_MANY_REQUESTS
                    response.headers.add("Retry-After", result.retryAfterSeconds.toString())
                    response.headers.contentType = MediaType.APPLICATION_PROBLEM_JSON
                    val body = """{"type":"about:blank","title":"Too Many Requests","status":429,""" +
                        """"detail":"Rate limit exceeded. Please retry later."}"""
                    val buffer = response.bufferFactory().wrap(body.toByteArray(Charsets.UTF_8))
                    response.writeWith(Mono.just(buffer))
                }
            }
            .onErrorResume { error ->
                // Don't take the API down if the rate-limit backend is unavailable.
                log.warn("Rate limiter unavailable, allowing request: {}", error.message)
                chain.filter(exchange)
            }
    }

    private fun clientIp(request: ServerHttpRequest): String {
        // X-Forwarded-For is client-controlled, so only trust it behind a known proxy;
        // otherwise an attacker could rotate it to dodge the per-IP limit.
        if (properties.trustForwardedFor) {
            val forwardedFor = request.headers.getFirst("X-Forwarded-For")
            if (!forwardedFor.isNullOrBlank()) {
                return forwardedFor.substringBefore(",").trim()
            }
        }
        return request.remoteAddress?.address?.hostAddress ?: "unknown"
    }

    companion object {
        // Spring Security's WebFilterChainProxy runs at order -100; stay just ahead of it.
        private const val SECURITY_FILTER_ORDER = -100
        private val EXCLUDED_PREFIXES = listOf("/v3/api-docs", "/swagger-ui", "/webjars", "/actuator")
    }
}
