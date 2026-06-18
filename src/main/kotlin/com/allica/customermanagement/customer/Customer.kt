package com.allica.customermanagement.customer

import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Version
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.time.LocalDateTime
import java.util.UUID

@Table("customers")
data class Customer(
    @Id
    val id: UUID,
    @Column("first_name")
    val firstName: String,
    @Column("last_name")
    val lastName: String,
    val email: String,
    val phone: String?,
    @Column("created_at")
    val createdAt: LocalDateTime,
    @Column("updated_at")
    val updatedAt: LocalDateTime,
    // Null version marks the entity as new (drives INSERT vs UPDATE) and gives optimistic locking.
    @Version
    val version: Long? = null,
)
