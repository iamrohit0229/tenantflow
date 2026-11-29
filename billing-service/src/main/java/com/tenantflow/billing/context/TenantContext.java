package com.tenantflow.billing.context;

/**
 * ThreadLocal-based tenant context holder.
 * Stores the current tenant's schema name for request-scoped access.
 * 
 * NOT a Spring bean — deliberately plain Java to ensure JDBC layer access.
 * Must be cleared in finally block after request completes.
 */
public class TenantContext {
    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();

    /**
     * Set the current tenant's schema name.
     */
    public static void set(String schemaName) {
        TENANT_ID.set(schemaName);
    }

    /**
     * Get the current tenant's schema name.
     * @return schemaName or "public" if not set
     */
    public static String get() {
        String value = TENANT_ID.get();
        return value != null ? value : "public";
    }

    /**
     * Clear the tenant context (MUST be called in finally block).
     */
    public static void clear() {
        TENANT_ID.remove();
    }
}
