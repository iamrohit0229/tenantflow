package com.tenantflow.billing.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tenantflow.billing.context.TenantContext;
import com.tenantflow.billing.dto.ApiResponse;
import com.tenantflow.billing.exception.TenantResolutionException;
import com.tenantflow.billing.service.TenantLookupService;
import com.tenantflow.billing.service.TenantSchemaInitializer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Resolves X-Tenant-ID to the tenant's schema (cached, see TenantLookupService), makes sure billing's
 * tables exist in it, and exposes it to Hibernate through TenantContext for the rest of the request.
 */
public class TenantContextFilter extends OncePerRequestFilter {

    private static final String TENANT_ID_HEADER = "X-Tenant-ID";

    private final TenantLookupService tenantLookupService;
    private final TenantSchemaInitializer schemaInitializer;
    private final ObjectMapper objectMapper;

    public TenantContextFilter(TenantLookupService tenantLookupService,
                               TenantSchemaInitializer schemaInitializer,
                               ObjectMapper objectMapper) {
        this.tenantLookupService = tenantLookupService;
        this.schemaInitializer = schemaInitializer;
        this.objectMapper = objectMapper;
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

        return tenantLookupService.resolveSchemaName(tenantId);
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiResponse<>(status.value(), message, null));
    }
}
