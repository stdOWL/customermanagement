package com.allica.customermanagement

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.web.reactive.server.WebTestClient

// Real server: CORS preflight is processed by the live filter chain (the MOCK WebTestClient
// short-circuits OPTIONS differently).
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CorsIntegrationTest {

    @Autowired
    lateinit var client: WebTestClient

    @Test
    fun `preflight from the configured dev origin is allowed`() {
        client.options().uri("/api/customers")
            .header("Origin", "http://localhost:5173")
            .header("Access-Control-Request-Method", "GET")
            .exchange()
            .expectStatus().isOk
            .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5173")
    }

    @Test
    fun `preflight from a disallowed origin gets no allow-origin header`() {
        client.options().uri("/api/customers")
            .header("Origin", "http://evil.example.com")
            .header("Access-Control-Request-Method", "GET")
            .exchange()
            .expectHeader().doesNotExist("Access-Control-Allow-Origin")
    }
}
