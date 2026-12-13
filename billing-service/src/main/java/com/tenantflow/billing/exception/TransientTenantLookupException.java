package com.tenantflow.billing.exception;

/**
 * A tenant-service failure that may succeed on another attempt (5xx, I/O error, timeout).
 */
public class TransientTenantLookupException extends RuntimeException {

    public TransientTenantLookupException(Throwable cause) {
        super(cause.getMessage(), cause);
    }
}
