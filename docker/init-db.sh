#!/bin/bash
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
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
EOSQL

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE DATABASE tenant_template;
EOSQL

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname tenant_template <<-EOSQL
    CREATE TABLE IF NOT EXISTS notes (
        id      BIGSERIAL PRIMARY KEY,
        title   VARCHAR(255) NOT NULL,
        content VARCHAR(2000)
    );
EOSQL
