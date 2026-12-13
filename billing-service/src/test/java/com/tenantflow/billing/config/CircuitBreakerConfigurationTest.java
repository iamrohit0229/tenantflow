package com.tenantflow.billing.config;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CircuitBreakerConfigurationTest {

    @Test
    void opensAfterConfiguredFailureThresholdAndRejectsNextCall() {
        TenantServiceCircuitBreakerProperties properties = new TenantServiceCircuitBreakerProperties(
                50, 4, 4, Duration.ofSeconds(30), 1, Duration.ofSeconds(2));
        Resilience4JCircuitBreakerFactory factory = mock(Resilience4JCircuitBreakerFactory.class);

        new CircuitBreakerConfiguration().tenantServiceCircuitBreakerCustomizer(properties).customize(factory);

        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<Consumer<Resilience4JConfigBuilder>> configCaptor =
                org.mockito.ArgumentCaptor.forClass(Consumer.class);
        verify(factory).configure(configCaptor.capture(), eq(CircuitBreakerConfiguration.TENANT_SERVICE_CIRCUIT_BREAKER));

        Resilience4JConfigBuilder builder = new Resilience4JConfigBuilder("tenant-service-test");
        configCaptor.getValue().accept(builder);
        CircuitBreakerConfig circuitBreakerConfig = builder.build().getCircuitBreakerConfig();
        io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker =
                io.github.resilience4j.circuitbreaker.CircuitBreaker.of("tenant-service-test", circuitBreakerConfig);

        AtomicInteger dependencyCalls = new AtomicInteger();
        java.util.function.Supplier<String> failingCall = () -> {
            dependencyCalls.incrementAndGet();
            throw new IllegalStateException("tenant-service unavailable");
        };

        for (int attempt = 0; attempt < 4; attempt++) {
            assertThrows(IllegalStateException.class, () -> circuitBreaker.executeSupplier(failingCall));
        }

        assertEquals(io.github.resilience4j.circuitbreaker.CircuitBreaker.State.OPEN, circuitBreaker.getState());
        assertThrows(CallNotPermittedException.class, () -> circuitBreaker.executeSupplier(failingCall));
        assertEquals(4, dependencyCalls.get());
        assertEquals(50, circuitBreakerConfig.getFailureRateThreshold(), 0.001f);
    }
}