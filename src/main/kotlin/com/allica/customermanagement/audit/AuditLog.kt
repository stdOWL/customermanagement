package com.allica.customermanagement.audit

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.time.LocalDateTime
import java.util.UUID

/**
 * Persistent entity representing a single audit-trail entry in the `audit_log` table.
 *
 * @property id auto-generated primary key; null until the row is persisted.
 * @property action the operation that was recorded (e.g. `UPDATE` or `DELETE`).
 * @property entityType the type of entity the action applied to (e.g. `CUSTOMER`).
 * @property entityId identifier of the affected entity.
 * @property performedBy username credited with the action.
 * @property performedAt timestamp at which the action was recorded.
 */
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
