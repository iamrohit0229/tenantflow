package com.tenantflow.billing.exception;

/**
 * Thrown when tenant cannot be resolved from X-Tenant-ID header
 * or when tenant lookup fails.
 */
public class TenantResolutionException extends RuntimeException {
    public TenantResolutionException(String message) {
        super(message);
    }

    public TenantResolutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
