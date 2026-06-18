package com.allica.customermanagement.audit

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.time.LocalDateTime
import java.util.UUID

enum class AuditAction { UPDATE, DELETE }

@Table("audit_log")
data class AuditLog(
    @Id
    val id: Long? = null,
    val action: String,
    @Column("entity_type")
    val entityType: String,
    @Column("entity_id")
    val entityId: UUID,
    @Column("performed_by")
    val performedBy: String,
    @Column("performed_at")
    val performedAt: LocalDateTime,
)
