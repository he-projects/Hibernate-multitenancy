package com.multitenancy.service;

import com.multitenancy.model.TenantDatabase;
import com.multitenancy.repository.TenantDatabaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class TenantProvisioningService {

    private static final String TEMPLATE_DB = "tenant_template";
    private static final int DEFAULT_POOL_SIZE = 5;
    private static final int DEFAULT_MIN_IDLE = 2;

    private final JdbcTemplate masterJdbcTemplate;
    private final TenantDatabaseRepository tenantDatabaseRepository;

    @Value("${tenant-admin.host:localhost}")
    private String adminHost;

    @Value("${tenant-admin.port:5432}")
    private int adminPort;

    @Value("${tenant-admin.username:postgres}")
    private String adminUsername;

    @Value("${tenant-admin.password:postgres}")
    private String adminPassword;

    public void provisionTenant(Long tenantId) {
        String dbName = "tenant_" + tenantId;
        String dbUser = "tenant_user_" + tenantId;
        String dbPassword = "pass_" + tenantId;

        Optional<?> existing = (Optional<?>) tenantDatabaseRepository.onMaster(repo ->
                repo.findByTenantIdAndStatus(tenantId, "CREATED")
        );
        if (existing.isPresent()) {
            log.info("Tenant {} already provisioned", tenantId);
            return;
        }

        log.info("Provisioning tenant {}", tenantId);
        createDatabaseFromTemplate(dbName);
        createTenantRole(dbUser, dbPassword);
        grantDatabaseAccess(dbName, dbUser);
        assignOwnership(dbName, dbUser);
        registerTenant(dbName, dbUser, dbPassword, tenantId);
        log.info("Tenant {} provisioned successfully", tenantId);
    }

    private void createDatabaseFromTemplate(String dbName) {
        masterJdbcTemplate.execute("""
                SELECT pg_terminate_backend(pid)
                FROM pg_stat_activity
                WHERE datname = '%s'
                """.formatted(TEMPLATE_DB));
        masterJdbcTemplate.execute("CREATE DATABASE \"" + dbName + "\" TEMPLATE " + TEMPLATE_DB);
    }

    private void createTenantRole(String username, String password) {
        masterJdbcTemplate.execute(
                "CREATE ROLE \"" + username + "\" LOGIN PASSWORD '" + password.replace("'", "''") + "'"
        );
    }

    private void grantDatabaseAccess(String dbName, String user) {
        masterJdbcTemplate.execute(
                "GRANT ALL PRIVILEGES ON DATABASE \"" + dbName + "\" TO \"" + user + "\""
        );
    }

    private void assignOwnership(String dbName, String dbUser) {
        var ds = new DriverManagerDataSource(
                "jdbc:postgresql://" + adminHost + ":" + adminPort + "/" + dbName,
                adminUsername,
                adminPassword
        );
        var jdbc = new JdbcTemplate(ds);
        jdbc.execute("ALTER DATABASE \"" + dbName + "\" OWNER TO \"" + dbUser + "\"");
        jdbc.execute("ALTER SCHEMA public OWNER TO \"" + dbUser + "\"");
        jdbc.execute("GRANT ALL ON SCHEMA public TO \"" + dbUser + "\"");
        jdbc.execute("GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO \"" + dbUser + "\"");
        jdbc.execute("GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO \"" + dbUser + "\"");
        jdbc.execute("ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO \"" + dbUser + "\"");
        jdbc.execute("ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO \"" + dbUser + "\"");
    }

    private void registerTenant(String dbName, String dbUser, String dbPassword, Long tenantId) {
        tenantDatabaseRepository.onMaster(repo -> repo.save(
                TenantDatabase.builder()
                        .tenantId(tenantId)
                        .dbName(dbName)
                        .dbUsername(dbUser)
                        .dbPassword(dbPassword)
                        .maximumPoolSize(DEFAULT_POOL_SIZE)
                        .minimumIdle(DEFAULT_MIN_IDLE)
                        .status("CREATED")
                        .build()
        ));
    }
}
