package com.multitenancy.config.tenant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.function.Function;

@NoRepositoryBean
public interface MultiTenantJpaRepository<T, ID, R> extends JpaRepository<T, ID> {

    default Object onTenant(Long tenantId, Function<R, Object> action) {
        try {
            TenantContext.setTemp(tenantId);
            return action.apply((R) this);
        } finally {
            TenantContext.clearTemp();
        }
    }

    default Object onMaster(Function<R, Object> action) {
        return onTenant(0L, action);
    }
}
