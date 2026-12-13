package com.tenantflow.billing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "tenantflow.bulkhead.tenant-service")
public record TenantServiceBulkheadProperties(int maxConcurrentCalls, Duration maxWaitDuration) {

    public TenantServiceBulkheadProperties {
        if (maxConcurrentCalls < 1 || maxWaitDuration == null || maxWaitDuration.isNegative()) {
            throw new IllegalStateException("Invalid tenantflow.bulkhead.tenant-service configuration");
        }
    }
}
