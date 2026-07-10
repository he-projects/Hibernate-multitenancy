package com.multitenancy.repository;

import com.multitenancy.config.tenant.MultiTenantJpaRepository;
import com.multitenancy.model.TenantDatabase;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for {@link TenantDatabase} records stored in the master database.
 */
@Repository
public interface TenantDatabaseRepository extends MultiTenantJpaRepository<TenantDatabase, Long, TenantDatabaseRepository> {

    /**
     * Finds a tenant database record by tenant ID and provisioning status.
     *
     * @param tenantId organization/tenant identifier
     * @param status   provisioning status (e.g. {@code CREATED})
     * @return matching tenant record, if present
     */
    Optional<TenantDatabase> findByTenantIdAndStatus(Long tenantId, String status);
}
