package com.tenantflow.billing.exception;

import org.springframework.http.HttpStatus;

/**
 * Raised inside TenantContextFilter, which runs before DispatcherServlet, so @RestControllerAdvice
 * never sees it; the filter renders the status itself.
 */
public class TenantResolutionException extends RuntimeException {

    private final HttpStatus status;

    public TenantResolutionException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
