package com.multitenancy.config.tenant;

/**
 * Thread-local holder for the current tenant ID.
 * Set by {@link TenantFilter} on HTTP requests.
 * Must always be cleared in a finally block to prevent leaks.
 */
public final class TenantContext {

    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();
    private static final ThreadLocal<Long> TEMP = new ThreadLocal<>();

    private TenantContext() {}

    /**
     * Binds the given tenant identifier to the current request thread.
     *
     * @param tenantId tenant identifier from the incoming request
     */
    public static void set(Long tenantId) {
        CURRENT.set(tenantId);
    }

    /**
     * Returns the tenant identifier bound to the current thread, or {@code null}
     * when no tenant has been set.
     *
     * @return current tenant identifier, if any
     */
    public static Long get() {
        return CURRENT.get();
    }

    /**
     * Removes the current tenant identifier from the thread to prevent leakage.
     */
    public static void clear() {
        CURRENT.remove();
    }

    /**
     * Temporarily overrides the active tenant for cross-tenant admin operations
     * such as master-database repository calls.
     *
     * @param tenantId tenant identifier to use for the duration of the override
     */
    public static void setTemp(Long tenantId) {
        TEMP.set(tenantId);
    }

    /**
     * Returns the temporary tenant override, if one is active.
     *
     * @return temporary tenant identifier, or {@code null} when not overridden
     */
    public static Long getTemp() {
        return TEMP.get();
    }

    /**
     * Clears the temporary tenant override from the current thread.
     */
    public static void clearTemp() {
        TEMP.remove();
    }
}
