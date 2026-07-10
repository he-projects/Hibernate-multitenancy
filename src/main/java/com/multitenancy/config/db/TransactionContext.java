package com.multitenancy.config.db;

/**
 * Thread-local holder for the read-only flag of the active database transaction.
 */
public final class TransactionContext {

    private static final ThreadLocal<Boolean> READ_ONLY = ThreadLocal.withInitial(() -> false);

    private TransactionContext() {}

    /**
     * Marks whether the current transaction should use read-only connections.
     *
     * @param value {@code true} when the transaction is read-only
     */
    public static void setReadOnly(boolean value) {
        READ_ONLY.set(value);
    }

    /**
     * Returns whether the current transaction was started as read-only.
     *
     * @return {@code true} if the active transaction is read-only
     */
    public static boolean isReadOnly() {
        return READ_ONLY.get();
    }

    /**
     * Removes the read-only flag from the current thread to prevent leakage.
     */
    public static void clear() {
        READ_ONLY.remove();
    }
}
