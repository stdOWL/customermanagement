package com.allica.customermanagement.user

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.util.UUID

/** Authorization role granted to an [AppUser]. */
enum class Role { USER, ADMIN }

/**
 * Persistent application user, mapped to the `users` table.
 *
 * @property id the primary key.
 * @property username the unique login name.
 * @property passwordHash the BCrypt hash of the user's password (column `password_hash`).
 * @property role the user's authorization role.
 * @property enabled whether the account may authenticate; disabled accounts are rejected at login.
 */
@Table("users")
data class AppUser(
    @Id
    val id: UUID,
    val username: String,
    @Column("password_hash")
    val passwordHash: String,
    val role: Role,
    val enabled: Boolean = true,
)
