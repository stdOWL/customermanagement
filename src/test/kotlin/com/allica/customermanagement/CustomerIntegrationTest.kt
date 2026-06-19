package com.allica.customermanagement

import com.allica.customermanagement.audit.AuditLogRepository
import com.allica.customermanagement.auth.LoginRequest
import com.allica.customermanagement.auth.LoginResponse
import com.allica.customermanagement.customer.CustomerResponse
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest
@AutoConfigureWebTestClient
class CustomerIntegrationTest {

    @Autowired
    lateinit var client: WebTestClient

    @Autowired
    lateinit var auditLog: AuditLogRepository

    private fun token(username: String, password: String): String =
        client.post().uri("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(LoginRequest(username, password))
            .exchange()
            .expectStatus().isOk
            .expectBody(LoginResponse::class.java)
            .returnResult().responseBody!!.accessToken

    private fun adminToken() = token("admin", "admin123")
    private fun userToken() = token("user", "user123")
    private fun uniqueEmail() = "c-${UUID.randomUUID()}@example.com"

    private fun createCustomer(
        token: String,
        email: String = uniqueEmail(),
        firstName: String = "Jane",
        lastName: String = "Doe",
    ): CustomerResponse =
        client.post().uri("/api/customers")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("firstName" to firstName, "lastName" to lastName, "email" to email, "phone" to "123"))
            .exchange()
            .expectStatus().isCreated
            .expectBody(CustomerResponse::class.java)
            .returnResult().responseBody!!

    @Test
    fun `admin can create and fetch a customer, with created_by stamped`() {
        val admin = adminToken()
        val created = createCustomer(admin, firstName = "Alice", lastName = "Smith")

        client.get().uri("/api/customers/${created.id}")
            .header("Authorization", "Bearer $admin")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.firstName").isEqualTo("Alice")
            .jsonPath("$.lastName").isEqualTo("Smith")
            .jsonPath("$.createdBy").isEqualTo("admin")
    }

    @Test
    fun `fetching a missing customer returns 404`() {
        client.get().uri("/api/customers/${UUID.randomUUID()}")
            .header("Authorization", "Bearer ${adminToken()}")
            .exchange()
            .expectStatus().isNotFound
    }

    @Test
    fun `creating a customer validates the request body`() {
        client.post().uri("/api/customers")
            .header("Authorization", "Bearer ${adminToken()}")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("firstName" to "", "lastName" to "Doe", "email" to "not-an-email"))
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `creating a customer rejects an address with no real domain`() {
        client.post().uri("/api/customers")
            .header("Authorization", "Bearer ${adminToken()}")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("firstName" to "Jane", "lastName" to "Doe", "email" to "test@t"))
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `a duplicate email is rejected with 409`() {
        val admin = adminToken()
        val email = uniqueEmail()
        createCustomer(admin, email = email)

        client.post().uri("/api/customers")
            .header("Authorization", "Bearer $admin")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("firstName" to "Dup", "lastName" to "Licate", "email" to email))
            .exchange()
            .expectStatus().isEqualTo(409)
    }

    @Test
    fun `search filters, paginates and sorts`() {
        val admin = adminToken()
        val marker = "mk${UUID.randomUUID().toString().take(8)}"
        repeat(3) { i ->
            createCustomer(admin, email = uniqueEmail(), firstName = "Person$i", lastName = marker)
        }

        client.get().uri("/api/customers?search=$marker&page=0&size=2&sort=firstName,asc")
            .header("Authorization", "Bearer $admin")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.totalElements").isEqualTo(3)
            .jsonPath("$.totalPages").isEqualTo(2)
            .jsonPath("$.content.length()").isEqualTo(2)
            .jsonPath("$.content[0].firstName").isEqualTo("Person0")
    }

    @Test
    fun `update and delete are written to the audit log by the DB trigger`() {
        val admin = adminToken()
        val created = createCustomer(admin)

        client.put().uri("/api/customers/${created.id}")
            .header("Authorization", "Bearer $admin")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("firstName" to "Updated", "lastName" to "Name", "email" to created.email))
            .exchange()
            .expectStatus().isOk

        client.delete().uri("/api/customers/${created.id}")
            .header("Authorization", "Bearer $admin")
            .exchange()
            .expectStatus().isNoContent

        val entries = runBlocking { auditLog.findByEntityIdOrderByIdAsc(created.id).toList() }
        assertEquals(listOf("UPDATE", "DELETE"), entries.map { it.action })
        assertTrue(entries.all { it.performedBy == "admin" }, "audit entries should be attributed to admin")
    }
}
