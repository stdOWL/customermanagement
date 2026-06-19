package com.allica.customermanagement.user

import org.springframework.data.r2dbc.repository.Modifying
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import org.springframework.data.repository.query.Param
import java.util.UUID

interface AppUserRepository : CoroutineCrudRepository<AppUser, UUID> {
    suspend fun findByUsername(username: String): AppUser?

    @Modifying
    @Query("UPDATE users SET password_hash = :passwordHash WHERE id = :id")
    suspend fun updatePasswordHash(@Param("id") id: UUID, @Param("passwordHash") passwordHash: String): Int
}
