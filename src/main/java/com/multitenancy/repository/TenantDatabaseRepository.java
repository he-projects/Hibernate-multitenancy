package com.multitenancy.repository;

import com.multitenancy.config.tenant.MultiTenantJpaRepository;
import com.multitenancy.model.TenantDatabase;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TenantDatabaseRepository extends MultiTenantJpaRepository<TenantDatabase, Long, TenantDatabaseRepository> {

    Optional<TenantDatabase> findByTenantIdAndStatus(Long tenantId, String status);
}
