package com.multitenancy.config.tenant;

import com.multitenancy.model.TenantDatabase;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.time.Duration;

/**
 * Creates and caches a HikariCP pool per tenant database.
 */
@Component
public class TenantDataSourceProvider {

    private final Cache<String, DataSource> cache;
    private final TenantConfigService tenantConfigService;
    private final DataSource masterDataSource;

    /**
     * Initializes the provider with tenant configuration lookup and master datasource access.
     *
     * @param tenantConfigService service that loads tenant DB credentials from the master DB
     * @param masterDataSource    shared datasource for tenant {@code 0}
     */
    public TenantDataSourceProvider(
            TenantConfigService tenantConfigService,
            DataSource masterDataSource
    ) {
        this.tenantConfigService = tenantConfigService;
        this.masterDataSource = masterDataSource;
        this.cache = Caffeine.newBuilder()
                .maximumSize(100)
                .expireAfterAccess(Duration.ofHours(1))
                .removalListener((String key, DataSource ds, RemovalCause cause) -> {
                    if (ds instanceof HikariDataSource hds) {
                        hds.close();
                    }
                })
                .build();
    }

    /**
     * Returns the datasource for the given tenant, creating and caching a HikariCP
     * pool on first access. Tenant {@code 0} or {@code null} maps to the master database.
     *
     * @param tenantId tenant identifier
     * @return datasource for the requested tenant
     * @throws IllegalStateException if pool creation fails
     */
    public DataSource getDataSource(Long tenantId) {
        if (tenantId == null || tenantId == 0L) {
            return masterDataSource;
        }

        TenantDatabase tenant = tenantConfigService.getTenantByOrganizationId(tenantId);
        String key = tenant.getDbUsername() + "@" + tenant.getDbName();

        return cache.get(key, k -> {
            try (var con = masterDataSource.getConnection()) {
                String masterUrl = con.getMetaData().getURL();
                String tenantUrl = masterUrl.replace("/multitenancy_master", "/" + tenant.getDbName());

                HikariConfig cfg = new HikariConfig();
                cfg.setJdbcUrl(tenantUrl);
                cfg.setUsername(tenant.getDbUsername());
                cfg.setPassword(tenant.getDbPassword());
                cfg.setMaximumPoolSize(tenant.getMaximumPoolSize());
                cfg.setMinimumIdle(tenant.getMinimumIdle());
                cfg.setPoolName("tenant-" + tenantId);

                return new HikariDataSource(cfg);
            } catch (Exception ex) {
                throw new IllegalStateException("Could not create tenant datasource: " + ex.getMessage(), ex);
            }
        });
    }
}
