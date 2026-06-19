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

    /**
     * Initialises the trigger, determining the action type and locating the `id` and
     * `last_modified_by` column positions from the table metadata.
     *
     * @param conn the database connection.
     * @param schemaName the schema of the triggering table.
     * @param triggerName the name of this trigger.
     * @param tableName the name of the triggering table.
     * @param before true if the trigger fires before the operation.
     * @param type bit mask of the operation types this trigger handles.
     */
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

    /**
     * Fires on the customer change, inserting a corresponding `audit_log` row attributed to the
     * row's `last_modified_by` value (falling back to `system` when absent).
     *
     * @param conn the database connection.
     * @param oldRow the row values before the operation, or null for inserts.
     * @param newRow the row values after the operation, or null for deletes.
     */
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

    /** Releases any resources held by the trigger; no-op for this implementation. */
    override fun close() {}

    /** Invoked when the trigger is dropped from the database; no-op for this implementation. */
    override fun remove() {}
}
