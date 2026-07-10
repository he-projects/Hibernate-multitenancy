package com.multitenancy.config.tenant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.function.Function;

/**
 * Base repository that can temporarily switch the active tenant for cross-tenant operations.
 *
 * @param <T>  entity type
 * @param <ID> primary key type
 * @param <R>  concrete repository type (for self-referencing callbacks)
 */
@NoRepositoryBean
public interface MultiTenantJpaRepository<T, ID, R> extends JpaRepository<T, ID> {

    /**
     * Executes a repository action while overriding the active tenant identifier.
     * The temporary override is always cleared in a {@code finally} block.
     *
     * @param tenantId target tenant identifier
     * @param action   callback that receives this repository instance
     * @return result produced by the callback
     */
    default Object onTenant(Long tenantId, Function<R, Object> action) {
        try {
            TenantContext.setTemp(tenantId);
            return action.apply((R) this);
        } finally {
            TenantContext.clearTemp();
        }
    }

    /**
     * Executes a repository action against the master database (tenant {@code 0}).
     *
     * @param action callback that receives this repository instance
     * @return result produced by the callback
     */
    default Object onMaster(Function<R, Object> action) {
        return onTenant(0L, action);
    }
}
