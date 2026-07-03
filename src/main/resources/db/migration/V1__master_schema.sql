-- Master database schema (multitenancy_master)
CREATE TABLE IF NOT EXISTS tenant_databases (
    id                BIGSERIAL PRIMARY KEY,
    tenant_id         BIGINT NOT NULL UNIQUE,
    db_name           VARCHAR(128) NOT NULL,
    db_username       VARCHAR(128) NOT NULL,
    db_password       VARCHAR(256) NOT NULL,
    maximum_pool_size INT DEFAULT 5,
    minimum_idle      INT DEFAULT 2,
    status            VARCHAR(32) NOT NULL DEFAULT 'CREATED'
);
