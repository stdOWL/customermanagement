package com.allica.customermanagement

import com.allica.customermanagement.auth.LoginRequest
import com.allica.customermanagement.auth.LoginResponse
import com.allica.customermanagement.user.AppUserRepository
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient

@SpringBootTest
@AutoConfigureWebTestClient
class PasswordChangeIntegrationTest {

    @Autowired
    lateinit var client: WebTestClient

    @Autowired
    lateinit var users: AppUserRepository

    private fun token(username: String, password: String): String =
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest(username, password))
            .exchange()
            .expectStatus().isOk
            .expectBody(LoginResponse::class.java)
            .returnResult().responseBody!!.accessToken

    private fun changePassword(token: String, current: String, new: String) =
        client.post().uri("/api/auth/change-password")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("currentPassword" to current, "newPassword" to new))
            .exchange()

    private fun loginStatus(username: String, password: String) =
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest(username, password))
            .exchange()

    // Restores the user's original password hash afterward, so the shared in-memory DB
    // (Flyway migrates it once per test JVM) isn't left mutated for the other suites.
    private fun withRestoredPassword(username: String, block: () -> Unit) {
        val original = runBlocking { users.findByUsername(username)!! }
        try {
            block()
        } finally {
            runBlocking { users.updatePasswordHash(original.id, original.passwordHash) }
        }
    }

    @Test
    fun `a user can change their own password`() = withRestoredPassword("user") {
        val token = token("user", "user123")
        changePassword(token, current = "user123", new = "user-new-pass-1").expectStatus().isNoContent

        loginStatus("user", "user123").expectStatus().isUnauthorized       // old password rejected
        loginStatus("user", "user-new-pass-1").expectStatus().isOk         // new password works
    }

    @Test
    fun `an admin can change their own password`() = withRestoredPassword("admin") {
        val token = token("admin", "admin123")
        changePassword(token, current = "admin123", new = "admin-new-pass-1").expectStatus().isNoContent

        loginStatus("admin", "admin123").expectStatus().isUnauthorized
        loginStatus("admin", "admin-new-pass-1").expectStatus().isOk
    }

    @Test
    fun `change with a wrong current password is rejected`() {
        val token = token("user", "user123")
        changePassword(token, current = "not-my-password", new = "user-new-pass-1").expectStatus().isBadRequest
    }

    @Test
    fun `new password must satisfy the length policy`() {
        val token = token("user", "user123")
        changePassword(token, current = "user123", new = "short").expectStatus().isBadRequest
    }

    @Test
    fun `new password must differ from the current one`() {
        val token = token("user", "user123")
        changePassword(token, current = "same-pass-123", new = "same-pass-123").expectStatus().isBadRequest
    }

    @Test
    fun `change password requires authentication`() {
        client.post().uri("/api/auth/change-password")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("currentPassword" to "whatever", "newPassword" to "whatever123"))
            .exchange()
            .expectStatus().isUnauthorized
    }
}
