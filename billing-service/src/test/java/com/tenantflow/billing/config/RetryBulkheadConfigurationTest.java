package com.tenantflow.billing.config;

import com.tenantflow.billing.exception.TenantResolutionException;
import com.tenantflow.billing.exception.TransientTenantLookupException;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.retry.Retry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4jBulkheadConfigurationBuilder;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4jBulkheadProvider;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RetryBulkheadConfigurationTest {

    @Test
    void retriesTransientFailuresAndReturnsSuccessfulAttempt() {
        RetryBulkheadConfiguration configuration = new RetryBulkheadConfiguration();
        Retry retry = configuration.tenantServiceRetry(
                new TenantServiceRetryProperties(3, Duration.ofMillis(1), 2));
        AtomicInteger attempts = new AtomicInteger();

        String result = retry.executeSupplier(() -> {
            if (attempts.incrementAndGet() < 3) {
                throw new TransientTenantLookupException(new IllegalStateException("temporary failure"));
            }
            return "tenant-schema";
        });

        assertEquals("tenant-schema", result);
        assertEquals(3, attempts.get());
    }

    @Test
    void doesNotRetryPermanentTenantResolutionFailure() {
        RetryBulkheadConfiguration configuration = new RetryBulkheadConfiguration();
        Retry retry = configuration.tenantServiceRetry(
                new TenantServiceRetryProperties(3, Duration.ofMillis(1), 2));
        AtomicInteger attempts = new AtomicInteger();

        assertThrows(TenantResolutionException.class, () -> retry.executeSupplier(() -> {
            attempts.incrementAndGet();
            throw new TenantResolutionException(org.springframework.http.HttpStatus.NOT_FOUND, "Tenant not found");
        }));

        assertEquals(1, attempts.get());
    }

    @Test
    @SuppressWarnings("unchecked")
    void appliesConfiguredBulkheadConcurrencyAndWaitDuration() {
        RetryBulkheadConfiguration configuration = new RetryBulkheadConfiguration();
        TenantServiceBulkheadProperties properties = new TenantServiceBulkheadProperties(7, Duration.ofMillis(75));
        Resilience4jBulkheadProvider provider = mock(Resilience4jBulkheadProvider.class);
        ArgumentCaptor<Consumer<Resilience4jBulkheadConfigurationBuilder>> configCaptor =
                ArgumentCaptor.forClass(Consumer.class);

        configuration.tenantServiceBulkheadCustomizer(properties).customize(provider);
        verify(provider).configure(configCaptor.capture(), eq(CircuitBreakerConfiguration.TENANT_SERVICE_CIRCUIT_BREAKER));

        Resilience4jBulkheadConfigurationBuilder builder = new Resilience4jBulkheadConfigurationBuilder();
        configCaptor.getValue().accept(builder);
        BulkheadConfig bulkheadConfig = builder.build().getBulkheadConfig();

        assertEquals(7, bulkheadConfig.getMaxConcurrentCalls());
        assertEquals(Duration.ofMillis(75), bulkheadConfig.getMaxWaitDuration());
        assertTrue(bulkheadConfig.getMaxConcurrentCalls() > 0);
    }
}
