package com.allica.customermanagement

import com.allica.customermanagement.auth.LoginRequest
import com.allica.customermanagement.auth.LoginResponse
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient

@SpringBootTest
@AutoConfigureWebTestClient
class AuthIntegrationTest {

    @Autowired
    lateinit var client: WebTestClient

    private fun login(username: String, password: String): LoginResponse =
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest(username, password))
            .exchange()
            .expectStatus().isOk
            .expectBody(LoginResponse::class.java)
            .returnResult().responseBody!!

    @Test
    fun `admin can log in and receives a bearer token`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest("admin", "admin123"))
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.accessToken").isNotEmpty
            .jsonPath("$.tokenType").isEqualTo("Bearer")
            .jsonPath("$.username").isEqualTo("admin")
            .jsonPath("$.role").isEqualTo("ADMIN")
    }

    @Test
    fun `login fails with a wrong password`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest("admin", "wrong-password"))
            .exchange()
            .expectStatus().isUnauthorized
            .expectBody()
            .jsonPath("$.detail").isEqualTo("Invalid username or password")
    }

    @Test
    fun `login fails for an unknown user`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest("ghost", "whatever"))
            .exchange()
            .expectStatus().isUnauthorized
            // Identical message to the wrong-password case: never reveal which accounts exist.
            .expectBody()
            .jsonPath("$.detail").isEqualTo("Invalid username or password")
    }

    @Test
    fun `login rejects a body with missing fields`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{}")
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `login rejects a body with explicit null fields`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"username":null,"password":null}""")
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `login rejects blank credentials with 400`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("username" to "", "password" to ""))
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `me endpoint requires authentication`() {
        client.get().uri("/api/me")
            .exchange()
            .expectStatus().isUnauthorized
    }

    @Test
    fun `me endpoint returns the authenticated principal`() {
        val token = login("user", "user123").accessToken
        client.get().uri("/api/me")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.username").isEqualTo("user")
            .jsonPath("$.roles[0]").isEqualTo("USER")
    }

    @Test
    fun `admin endpoint is forbidden for a USER token`() {
        val token = login("user", "user123").accessToken
        client.get().uri("/api/admin/ping")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus().isForbidden
    }

    @Test
    fun `admin endpoint is reachable with an ADMIN token`() {
        val token = login("admin", "admin123").accessToken
        client.get().uri("/api/admin/ping")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.scope").isEqualTo("admin")
    }
}
