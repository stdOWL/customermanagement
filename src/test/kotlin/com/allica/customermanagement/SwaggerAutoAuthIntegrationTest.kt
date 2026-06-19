package com.allica.customermanagement

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.web.reactive.server.WebTestClient

// Real server so the swagger-ui resource transformer chain (AutoAuthSwaggerIndexTransformer) runs.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SwaggerAutoAuthIntegrationTest {

    @Autowired
    lateinit var client: WebTestClient

    @Test
    fun `swagger initializer injects the login auto-auth interceptor`() {
        client.get().uri("/swagger-ui/swagger-initializer.js")
            .exchange()
            .expectStatus().isOk
            .expectBody(String::class.java)
            .value { body ->
                // The interceptor that captures the token from the login response and applies it.
                assert(body.contains("responseInterceptor")) { "responseInterceptor not injected" }
                assert(body.contains("/api/auth/login")) { "login URL check not injected" }
                assert(body.contains("authActions.authorize")) { "authorize call not injected" }
                assert(body.contains("persistAuthorization: true")) { "persistAuthorization not enabled" }
            }
    }
}
