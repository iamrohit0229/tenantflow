package com.tenantflow.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Authenticates calls carrying X-Service-Token as the calling service with ROLE_SERVICE.
 * Requests without the header are left to JwtAuthenticationFilter.
 */
public class ServiceAuthenticationFilter extends OncePerRequestFilter {

    private final ServiceTokenService serviceTokenService;

    public ServiceAuthenticationFilter(ServiceTokenService serviceTokenService) {
        this.serviceTokenService = serviceTokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = request.getHeader(ServiceTokenService.HEADER);

        if (token != null) {
            try {
                String caller = serviceTokenService.verify(token.trim());
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        caller, null, List.of(new SimpleGrantedAuthority(ServiceTokenService.ROLE)));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtValidationException ex) {
                // A bad service token must never fall back to a user identity sent alongside it.
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
