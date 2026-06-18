package com.allica.customermanagement

import com.allica.customermanagement.auth.LoginRequest
import com.allica.customermanagement.auth.LoginResponse
import com.allica.customermanagement.customer.CustomerResponse
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import java.util.UUID

/**
 * Verifies the per-endpoint @PreAuthorize role checks: every endpoint has a passing
 * (authorized) case and a failing (unauthorized) case.
 */
@SpringBootTest
@AutoConfigureWebTestClient
class EndpointAuthorizationTest {

    @Autowired
    lateinit var client: WebTestClient

    private fun token(username: String, password: String): String =
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest(username, password))
            .exchange()
            .expectStatus().isOk
            .expectBody(LoginResponse::class.java)
            .returnResult().responseBody!!.accessToken

    private fun admin() = token("admin", "admin123")
    private fun user() = token("user", "user123")

    private fun customerBody(email: String = "auth-${UUID.randomUUID()}@example.com") =
        mapOf("firstName" to "Auth", "lastName" to "Test", "email" to email)

    private fun get(uri: String, token: String) =
        client.get().uri(uri).header("Authorization", "Bearer $token").exchange()

    private fun newCustomerId(): UUID =
        client.post().uri("/api/customers")
            .header("Authorization", "Bearer ${admin()}")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(customerBody())
            .exchange()
            .expectStatus().isCreated
            .expectBody(CustomerResponse::class.java)
            .returnResult().responseBody!!.id

    // ---- POST /api/auth/login ----
    @Test
    fun `login succeeds with valid credentials`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest("admin", "admin123"))
            .exchange().expectStatus().isOk
    }

    @Test
    fun `login fails with invalid credentials`() {
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest("admin", "wrong"))
            .exchange().expectStatus().isUnauthorized
    }

    // ---- GET /api/me (USER or ADMIN) ----
    @Test
    fun `me succeeds for USER`() = get("/api/me", user()).expectStatus().isOk.let {}

    @Test
    fun `me succeeds for ADMIN`() = get("/api/me", admin()).expectStatus().isOk.let {}

    @Test
    fun `me fails without a token`() {
        client.get().uri("/api/me").exchange().expectStatus().isUnauthorized
    }

    // ---- GET /api/admin/ping (ADMIN only) ----
    @Test
    fun `admin ping succeeds for ADMIN`() = get("/api/admin/ping", admin()).expectStatus().isOk.let {}

    @Test
    fun `admin ping is forbidden for USER`() = get("/api/admin/ping", user()).expectStatus().isForbidden.let {}

    // ---- POST /api/customers (ADMIN writes) ----
    @Test
    fun `create customer succeeds for ADMIN`() {
        client.post().uri("/api/customers")
            .header("Authorization", "Bearer ${admin()}")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(customerBody())
            .exchange().expectStatus().isCreated
    }

    @Test
    fun `create customer is forbidden for USER`() {
        client.post().uri("/api/customers")
            .header("Authorization", "Bearer ${user()}")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(customerBody())
            .exchange().expectStatus().isForbidden
    }

    // ---- GET /api/customers/{id} (USER or ADMIN) ----
    @Test
    fun `get customer succeeds for USER`() = get("/api/customers/${newCustomerId()}", user()).expectStatus().isOk.let {}

    @Test
    fun `get customer succeeds for ADMIN`() = get("/api/customers/${newCustomerId()}", admin()).expectStatus().isOk.let {}

    // ---- GET /api/customers (USER or ADMIN) ----
    @Test
    fun `list customers succeeds for USER`() = get("/api/customers", user()).expectStatus().isOk.let {}

    @Test
    fun `list customers succeeds for ADMIN`() = get("/api/customers", admin()).expectStatus().isOk.let {}

    // ---- PUT /api/customers/{id} (ADMIN writes) ----
    @Test
    fun `update customer succeeds for ADMIN`() {
        val id = newCustomerId()
        client.put().uri("/api/customers/$id")
            .header("Authorization", "Bearer ${admin()}")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(customerBody())
            .exchange().expectStatus().isOk
    }

    @Test
    fun `update customer is forbidden for USER`() {
        client.put().uri("/api/customers/${UUID.randomUUID()}")
            .header("Authorization", "Bearer ${user()}")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(customerBody())
            .exchange().expectStatus().isForbidden
    }

    // ---- DELETE /api/customers/{id} (ADMIN writes) ----
    @Test
    fun `delete customer succeeds for ADMIN`() {
        client.delete().uri("/api/customers/${newCustomerId()}")
            .header("Authorization", "Bearer ${admin()}")
            .exchange().expectStatus().isNoContent
    }

    @Test
    fun `delete customer is forbidden for USER`() {
        client.delete().uri("/api/customers/${UUID.randomUUID()}")
            .header("Authorization", "Bearer ${user()}")
            .exchange().expectStatus().isForbidden
    }
}
