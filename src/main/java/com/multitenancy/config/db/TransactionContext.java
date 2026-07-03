package com.multitenancy.config.db;

public final class TransactionContext {

    private static final ThreadLocal<Boolean> READ_ONLY = ThreadLocal.withInitial(() -> false);

    private TransactionContext() {}

    public static void setReadOnly(boolean value) {
        READ_ONLY.set(value);
    }

    public static boolean isReadOnly() {
        return READ_ONLY.get();
    }

    public static void clear() {
        READ_ONLY.remove();
    }
}
