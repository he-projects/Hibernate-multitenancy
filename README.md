# Hibernate Multi-Tenancy

Spring Boot project where each tenant has its own PostgreSQL database. The app reads `X-Tenant-Id` from the request header and routes all JPA queries to that tenant's database automatically.

---

## Table of Contents

- [What This Project Does](#what-this-project-does)
- [Project Structure](#project-structure)
- [How It Works](#how-it-works)
  - [Databases](#databases)
  - [Reading a Note (request flow)](#reading-a-note-request-flow)
  - [Provisioning a Tenant](#provisioning-a-tenant)
  - [Routing to the Correct Database](#routing-to-the-correct-database)
  - [Writing to the Master Database](#writing-to-the-master-database)
- [API Reference](#api-reference)
- [Prerequisites](#prerequisites)
- [Running the Project](#running-the-project)
- [Configuration Reference](#configuration-reference)
- [Troubleshooting](#troubleshooting)

---

## What This Project Does

1. `multitenancy_master` — stores a registry of all provisioned tenants (`tenant_databases` table).
2. `tenant_template` — a blank database with the `notes` table; cloned when a new tenant is created.
3. `POST /api/tenants/{id}/provision` — creates `tenant_{id}`, a dedicated PostgreSQL user, and registers it in the master DB.
4. `GET/POST /api/notes` with `X-Tenant-Id` header — reads/writes notes in that tenant's own database.
5. Each tenant only sees its own notes — data lives in separate databases, not shared tables.

---

## Project Structure

```
hibernate-multitenancy/
├── docker/
│   └── 01-init.sql                 # Creates master table + template DB on first Docker start
├── docker-compose.yml              # PostgreSQL 18 container
├── pom.xml
└── src/main/
    ├── java/com/multitenancy/
    │   │
    │   ├── MultitenancyApplication.java
    │   │   └── Entry point. Enables Spring Cache.
    │   │
    │   ├── config/
    │   │   ├── CacheConfig.java
    │   │   │   └── Caffeine cache named "tenantCache" (10 min TTL, 200 entries).
    │   │   │       Caches rows from tenant_databases so we don't query master DB on every request.
    │   │   │
    │   │   ├── db/
    │   │   │   ├── DataSourceConfig.java
    │   │   │   │   └── Defines the master DataSource, JdbcTemplate, and JpaTransactionManager.
    │   │   │   │       The transaction manager syncs read-only flag into TransactionContext.
    │   │   │   └── TransactionContext.java
    │   │   │       └── ThreadLocal<Boolean> — holds whether the current transaction is read-only.
    │   │   │
    │   │   └── tenant/             ← core of the project
    │   │       ├── TenantFilter.java
    │   │       │   └── Servlet filter. Reads X-Tenant-Id header → TenantContext.set().
    │   │       │       Clears context in finally block after every request.
    │   │       │
    │   │       ├── TenantContext.java
    │   │       │   └── ThreadLocal<Long> for current tenant ID.
    │   │       │       Also has a "temp" override used by onMaster()/onTenant().
    │   │       │
    │   │       ├── HibernateMultiTenantConfig.java
    │   │       │   └── Registers connectionProvider + tenantResolver with Hibernate.
    │   │       │
    │   │       ├── CurrentTenantIdentifierResolverImpl.java
    │   │       │   └── Returns TenantContext.get() to Hibernate. Defaults to 0 (master).
    │   │       │
    │   │       ├── MultiTenantConnectionProviderImpl.java
    │   │       │   └── Hibernate calls this to get a JDBC Connection.
    │   │       │       Delegates to TenantDataSourceProvider based on tenant ID.
    │   │       │
    │   │       ├── TenantDataSourceProvider.java
    │   │       │   └── Returns master DataSource for tenant 0.
    │   │       │       For other tenants: looks up credentials in master DB,
    │   │       │       creates a HikariCP pool, caches it (1 hour, max 100 pools).
    │   │       │
    │   │       ├── TenantConfigService.java
    │   │       │   └── SELECT from tenant_databases WHERE tenant_id = ? AND status = 'CREATED'.
    │   │       │       Result is cached in tenantCache.
    │   │       │
    │   │       └── MultiTenantJpaRepository.java
    │   │           └── Base repository interface with onMaster() and onTenant() helpers
    │   │               for operations that must target a specific database.
    │   │
    │   ├── controller/
    │   │   ├── TenantController.java
    │   │   │   └── POST /api/tenants/{tenantId}/provision
    │   │   └── NoteController.java
    │   │       └── GET/POST /api/notes (tenant determined by X-Tenant-Id header)
    │   │
    │   ├── service/
    │   │   └── TenantProvisioningService.java
    │   │       └── Creates DB from template, creates role, grants privileges,
    │   │           saves row to tenant_databases via onMaster().
    │   │
    │   ├── model/
    │   │   ├── Note.java             → lives in each tenant DB (tenant_101, tenant_102, ...)
    │   │   └── TenantDatabase.java   → lives in master DB only
    │   │
    │   └── repository/
    │       ├── NoteRepository.java           → standard JpaRepository, no extra methods
    │       └── TenantDatabaseRepository.java → extends MultiTenantJpaRepository, has onMaster()
    │
    └── resources/
        ├── application.yaml
        └── db/migration/V1__master_schema.sql   # reference schema (applied by Docker init)
```

### Package roles at a glance

| Package / folder | Responsibility |
|-----------------|----------------|
| `config/tenant/` | Everything related to detecting the active tenant and picking the right database connection |
| `config/db/` | Master database setup and transaction management |
| `config/` | Shared infrastructure (cache) |
| `controller/` | REST endpoints |
| `service/` | Tenant provisioning logic (runs SQL against PostgreSQL directly) |
| `model/` | JPA entities |
| `repository/` | Spring Data JPA repositories |

---

## How It Works

### Databases

```
PostgreSQL
├── multitenancy_master
│   └── tenant_databases        ← one row per provisioned tenant
│
├── tenant_template
│   └── notes                   ← cloned when provisioning; not used at runtime
│
├── tenant_101
│   └── notes                   ← tenant 101's data
│
└── tenant_102
    └── notes                   ← tenant 102's data
```

`tenant_databases` columns:

| Column | Example | Used for |
|--------|---------|----------|
| `tenant_id` | `101` | Matches `X-Tenant-Id` header |
| `db_name` | `tenant_101` | Database name to connect to |
| `db_username` | `tenant_user_101` | PostgreSQL role |
| `db_password` | `pass_101` | Role password |
| `maximum_pool_size` | `5` | HikariCP max connections |
| `minimum_idle` | `2` | HikariCP min idle connections |
| `status` | `CREATED` | Only `CREATED` tenants are routable |

---

### Reading a Note (request flow)

Example: `GET /api/notes` with header `X-Tenant-Id: 101`

```
Client
  │  X-Tenant-Id: 101
  ▼
TenantFilter
  │  TenantContext.set(101)
  ▼
NoteController.list()
  │  noteRepository.findAll()   ← no tenant logic here
  ▼
Hibernate needs a connection
  │
  ├─ CurrentTenantIdentifierResolverImpl  →  returns 101
  │
  └─ MultiTenantConnectionProviderImpl.getConnection(101)
       │
       └─ TenantDataSourceProvider.getDataSource(101)
            │  cache miss → query master DB for credentials
            │  cache hit  → return existing HikariCP pool
            ▼
       Connection to tenant_101
  ▼
SELECT * FROM notes   ← runs against tenant_101 only
  ▼
TenantFilter finally block
  TenantContext.clear()
```

`NoteController` and `NoteRepository` contain zero tenant-aware code. Routing happens entirely inside `config/tenant/`.

---

### Provisioning a Tenant

Example: `POST /api/tenants/101/provision`

Handled by `TenantController` → `TenantProvisioningService`:

```
1. onMaster() → check if tenant 101 already exists in tenant_databases
   └─ if yes → return (idempotent)

2. Terminate connections to tenant_template
   └─ PostgreSQL requires zero active sessions on template DB

3. CREATE DATABASE "tenant_101" TEMPLATE tenant_template

4. CREATE ROLE "tenant_user_101" LOGIN PASSWORD 'pass_101'

5. GRANT ALL PRIVILEGES ON DATABASE "tenant_101" TO "tenant_user_101"

6. Connect to tenant_101 as postgres admin:
   ├─ ALTER DATABASE OWNER TO tenant_user_101
   ├─ ALTER SCHEMA public OWNER TO tenant_user_101
   └─ GRANT privileges on tables and sequences

7. onMaster() → INSERT row into tenant_databases
   └─ tenant is now routable via X-Tenant-Id: 101
```

---

### Routing to the Correct Database

`TenantDataSourceProvider.getDataSource(tenantId)`:

| Input | Output |
|-------|--------|
| `null` or `0` | Master DataSource (`spring.datasource.*`) |
| `101` | HikariCP pool for `tenant_101` |

On first access to tenant 101:
1. `TenantConfigService` queries `tenant_databases` (cached 10 min).
2. JDBC URL is built by replacing `multitenancy_master` → `tenant_101` in the master URL.
3. New `HikariDataSource` is created and cached (evicted after 1 hour idle, max 100 pools).
4. On eviction, the pool is closed to prevent connection leaks.

---

### Writing to the Master Database

During provisioning, the request may carry `X-Tenant-Id: 101`, but step 7 must write to `multitenancy_master`, not `tenant_101`.

`TenantDatabaseRepository` extends `MultiTenantJpaRepository` which provides:

```java
// force connection to master DB (tenant 0)
tenantDatabaseRepository.onMaster(repo -> repo.save(record));

// force connection to a specific tenant
tenantDatabaseRepository.onTenant(101L, repo -> repo.findAll());
```

How it works internally:
1. `onMaster()` calls `TenantContext.setTemp(0L)`.
2. `MultiTenantConnectionProviderImpl` checks `TenantContext.getTemp()` and uses that instead of the request tenant.
3. `finally` block calls `TenantContext.clearTemp()`.

`CurrentTenantIdentifierResolverImpl` returns `0` when no `X-Tenant-Id` header is present.

---

## API Reference

### `POST /api/tenants/{tenantId}/provision`

Creates a new tenant database. Safe to call multiple times — second call is a no-op.

```json
// Response 201
{ "tenantId": 101, "status": "CREATED" }
```

### `GET /api/notes`

Requires header `X-Tenant-Id: 101`.

```json
// Response 200
[{ "id": 1, "title": "First note", "content": "tenant 101" }]
```

### `POST /api/notes`

Requires headers `X-Tenant-Id: 101` and `Content-Type: application/json`.

```json
// Request body
{ "title": "My note", "content": "some text" }

// Response 200
{ "id": 1, "title": "My note", "content": "some text" }
```

---

## Prerequisites

- Java 21+
- Maven 3.9+ (or `./mvnw`)
- Docker & Docker Compose

---

## Running the Project

### 1. Start PostgreSQL

```bash
docker compose up -d
```

On first start, `docker/01-init.sql` creates `tenant_databases` in master and `notes` in template.

```bash
docker compose ps   # wait until STATUS = healthy
```

### 2. Start the application

```bash
./mvnw spring-boot:run
```

Runs on port **8090**.

### 3. Try it out

```bash
# Provision two tenants
curl -X POST http://localhost:8090/api/tenants/101/provision
curl -X POST http://localhost:8090/api/tenants/102/provision

# Create a note for each tenant
curl -X POST http://localhost:8090/api/notes \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: 101" \
  -d '{"title":"First note","content":"tenant 101"}'

curl -X POST http://localhost:8090/api/notes \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: 102" \
  -d '{"title":"Separate note","content":"tenant 102"}'

# Each tenant sees only its own notes
curl http://localhost:8090/api/notes -H "X-Tenant-Id: 101"
curl http://localhost:8090/api/notes -H "X-Tenant-Id: 102"
```

---

## Configuration Reference

### `application.yaml`

| Setting | Default | Description |
|---------|---------|-------------|
| `server.port` | `8090` | HTTP port |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/multitenancy_master` | Master DB URL |
| `spring.datasource.username/password` | `postgres` / `postgres` | Master DB credentials |
| `spring.datasource.hikari.maximum-pool-size` | `10` | Master pool size |
| `spring.jpa.hibernate.ddl-auto` | `none` | Schema created by Docker init, not Hibernate |
| `spring.jpa.show-sql` | `true` | Log SQL statements |
| `tenant-admin.host/port` | `localhost` / `5432` | Used by provisioning service |
| `tenant-admin.username/password` | `postgres` / `postgres` | Admin creds for CREATE DATABASE |

### `docker-compose.yml`

Runs `postgres:18` on port `5432`. No persistent volume by default — data is lost on container recreation.

### `docker/01-init.sql`

Runs once on first container start:
1. `CREATE TABLE tenant_databases` in `multitenancy_master`
2. `CREATE DATABASE tenant_template`
3. `CREATE TABLE notes` in `tenant_template`

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| App won't start — connection refused | `docker compose ps` → wait for `healthy` |
| Provisioning fails on `CREATE DATABASE TEMPLATE` | Restart app (clears template DB connections) and retry |
| Empty note list or wrong tenant's data | Check `X-Tenant-Id` header value |
| `Tenant not found for id: 101` | Provision first: `POST /api/tenants/101/provision` |
| Port 5432 in use | Stop local PostgreSQL or change port in `docker-compose.yml` + `application.yaml` |
