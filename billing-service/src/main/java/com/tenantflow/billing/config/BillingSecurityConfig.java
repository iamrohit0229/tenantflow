package com.tenantflow.billing.config;

import com.tenantflow.billing.filter.TenantContextFilter;
import com.tenantflow.common.security.JwtAuthenticationFilter;
import com.tenantflow.common.security.JwtAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Security configuration for billing-service.
 * 
 * Filter chain:
 * 1. TenantContextFilter (order: before JWT) — reads X-Tenant-ID, resolves schema
 * 2. JwtAuthenticationFilter (from common-security) — validates JWT
 * 3. Authorization checks at endpoint level
 */
@Configuration
@EnableWebSecurity
public class BillingSecurityConfig {

    private final TenantContextFilter tenantContextFilter;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    public BillingSecurityConfig(
            TenantContextFilter tenantContextFilter,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint) {
        this.tenantContextFilter = tenantContextFilter;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf().disable()
                .exceptionHandling()
                    .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                    .and()
                .sessionManagement()
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                    .and()
                .authorizeHttpRequests(authz -> authz
                    .requestMatchers("/api/billing/ping").permitAll()
                    .anyRequest().authenticated()
                )
                // TenantContextFilter runs BEFORE JWT filter
                .addFilterBefore(tenantContextFilter, UsernamePasswordAuthenticationFilter.class)
                // JWT filter provided by common-security
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
