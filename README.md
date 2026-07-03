# Hibernate Multi-Tenancy

A standalone Spring Boot project demonstrating **DATABASE-level multi-tenancy** with Hibernate.

Each tenant gets its own PostgreSQL database. Hibernate selects the correct connection based on the active tenant context.

---

## What This Project Does

1. A **master database** (`multitenancy_master`) stores tenant metadata.
2. A **template database** (`tenant_template`) is cloned when provisioning a new tenant.
3. A REST API provisions tenants (clone from template, create role, grant privileges).
4. HTTP requests with the `X-Tenant-Id` header are routed to that tenant's database.
5. A simple `Note` entity proves data isolation — each tenant only sees its own rows.

---

## Architecture

```
HTTP Request (X-Tenant-Id: 101)
        │
        ▼
   TenantFilter  →  TenantContext (ThreadLocal)
        │
        ▼
CurrentTenantIdentifierResolver  →  tenantId = 101
        │
        ▼
MultiTenantConnectionProvider  →  HikariCP pool for tenant_101
        │
        ▼
   Hibernate JPA  →  tenant_101.notes
```

### Key Components

| Class | Role |
|-------|------|
| `TenantContext` | Holds the current tenant ID in a `ThreadLocal` |
| `TenantFilter` | Reads `X-Tenant-Id` from the request header |
| `HibernateMultiTenantConfig` | Enables `hibernate.multiTenancy=DATABASE` |
| `CurrentTenantIdentifierResolverImpl` | Resolves the active tenant for Hibernate |
| `MultiTenantConnectionProviderImpl` | Returns the JDBC connection for the tenant |
| `TenantDataSourceProvider` | Creates and caches a HikariCP pool per tenant |
| `TenantConfigService` | Loads tenant metadata from the master DB (cached) |
| `TenantProvisioningService` | Clones a new database from the template |
| `MultiTenantJpaRepository` | Runs queries against the master DB via `onMaster()` |

---

## Prerequisites

- Java 21+
- Maven 3.9+
- Docker & Docker Compose

---

## Running the Project

### 1. Start PostgreSQL

```bash
cd hibernate-multitenancy
docker compose up -d
```

This creates:

- `multitenancy_master` with the `tenant_databases` table
- `tenant_template` with the `notes` table

### 2. Start the application

```bash
mvn spring-boot:run
```

The service listens on port **8090**.

### 3. Try it out

```bash
# Provision tenant 101
curl -X POST http://localhost:8090/api/tenants/101/provision

# Provision tenant 102
curl -X POST http://localhost:8090/api/tenants/102/provision

# Create a note for tenant 101
curl -X POST http://localhost:8090/api/notes \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: 101" \
  -d '{"title":"First note","content":"tenant 101"}'

# Create a note for tenant 102
curl -X POST http://localhost:8090/api/notes \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: 102" \
  -d '{"title":"Separate note","content":"tenant 102"}'

# List notes for tenant 101
curl http://localhost:8090/api/notes -H "X-Tenant-Id: 101"

# List notes for tenant 102 (isolated data)
curl http://localhost:8090/api/notes -H "X-Tenant-Id: 102"
```

---

## Configuration Reference

### `application.yaml`

| Setting | Description |
|---------|-------------|
| `server.port` | Application port (8090) |
| `spring.datasource.url` | JDBC URL for the master database |
| `spring.datasource.username/password` | Master DB credentials |
| `spring.datasource.hikari.*` | Connection pool settings for the master DB |
| `spring.jpa.hibernate.ddl-auto: none` | Schema is created by the Docker init script |
| `spring.jpa.show-sql` | Prints SQL to the log (useful for learning) |
| `tenant-admin.host/port` | PostgreSQL host and port used during provisioning |
| `tenant-admin.username/password` | Admin user for `CREATE DATABASE` operations |

### `docker-compose.yml`

| Service | Description |
|---------|-------------|
| `postgres` | PostgreSQL 16 with master and template databases |

### `docker/init-db.sh`

Init script run on first container start:

- Creates `tenant_databases` in the master DB
- Creates `tenant_template` with the `notes` table

---

## Implementation Notes

- **DATABASE strategy**: full data isolation — each tenant has its own database.
- **Tenant 0**: reserved for the master database (metadata and provisioning).
- **Caffeine cache**: tenant metadata is cached after the first lookup.
- **HikariCP per tenant**: a dedicated pool per tenant; connections are reused.

---

## Project Structure

```
hibernate-multitenancy/
├── docker/
│   └── init-db.sh
├── docker-compose.yml
├── pom.xml
├── README.md
└── src/main/java/com/multitenancy/
    ├── config/tenant/     # Multi-tenancy core
    ├── config/db/         # DataSource and transactions
    ├── controller/
    ├── model/
    ├── repository/
    └── service/
```
