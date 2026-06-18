package com.allica.customermanagement.audit

import kotlinx.coroutines.flow.Flow
import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import java.util.UUID

interface AuditLogRepository : CoroutineCrudRepository<AuditLog, Long> {
    fun findByEntityIdOrderByIdAsc(entityId: UUID): Flow<AuditLog>
}
