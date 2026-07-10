package com.multitenancy.config.tenant;

import com.multitenancy.model.TenantDatabase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Loads tenant database configuration from the master database with caching.
 */
@Component
@RequiredArgsConstructor
public class TenantConfigService {

    @Qualifier("masterJdbcTemplate")
    private final JdbcTemplate jdbcTemplate;

    /**
     * Fetches connection metadata for a provisioned tenant by organization ID.
     * Results are cached in {@code tenantCache} to avoid repeated master lookups.
     *
     * @param tenantId organization/tenant identifier
     * @return tenant database configuration
     * @throws IllegalStateException if no active tenant record exists
     */
    @Cacheable(value = "tenantCache", key = "#tenantId")
    public TenantDatabase getTenantByOrganizationId(Long tenantId) {
        try {
            return jdbcTemplate.queryForObject(
                    """
                            SELECT id, tenant_id, db_name, db_username, db_password,
                                   maximum_pool_size, minimum_idle
                            FROM tenant_databases
                            WHERE tenant_id = ? AND status = 'CREATED'
                            """,
                    (rs, rowNum) -> TenantDatabase.builder()
                            .id(rs.getLong("id"))
                            .tenantId(rs.getLong("tenant_id"))
                            .dbName(rs.getString("db_name"))
                            .dbUsername(rs.getString("db_username"))
                            .dbPassword(rs.getString("db_password"))
                            .maximumPoolSize(rs.getObject("maximum_pool_size", Integer.class))
                            .minimumIdle(rs.getInt("minimum_idle"))
                            .build(),
                    tenantId
            );
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalStateException("Tenant not found for id: " + tenantId);
        }
    }
}
