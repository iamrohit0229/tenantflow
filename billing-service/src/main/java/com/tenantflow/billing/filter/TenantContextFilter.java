package com.tenantflow.billing.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tenantflow.billing.context.TenantContext;
import com.tenantflow.billing.context.TenantSchemaNames;
import com.tenantflow.billing.dto.ApiResponse;
import com.tenantflow.billing.dto.TenantResponse;
import com.tenantflow.billing.exception.TenantResolutionException;
import com.tenantflow.billing.service.TenantSchemaInitializer;
import com.tenantflow.common.security.ServiceTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Resolves X-Tenant-ID to the tenant's schema via tenant-service, makes sure billing's tables exist
 * in it, and exposes it to Hibernate through TenantContext for the rest of the request.
 */
public class TenantContextFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(TenantContextFilter.class);
    private static final String TENANT_ID_HEADER = "X-Tenant-ID";
    private static final String TENANT_SERVICE = "tenant-service";
    private static final String TENANT_LOOKUP_URL = "http://" + TENANT_SERVICE + "/api/tenants/{id}";
    private static final ParameterizedTypeReference<ApiResponse<TenantResponse>> TENANT_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestTemplate restTemplate;
    private final TenantSchemaInitializer schemaInitializer;
    private final ObjectMapper objectMapper;
    private final ServiceTokenService serviceTokenService;

    public TenantContextFilter(RestTemplate restTemplate,
                               TenantSchemaInitializer schemaInitializer,
                               ObjectMapper objectMapper,
                               ServiceTokenService serviceTokenService) {
        this.restTemplate = restTemplate;
        this.schemaInitializer = schemaInitializer;
        this.objectMapper = objectMapper;
        this.serviceTokenService = serviceTokenService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "/api/billing/ping".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            // Let the authorization filter answer 401 instead of resolving tenants for anonymous callers.
            filterChain.doFilter(request, response);
            return;
        }

        String schemaName;
        try {
            schemaName = resolveSchemaName(request);
            schemaInitializer.ensureInitialized(schemaName);
        } catch (TenantResolutionException ex) {
            writeError(response, ex.getStatus(), ex.getMessage());
            return;
        }

        TenantContext.set(schemaName);
        try {
            filterChain.doFilter(request, response);
        } finally {
            // Servlet threads are pooled; a leftover value would route the next request to this tenant.
            TenantContext.clear();
        }
    }

    private String resolveSchemaName(HttpServletRequest request) {
        String tenantIdHeader = request.getHeader(TENANT_ID_HEADER);
        if (tenantIdHeader == null || tenantIdHeader.isBlank()) {
            throw new TenantResolutionException(HttpStatus.BAD_REQUEST, "X-Tenant-ID header is required");
        }

        UUID tenantId;
        try {
            tenantId = UUID.fromString(tenantIdHeader.trim());
        } catch (IllegalArgumentException ex) {
            throw new TenantResolutionException(HttpStatus.BAD_REQUEST, "X-Tenant-ID must be a valid UUID");
        }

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

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiResponse<>(status.value(), message, null));
    }
}
