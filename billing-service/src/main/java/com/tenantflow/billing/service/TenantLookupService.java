package com.tenantflow.billing.service;

import com.tenantflow.billing.context.TenantSchemaNames;
import com.tenantflow.billing.dto.ApiResponse;
import com.tenantflow.billing.dto.TenantResponse;
import com.tenantflow.billing.exception.TenantResolutionException;
import com.tenantflow.common.security.ServiceTokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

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

    private final RestTemplate restTemplate;
    private final ServiceTokenService serviceTokenService;

    public TenantLookupService(RestTemplate restTemplate, ServiceTokenService serviceTokenService) {
        this.restTemplate = restTemplate;
        this.serviceTokenService = serviceTokenService;
    }

    @Cacheable(cacheNames = CACHE_NAME, key = "#tenantId.toString()")
    public String resolveSchemaName(UUID tenantId) {
        // Authenticate as billing-service itself; the end user's token is never forwarded downstream.
        HttpHeaders headers = new HttpHeaders();
        headers.set(ServiceTokenService.HEADER, serviceTokenService.issue(TENANT_SERVICE));

        ApiResponse<TenantResponse> body;
        try {
            body = restTemplate.exchange(TENANT_LOOKUP_URL, HttpMethod.GET, new HttpEntity<>(headers),
                    TENANT_RESPONSE_TYPE, tenantId).getBody();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new TenantResolutionException(HttpStatus.NOT_FOUND, "Tenant not found: " + tenantId);
        } catch (RestClientException ex) {
            log.error("Tenant lookup failed for {}", tenantId, ex);
            throw new TenantResolutionException(HttpStatus.SERVICE_UNAVAILABLE, "Tenant lookup is currently unavailable");
        }

        String schemaName = body == null || body.getData() == null ? null : body.getData().getSchemaName();
        if (!TenantSchemaNames.isValid(schemaName) || "public".equals(schemaName)) {
            log.error("tenant-service returned unusable schema name '{}' for tenant {}", schemaName, tenantId);
            throw new TenantResolutionException(HttpStatus.INTERNAL_SERVER_ERROR, "Tenant schema could not be resolved");
        }
        return schemaName;
    }
}
