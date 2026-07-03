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

    public static void set(Long tenantId) {
        CURRENT.set(tenantId);
    }

    public static Long get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }

    /** Overrides tenant for cross-tenant admin operations (e.g. master DB queries). */
    public static void setTemp(Long tenantId) {
        TEMP.set(tenantId);
    }

    public static Long getTemp() {
        return TEMP.get();
    }

    public static void clearTemp() {
        TEMP.remove();
    }
}
