package com.tenantflow.billing.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tenantflow.billing.filter.TenantContextFilter;
import com.tenantflow.billing.service.TenantLookupService;
import com.tenantflow.billing.service.TenantSchemaInitializer;
import com.tenantflow.common.security.JwtAuthenticationFilter;
import com.tenantflow.common.security.JwtAuthenticationEntryPoint;
import com.tenantflow.common.security.JwtProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Filter order: JwtAuthenticationFilter -> TenantContextFilter -> authorization.
 */
@Configuration
@EnableWebSecurity
public class BillingSecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter,
                                                   JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
                                                   JwtProperties jwtProperties,
                                                   TenantLookupService tenantLookupService,
                                                   TenantSchemaInitializer tenantSchemaInitializer,
                                                   ObjectMapper objectMapper) throws Exception {
        // Not a bean on purpose: a Filter bean would also be auto-registered on the servlet container.
        TenantContextFilter tenantContextFilter = new TenantContextFilter(
                tenantLookupService, tenantSchemaInitializer, objectMapper);
        String[] publicPaths = jwtProperties.getPublicPaths().toArray(new String[0]);

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/api/billing/ping").permitAll();
                    if (publicPaths.length > 0) {
                        auth.requestMatchers(publicPaths).permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(handling -> handling.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(tenantContextFilter, JwtAuthenticationFilter.class);

        return http.build();
    }
}
