package com.tenantflow.billing.config;

import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.HttpClientErrorException;

@Configuration
@EnableConfigurationProperties(TenantServiceCircuitBreakerProperties.class)
public class CircuitBreakerConfiguration {

    public static final String TENANT_SERVICE_CIRCUIT_BREAKER = "tenant-service";

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> tenantServiceCircuitBreakerCustomizer(
            TenantServiceCircuitBreakerProperties properties) {
        CircuitBreakerConfig circuitBreakerConfig = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(properties.slidingWindowSize())
                .minimumNumberOfCalls(properties.minimumNumberOfCalls())
                .failureRateThreshold(properties.failureRateThreshold())
                .waitDurationInOpenState(properties.waitDurationInOpenState())
                .permittedNumberOfCallsInHalfOpenState(properties.permittedNumberOfCallsInHalfOpenState())
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                // A 4xx means tenant-service answered correctly (e.g. unknown tenant), so it is not an outage;
                // a full bulkhead is billing's own overload, not a tenant-service failure.
                .ignoreExceptions(HttpClientErrorException.class, BulkheadFullException.class)
                .build();
        TimeLimiterConfig timeLimiterConfig = TimeLimiterConfig.custom()
                .timeoutDuration(properties.timeout())
                .cancelRunningFuture(true)
                .build();

        return factory -> factory.configure(builder -> builder
                .circuitBreakerConfig(circuitBreakerConfig)
                .timeLimiterConfig(timeLimiterConfig), TENANT_SERVICE_CIRCUIT_BREAKER);
    }
}
