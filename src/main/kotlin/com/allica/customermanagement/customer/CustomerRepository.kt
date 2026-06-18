package com.allica.customermanagement.customer

import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import java.util.UUID

interface CustomerRepository : CoroutineCrudRepository<Customer, UUID> {
    suspend fun existsByEmail(email: String): Boolean
}
