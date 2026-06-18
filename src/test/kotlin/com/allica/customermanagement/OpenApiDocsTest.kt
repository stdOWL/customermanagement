package com.allica.customermanagement

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.web.reactive.server.WebTestClient

@SpringBootTest
@AutoConfigureWebTestClient
class OpenApiDocsTest {

    @Autowired
    lateinit var client: WebTestClient

    @Test
    fun `openapi docs are served without authentication`() {
        client.get().uri("/v3/api-docs")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.openapi").exists()
            .jsonPath("$.paths['/api/auth/login']").exists()
            .jsonPath("$.components.securitySchemes.bearerAuth").exists()
    }
}
