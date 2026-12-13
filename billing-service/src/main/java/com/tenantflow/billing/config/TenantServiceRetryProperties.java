package com.tenantflow.billing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "tenantflow.retry.tenant-service")
public record TenantServiceRetryProperties(int maxAttempts, Duration waitDuration, double backoffMultiplier) {

    public TenantServiceRetryProperties {
        if (maxAttempts < 1 || waitDuration == null || waitDuration.isNegative() || waitDuration.isZero()
                || backoffMultiplier < 1) {
            throw new IllegalStateException("Invalid tenantflow.retry.tenant-service configuration");
        }
    }
}
