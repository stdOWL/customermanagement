package com.allica.customermanagement.ratelimit

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.mock.http.server.reactive.MockServerHttpRequest
import org.springframework.mock.web.server.MockServerWebExchange
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Mono
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RateLimitWebFilterTest {

    private val properties = RateLimitProperties()

    private fun limiterReturning(result: Mono<ConsumeResult>) = object : RateLimiter {
        override fun tryConsume(key: String, capacity: Long, refillPeriod: Duration) = result
    }

    @Test
    fun `proceeds when the limiter allows the request`() {
        val filter = RateLimitWebFilter(
            limiterReturning(Mono.just(ConsumeResult(allowed = true, remaining = 9, retryAfterSeconds = 0))),
            properties,
        )
        val exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/me"))
        var chainCalled = false
        val chain = WebFilterChain { _ ->
            chainCalled = true
            Mono.empty()
        }

        filter.filter(exchange, chain).block()

        assertTrue(chainCalled)
        assertEquals("9", exchange.response.headers.getFirst("X-RateLimit-Remaining"))
    }

    @Test
    fun `returns 429 with Retry-After when the limit is exceeded`() {
        val filter = RateLimitWebFilter(
            limiterReturning(Mono.just(ConsumeResult(allowed = false, remaining = 0, retryAfterSeconds = 42))),
            properties,
        )
        val exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/me"))
        val chain = WebFilterChain { _ -> Mono.empty<Void>() }

        filter.filter(exchange, chain).block()

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exchange.response.statusCode)
        assertEquals("42", exchange.response.headers.getFirst("Retry-After"))
    }

    @Test
    fun `fails open when the limiter backend errors`() {
        val filter = RateLimitWebFilter(
            limiterReturning(Mono.error(RuntimeException("backend down"))),
            properties,
        )
        val exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/me"))
        var chainCalled = false
        val chain = WebFilterChain { _ ->
            chainCalled = true
            Mono.empty()
        }

        filter.filter(exchange, chain).block()

        assertTrue(chainCalled, "request should proceed when the limiter is unavailable")
    }

    @Test
    fun `skips excluded paths without consulting the limiter`() {
        val filter = RateLimitWebFilter(
            limiterReturning(Mono.error(AssertionError("limiter must not be called for excluded paths"))),
            properties,
        )
        val exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/v3/api-docs"))
        var chainCalled = false
        val chain = WebFilterChain { _ ->
            chainCalled = true
            Mono.empty()
        }

        filter.filter(exchange, chain).block()

        assertTrue(chainCalled)
    }
}
