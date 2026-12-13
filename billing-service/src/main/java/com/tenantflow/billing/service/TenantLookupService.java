package com.tenantflow.billing.service;

import com.tenantflow.billing.config.CircuitBreakerConfiguration;
import com.tenantflow.billing.context.TenantSchemaNames;
import com.tenantflow.billing.dto.ApiResponse;
import com.tenantflow.billing.dto.TenantResponse;
import com.tenantflow.billing.exception.TenantResolutionException;
import com.tenantflow.billing.exception.TransientTenantLookupException;
import com.tenantflow.common.security.ServiceTokenService;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.retry.Retry;
import io.micrometer.context.ContextSnapshot;
import io.micrometer.context.ContextSnapshotFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;
import java.util.concurrent.ExecutionException;

/**
 * Resolves a tenant's schema name from tenant-service. Results are cached in Redis because the schema
 * name is fixed at onboarding; failures throw and are therefore never cached.
 */
@Service
public class TenantLookupService {

    public static final String CACHE_NAME = "tenant-schema";

    private static final Logger log = LoggerFactory.getLogger(TenantLookupService.class);
    private static final String TENANT_SERVICE = "tenant-service";
    private static final String TENANT_LOOKUP_URL = "http://" + TENANT_SERVICE + "/api/tenants/{id}";
    private static final ParameterizedTypeReference<ApiResponse<TenantResponse>> TENANT_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };
    private static final ContextSnapshotFactory CONTEXT_SNAPSHOTS = ContextSnapshotFactory.builder().build();

    private final RestTemplate restTemplate;
    private final ServiceTokenService serviceTokenService;
    private final CircuitBreaker tenantServiceCircuitBreaker;
    private final Retry tenantServiceRetry;

    public TenantLookupService(RestTemplate restTemplate, ServiceTokenService serviceTokenService,
                               CircuitBreakerFactory<?, ?> circuitBreakerFactory, Retry tenantServiceRetry) {
        this.restTemplate = restTemplate;
        this.serviceTokenService = serviceTokenService;
        this.tenantServiceCircuitBreaker = circuitBreakerFactory.create(CircuitBreakerConfiguration.TENANT_SERVICE_CIRCUIT_BREAKER);
        this.tenantServiceRetry = tenantServiceRetry;
    }

    @Cacheable(cacheNames = CACHE_NAME, key = "#tenantId.toString()")
    public String resolveSchemaName(UUID tenantId) {
        ApiResponse<TenantResponse> body;
        try {
            body = tenantServiceRetry.executeSupplier(() -> fetchTenant(tenantId));
        } catch (TransientTenantLookupException ex) {
            log.error("Tenant lookup failed for {} after {} attempts", tenantId,
                    tenantServiceRetry.getRetryConfig().getMaxAttempts(), ex.getCause());
            throw new TenantResolutionException(HttpStatus.SERVICE_UNAVAILABLE, "Tenant lookup is currently unavailable");
        }

        String schemaName = body == null || body.getData() == null ? null : body.getData().getSchemaName();
        if (!TenantSchemaNames.isValid(schemaName) || "public".equals(schemaName)) {
            log.error("tenant-service returned unusable schema name '{}' for tenant {}", schemaName, tenantId);
            throw new TenantResolutionException(HttpStatus.INTERNAL_SERVER_ERROR, "Tenant schema could not be resolved");
        }
        return schemaName;
    }

    private ApiResponse<TenantResponse> fetchTenant(UUID tenantId) {
        // Authenticate as billing-service itself; a fresh service token per attempt since tokens are short-lived.
        HttpHeaders headers = new HttpHeaders();
        headers.set(ServiceTokenService.HEADER, serviceTokenService.issue(TENANT_SERVICE));

        // The circuit breaker runs the call on another thread; restore the request's trace context there.
        ContextSnapshot traceContext = CONTEXT_SNAPSHOTS.captureAll();
        return tenantServiceCircuitBreaker.run(
                () -> {
                    try (ContextSnapshot.Scope ignored = traceContext.setThreadLocals()) {
                        return restTemplate.exchange(TENANT_LOOKUP_URL, HttpMethod.GET, new HttpEntity<>(headers),
                                TENANT_RESPONSE_TYPE, tenantId).getBody();
                    }
                },
                failure -> handleLookupFailure(tenantId, failure));
    }

    // Throws TransientTenantLookupException only for failures worth retrying; everything else fails fast.
    private ApiResponse<TenantResponse> handleLookupFailure(UUID tenantId, Throwable failure) {
        Throwable cause = failure instanceof ExecutionException && failure.getCause() != null ? failure.getCause() : failure;
        if (cause instanceof HttpClientErrorException.NotFound) {
            throw new TenantResolutionException(HttpStatus.NOT_FOUND, "Tenant not found: " + tenantId);
        }
        if (cause instanceof CallNotPermittedException) {
            log.warn("Tenant lookup for {} short-circuited: tenant-service circuit breaker is open", tenantId);
            throw new TenantResolutionException(HttpStatus.SERVICE_UNAVAILABLE, "Tenant lookup is currently unavailable");
        }
        if (cause instanceof BulkheadFullException) {
            log.warn("Tenant lookup for {} rejected: tenant-service bulkhead is full", tenantId);
            throw new TenantResolutionException(HttpStatus.SERVICE_UNAVAILABLE, "Tenant lookup is busy, please retry shortly");
        }
        if (cause instanceof HttpClientErrorException) {
            log.error("tenant-service rejected lookup for {}", tenantId, cause);
            throw new TenantResolutionException(HttpStatus.SERVICE_UNAVAILABLE, "Tenant lookup is currently unavailable");
        }
        throw new TransientTenantLookupException(cause);
    }
}
