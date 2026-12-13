package com.tenantflow.billing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "tenantflow.circuit-breaker.tenant-service")
public record TenantServiceCircuitBreakerProperties(
        float failureRateThreshold,
        int slidingWindowSize,
        int minimumNumberOfCalls,
        Duration waitDurationInOpenState,
        int permittedNumberOfCallsInHalfOpenState,
        Duration timeout
) {

    public TenantServiceCircuitBreakerProperties {
        if (failureRateThreshold <= 0 || failureRateThreshold > 100
                || slidingWindowSize < 1 || minimumNumberOfCalls < 1
                || permittedNumberOfCallsInHalfOpenState < 1
                || waitDurationInOpenState == null || waitDurationInOpenState.isNegative() || waitDurationInOpenState.isZero()
                || timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalStateException("Invalid tenantflow.circuit-breaker.tenant-service configuration");
        }
    }
}
