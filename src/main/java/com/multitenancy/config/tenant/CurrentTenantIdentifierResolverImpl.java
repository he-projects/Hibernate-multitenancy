package com.multitenancy.config.tenant;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Resolves the Hibernate tenant identifier from the current request context.
 */
@Component
public class CurrentTenantIdentifierResolverImpl implements CurrentTenantIdentifierResolver<Long> {

    /**
     * Returns the tenant ID bound to the current thread, defaulting to {@code 0}
     * (master database) when no tenant is set.
     *
     * @return current tenant identifier
     */
    @Override
    public Long resolveCurrentTenantIdentifier() {
        Long tempTenantId = TenantContext.getTemp();
        if (!Objects.isNull(tempTenantId)) {
            return tempTenantId;
        }
        Long tenantId = TenantContext.get();
        return Objects.isNull(tenantId) ? 0L : tenantId;
    }

    /**
     * Allows Hibernate to reuse existing sessions when the tenant identifier changes.
     *
     * @return {@code true} to validate sessions against the current tenant
     */
    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
