package com.allica.customermanagement.customer

import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.annotation.Version
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.time.LocalDateTime
import java.util.UUID

/**
 * Persistent entity representing a customer record in the `customers` table.
 *
 * @property createdBy username that created the record; populated automatically by Spring Data R2DBC auditing.
 * @property createdAt timestamp the record was created; populated automatically by Spring Data R2DBC auditing.
 * @property lastModifiedBy username that last modified the record; populated automatically by Spring Data R2DBC auditing.
 * @property updatedAt timestamp the record was last modified; populated automatically by Spring Data R2DBC auditing.
 * @property version optimistic-locking version; a null value marks the entity as new and drives INSERT vs UPDATE.
 */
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
    // The four fields below are populated automatically by Spring Data R2DBC auditing.
    @CreatedBy
    @Column("created_by")
    val createdBy: String? = null,
    @CreatedDate
    @Column("created_at")
    val createdAt: LocalDateTime? = null,
    @LastModifiedBy
    @Column("last_modified_by")
    val lastModifiedBy: String? = null,
    @LastModifiedDate
    @Column("updated_at")
    val updatedAt: LocalDateTime? = null,
    // Null version marks the entity as new (drives INSERT vs UPDATE) and gives optimistic locking.
    @Version
    val version: Long? = null,
)
