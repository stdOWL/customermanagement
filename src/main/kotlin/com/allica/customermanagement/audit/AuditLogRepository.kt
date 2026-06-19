package com.allica.customermanagement.audit

import kotlinx.coroutines.flow.Flow
import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import java.util.UUID

/**
 * Coroutine-based Spring Data repository for [AuditLog] persistence operations.
 */
interface AuditLogRepository : CoroutineCrudRepository<AuditLog, Long> {
    /**
     * Streams the audit entries for a given entity in chronological (ascending id) order.
     *
     * @param entityId identifier of the entity whose audit trail is requested.
     * @return a [Flow] of matching audit entries ordered by ascending id.
     */
    fun findByEntityIdOrderByIdAsc(entityId: UUID): Flow<AuditLog>
}
