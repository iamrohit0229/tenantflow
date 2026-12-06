package com.tenantflow.identity.filter;

import com.tenantflow.common.security.ServiceTokenService;
import com.tenantflow.identity.event.ApiCalledEvent;
import com.tenantflow.identity.event.EventPublisher;
import com.tenantflow.identity.event.KafkaTopics;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.UUID;

/**
 * Emits an ApiCalledEvent per /api request. Registered just after Spring Security, so requests
 * rejected as unauthenticated are not counted, and internal service-to-service calls are skipped.
 */
public class ApiCallEventFilter extends OncePerRequestFilter {

    private static final String TENANT_ID_HEADER = "X-Tenant-ID";

    private final EventPublisher eventPublisher;
    private final String serviceName;

    public ApiCallEventFilter(EventPublisher eventPublisher, String serviceName) {
        this.eventPublisher = eventPublisher;
        this.serviceName = serviceName;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (isServiceCall(authentication)) {
            filterChain.doFilter(request, response);
            return;
        }

        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String tenantId = tenantId(request);
            eventPublisher.publish(KafkaTopics.API_CALLED, tenantId, ApiCalledEvent.of(
                    serviceName,
                    tenantId,
                    userId(authentication),
                    request.getMethod(),
                    pattern != null ? pattern.toString() : request.getRequestURI(),
                    response.getStatus(),
                    (System.nanoTime() - start) / 1_000_000));
        }
    }

    private static boolean isServiceCall(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> ServiceTokenService.ROLE.equals(authority.getAuthority()));
    }

    // JwtAuthenticationFilter stores the verified userId claim as the authentication details.
    private static String userId(Authentication authentication) {
        return authentication != null && authentication.getDetails() instanceof String userId ? userId : null;
    }

    // Header is client-supplied; only a well-formed UUID is passed on as a partition key.
    private static String tenantId(HttpServletRequest request) {
        String header = request.getHeader(TENANT_ID_HEADER);
        if (header == null) {
            return null;
        }
        try {
            return UUID.fromString(header.trim()).toString();
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
