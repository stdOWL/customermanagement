package com.allica.customermanagement

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.reactive.server.WebTestClient

@SpringBootTest
@AutoConfigureWebTestClient
@TestPropertySource(
    properties = [
        "ratelimit.enabled=true",
        "ratelimit.trust-forwarded-for=true",
        "ratelimit.auth.capacity=3",
        "ratelimit.auth.refill-period=1m",
        "ratelimit.general.capacity=5",
        "ratelimit.general.refill-period=1m",
    ],
)
class RateLimitIntegrationTest {

    @Autowired
    lateinit var client: WebTestClient

    @Test
    fun `auth endpoint returns 429 once the auth limit is exceeded`() {
        // The configured capacity is 3 — the first three attempts are allowed through
        // (and rejected by auth as 401), the fourth is blocked by the rate limiter.
        repeat(3) {
            client.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(mapOf("username" to "admin", "password" to "wrong"))
                .exchange()
                .expectStatus().isUnauthorized
        }

        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("username" to "admin", "password" to "wrong"))
            .exchange()
            .expectStatus().isEqualTo(429)
            .expectHeader().exists("Retry-After")
    }

    @Test
    fun `general endpoints return 429 once the general limit is exceeded`() {
        // Capacity is 5 for the general tier (separate bucket from the auth tier).
        repeat(5) {
            client.get().uri("/api/me")
                .exchange()
                .expectStatus().isUnauthorized
        }

        client.get().uri("/api/me")
            .exchange()
            .expectStatus().isEqualTo(429)
    }

    @Test
    fun `documentation endpoints are not rate limited`() {
        // /v3/api-docs is excluded, so hitting it beyond the general capacity stays 200.
        repeat(8) {
            client.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk
        }
    }

    @Test
    fun `rate limiting is tracked per client IP via X-Forwarded-For`() {
        // Exhaust the general allowance for one IP...
        repeat(5) {
            client.get().uri("/api/me")
                .header("X-Forwarded-For", "203.0.113.1")
                .exchange()
                .expectStatus().isUnauthorized
        }
        client.get().uri("/api/me")
            .header("X-Forwarded-For", "203.0.113.1")
            .exchange()
            .expectStatus().isEqualTo(429)

        // ...a different IP still has its own allowance.
        client.get().uri("/api/me")
            .header("X-Forwarded-For", "203.0.113.2")
            .exchange()
            .expectStatus().isUnauthorized
    }
}
