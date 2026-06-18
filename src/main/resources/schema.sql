CREATE TABLE IF NOT EXISTS users (
    id            UUID         PRIMARY KEY,
    username      VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS customers (
    id         UUID         PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    email      VARCHAR(255) NOT NULL UNIQUE,
    phone            VARCHAR(30),
    created_by       VARCHAR(100) NOT NULL,
    created_at       TIMESTAMP    NOT NULL,
    last_modified_by VARCHAR(100),
    updated_at       TIMESTAMP    NOT NULL,
    version          BIGINT
);

CREATE TABLE IF NOT EXISTS audit_log (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    action       VARCHAR(20)  NOT NULL,
    entity_type  VARCHAR(50)  NOT NULL,
    entity_id    UUID         NOT NULL,
    performed_by VARCHAR(100) NOT NULL,
    performed_at TIMESTAMP    NOT NULL
);

-- DB-level audit trail: the trigger writes an audit_log row on every customer change.
CREATE TRIGGER IF NOT EXISTS trg_customers_audit_update
    AFTER UPDATE ON customers FOR EACH ROW
    CALL "com.allica.customermanagement.audit.CustomerAuditTrigger";

CREATE TRIGGER IF NOT EXISTS trg_customers_audit_delete
    AFTER DELETE ON customers FOR EACH ROW
    CALL "com.allica.customermanagement.audit.CustomerAuditTrigger";
