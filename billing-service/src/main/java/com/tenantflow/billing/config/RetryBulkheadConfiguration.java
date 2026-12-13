package com.tenantflow.billing.config;

import com.tenantflow.billing.exception.TenantResolutionException;
import com.tenantflow.billing.exception.TransientTenantLookupException;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4jBulkheadProvider;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Call order for tenant-service lookups: Retry -> CircuitBreaker -> TimeLimiter -> Bulkhead -> HTTP call.
 */
@Configuration
@EnableConfigurationProperties({TenantServiceRetryProperties.class, TenantServiceBulkheadProperties.class})
public class RetryBulkheadConfiguration {

    private static final Logger log = LoggerFactory.getLogger(RetryBulkheadConfiguration.class);

    @Bean
    public Retry tenantServiceRetry(TenantServiceRetryProperties properties) {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(properties.maxAttempts())
                .intervalFunction(IntervalFunction.ofExponentialBackoff(
                        properties.waitDuration(), properties.backoffMultiplier()))
                .retryExceptions(TransientTenantLookupException.class)
                .ignoreExceptions(TenantResolutionException.class)
                .build();

        Retry retry = Retry.of(CircuitBreakerConfiguration.TENANT_SERVICE_CIRCUIT_BREAKER, config);
        retry.getEventPublisher().onRetry(event -> log.warn("Retrying tenant-service lookup (attempt {}): {}",
                event.getNumberOfRetryAttempts(), event.getLastThrowable().getMessage()));
        return retry;
    }

    @Bean
    public Customizer<Resilience4jBulkheadProvider> tenantServiceBulkheadCustomizer(
            TenantServiceBulkheadProperties properties) {
        BulkheadConfig config = BulkheadConfig.custom()
                .maxConcurrentCalls(properties.maxConcurrentCalls())
                .maxWaitDuration(properties.maxWaitDuration())
                .build();

        return provider -> provider.configure(builder -> builder.bulkheadConfig(config),
                CircuitBreakerConfiguration.TENANT_SERVICE_CIRCUIT_BREAKER);
    }
}
