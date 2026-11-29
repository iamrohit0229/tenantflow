package com.tenantflow.billing.filter;

import com.tenantflow.billing.context.TenantContext;
import com.tenantflow.billing.dto.TenantResponse;
import com.tenantflow.billing.exception.TenantResolutionException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Filter to resolve tenant context from X-Tenant-ID header.
 * 
 * Flow:
 * 1. Extract X-Tenant-ID header (tenant UUID)
 * 2. Call tenant-service GET /api/tenants/{id} via Eureka discovery
 * 3. Resolve schemaName from response
 * 4. Store in TenantContext (ThreadLocal)
 * 5. Pass to next filter
 * 6. Clear context in finally block (CRITICAL for thread-pool reuse)
 */
@Component
public class TenantContextFilter extends OncePerRequestFilter {

    @Autowired(required = false)
    private RestTemplate restTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        try {
            // Extract X-Tenant-ID header
            String tenantIdHeader = request.getHeader("X-Tenant-ID");
            
            if (tenantIdHeader == null || tenantIdHeader.isBlank()) {
                throw new TenantResolutionException("X-Tenant-ID header is missing");
            }

            UUID tenantId;
            try {
                tenantId = UUID.fromString(tenantIdHeader);
            } catch (IllegalArgumentException e) {
                throw new TenantResolutionException("Invalid X-Tenant-ID format: " + tenantIdHeader, e);
            }

            // Resolve tenant via tenant-service
            TenantResponse tenantResponse = resolveTenant(tenantId);
            
            // Store schema name in context
            TenantContext.set(tenantResponse.getSchemaName());
            
            // Continue filter chain
            filterChain.doFilter(request, response);

        } finally {
            // MANDATORY: Clear ThreadLocal to prevent data leak in thread-pool
            TenantContext.clear();
        }
    }

    /**
     * Resolve tenant by calling tenant-service via Eureka.
     * Uses @LoadBalanced RestTemplate for service discovery.
     */
    private TenantResponse resolveTenant(UUID tenantId) {
        if (restTemplate == null) {
            // Fallback if RestTemplate not wired (shouldn't happen in production)
            throw new TenantResolutionException("RestTemplate not available for tenant resolution");
        }

        try {
            String url = "http://tenant-service/api/tenants/" + tenantId;
            var response = restTemplate.getForObject(url, TenantResponseWrapper.class);
            
            if (response == null || response.getData() == null) {
                throw new TenantResolutionException("Tenant not found: " + tenantId);
            }
            
            return response.getData();
        } catch (Exception e) {
            throw new TenantResolutionException("Failed to resolve tenant: " + tenantId, e);
        }
    }

    /**
     * Wrapper to match ApiResponse<TenantResponse> from tenant-service.
     */
    public static class TenantResponseWrapper {
        private int status;
        private String message;
        private TenantResponse data;

        public int getStatus() { return status; }
        public void setStatus(int status) { this.status = status; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public TenantResponse getData() { return data; }
        public void setData(TenantResponse data) { this.data = data; }
    }
}
