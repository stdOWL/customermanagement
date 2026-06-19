package com.allica.customermanagement.customer

import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import java.util.UUID

/**
 * Coroutine-based Spring Data repository for [Customer] persistence operations.
 */
interface CustomerRepository : CoroutineCrudRepository<Customer, UUID> {
    /**
     * Checks whether a customer with the given email already exists.
     *
     * @param email the email address to look for.
     * @return true if a customer with that email exists, false otherwise.
     */
    suspend fun existsByEmail(email: String): Boolean
}
