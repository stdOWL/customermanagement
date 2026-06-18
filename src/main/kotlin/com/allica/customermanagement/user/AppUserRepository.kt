package com.allica.customermanagement.user

import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import java.util.UUID

interface AppUserRepository : CoroutineCrudRepository<AppUser, UUID> {
    suspend fun findByUsername(username: String): AppUser?
}
