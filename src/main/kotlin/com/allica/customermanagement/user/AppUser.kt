package com.allica.customermanagement.user

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.util.UUID

enum class Role { USER, ADMIN }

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
