package com.allica.customermanagement.user

import org.springframework.data.r2dbc.repository.Modifying
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import org.springframework.data.repository.query.Param
import java.util.UUID

/** Reactive repository for [AppUser] entities, keyed by [UUID]. */
interface AppUserRepository : CoroutineCrudRepository<AppUser, UUID> {
    /**
     * Finds a user by their username.
     *
     * @param username the username to look up.
     * @return the matching user, or `null` if none exists.
     */
    suspend fun findByUsername(username: String): AppUser?

    /**
     * Updates the stored password hash for a single user.
     *
     * @param id the id of the user to update.
     * @param passwordHash the new BCrypt password hash.
     * @return the number of rows affected (1 if the user was updated, 0 otherwise).
     */
    @Modifying
    @Query("UPDATE users SET password_hash = :passwordHash WHERE id = :id")
    suspend fun updatePasswordHash(@Param("id") id: UUID, @Param("passwordHash") passwordHash: String): Int
}
