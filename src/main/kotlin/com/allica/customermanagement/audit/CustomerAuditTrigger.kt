package com.allica.customermanagement.audit

import org.h2.api.Trigger
import java.sql.Connection
import java.sql.Timestamp

/**
 * H2 trigger that records an [audit_log] row whenever a customer is updated or deleted.
 *
 * The actor is read from the row's `last_modified_by` column (stamped by Spring Data
 * auditing). For a delete this is therefore the row's last modifier; attributing a delete
 * to a distinct deleter at the DB layer would use a per-transaction database user
 * (e.g. Postgres `SET LOCAL app.user` + `current_setting()` read inside the trigger).
 */
class CustomerAuditTrigger : Trigger {

    private var action = "UPDATE"
    private var idIndex = -1
    private var actorIndex = -1

    override fun init(
        conn: Connection,
        schemaName: String,
        triggerName: String,
        tableName: String,
        before: Boolean,
        type: Int,
    ) {
        action = if (type and Trigger.DELETE != 0) "DELETE" else "UPDATE"
        conn.prepareStatement("""SELECT * FROM "$schemaName"."$tableName" WHERE 1 = 0""").use { ps ->
            ps.executeQuery().use { rs ->
                val meta = rs.metaData
                for (i in 1..meta.columnCount) {
                    when (meta.getColumnName(i).lowercase()) {
                        "id" -> idIndex = i - 1
                        "last_modified_by" -> actorIndex = i - 1
                    }
                }
            }
        }
    }

    override fun fire(conn: Connection, oldRow: Array<Any?>?, newRow: Array<Any?>?) {
        val row = newRow ?: oldRow ?: return
        val performedBy = (row.getOrNull(actorIndex) as? String) ?: "system"
        conn.prepareStatement(
            "INSERT INTO audit_log (action, entity_type, entity_id, performed_by, performed_at) " +
                "VALUES (?, 'CUSTOMER', ?, ?, ?)",
        ).use { ps ->
            ps.setString(1, action)
            ps.setObject(2, row[idIndex])
            ps.setString(3, performedBy)
            ps.setTimestamp(4, Timestamp(System.currentTimeMillis()))
            ps.executeUpdate()
        }
    }

    override fun close() {}

    override fun remove() {}
}
