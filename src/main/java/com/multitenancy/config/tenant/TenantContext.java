package com.multitenancy.config.tenant;

/**
 * Thread-local holder for the current tenant ID.
 * Set by {@link TenantFilter} on HTTP requests.
 * Must always be cleared in a finally block to prevent leaks.
 */
public final class TenantContext {

    private static final ThreadLocal<Long> TEMP = new ThreadLocal<>();

    private TenantContext() {}

    /**
     * Temporarily overrides the active tenant for cross-tenant admin operations
     * such as master-database repository calls.
     *
     * @param tenantId tenant identifier to use for the duration of the override
     */
    public static void set(Long tenantId) {
        TEMP.set(tenantId);
    }

    /**
     * Returns the temporary tenant override, if one is active.
     *
     * @return temporary tenant identifier, or {@code null} when not overridden
     */
    public static Long get() {
        return TEMP.get();
    }

    /**
     * Clears the temporary tenant override from the current thread.
     */
    public static void clear() {
        TEMP.remove();
    }
}
