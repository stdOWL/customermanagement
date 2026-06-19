package com.allica.customermanagement.customer

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CustomerServiceTest {

    private val repository = mockk<CustomerRepository>()
    private val template = mockk<R2dbcEntityTemplate>()
    private val service = CustomerService(repository, template)

    private fun customer(email: String = "jane@example.com", id: UUID = UUID.randomUUID()): Customer {
        val now = LocalDateTime.now()
        return Customer(
            id = id,
            firstName = "Jane",
            lastName = "Doe",
            email = email,
            phone = "123",
            createdBy = "creator",
            createdAt = now,
            lastModifiedBy = "creator",
            updatedAt = now,
            version = 0,
        )
    }

    private fun request(email: String = "jane@example.com") = CustomerRequest("Jane", "Doe", email, "123")

    @Test
    fun `create saves a new customer when the email is free`() = runTest {
        coEvery { repository.existsByEmail("jane@example.com") } returns false
        coEvery { repository.save(any()) } answers { firstArg() }

        val result = service.create(request())

        assertEquals("jane@example.com", result.email)
        assertEquals("Jane", result.firstName)
        coVerify { repository.save(any()) }
    }

    @Test
    fun `create rejects a duplicate email with 409`() = runTest {
        coEvery { repository.existsByEmail("jane@example.com") } returns true

        val ex = assertFailsWith<ResponseStatusException> { service.create(request()) }

        assertEquals(HttpStatus.CONFLICT, ex.statusCode)
        coVerify(exactly = 0) { repository.save(any()) }
    }

    @Test
    fun `create translates a unique-constraint violation to 409`() = runTest {
        coEvery { repository.existsByEmail(any()) } returns false
        coEvery { repository.save(any()) } throws
            org.springframework.dao.DataIntegrityViolationException("duplicate email")

        val ex = assertFailsWith<ResponseStatusException> { service.create(request()) }
        assertEquals(HttpStatus.CONFLICT, ex.statusCode)
    }

    @Test
    fun `get returns the customer when present`() = runTest {
        val existing = customer()
        coEvery { repository.findById(existing.id) } returns existing

        assertEquals(existing.id, service.get(existing.id).id)
    }

    @Test
    fun `get throws 404 when missing`() = runTest {
        val id = UUID.randomUUID()
        coEvery { repository.findById(id) } returns null

        val ex = assertFailsWith<ResponseStatusException> { service.get(id) }
        assertEquals(HttpStatus.NOT_FOUND, ex.statusCode)
    }

    @Test
    fun `update changes fields and preserves the created timestamp`() = runTest {
        val existing = customer(email = "old@example.com")
        coEvery { repository.findById(existing.id) } returns existing
        coEvery { repository.existsByEmail("new@example.com") } returns false
        coEvery { repository.save(any()) } answers { firstArg() }

        val result = service.update(existing.id, request(email = "new@example.com"))

        assertEquals("new@example.com", result.email)
        assertEquals(existing.createdAt, result.createdAt)
    }

    @Test
    fun `update throws 404 when missing`() = runTest {
        val id = UUID.randomUUID()
        coEvery { repository.findById(id) } returns null

        assertFailsWith<ResponseStatusException> { service.update(id, request()) }
    }

    @Test
    fun `update rejects changing to an email already taken`() = runTest {
        val existing = customer(email = "old@example.com")
        coEvery { repository.findById(existing.id) } returns existing
        coEvery { repository.existsByEmail("taken@example.com") } returns true

        val ex = assertFailsWith<ResponseStatusException> {
            service.update(existing.id, request(email = "taken@example.com"))
        }
        assertEquals(HttpStatus.CONFLICT, ex.statusCode)
    }

    @Test
    fun `delete removes an existing customer`() = runTest {
        val id = UUID.randomUUID()
        coEvery { repository.existsById(id) } returns true
        coEvery { repository.deleteById(id) } returns Unit

        service.delete(id)

        coVerify { repository.deleteById(id) }
    }

    @Test
    fun `delete throws 404 when missing`() = runTest {
        val id = UUID.randomUUID()
        coEvery { repository.existsById(id) } returns false

        assertFailsWith<ResponseStatusException> { service.delete(id) }
        coVerify(exactly = 0) { repository.deleteById(id) }
    }
}
