package com.tenantflow.common.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Auto-configured because this package sits outside each service's component-scan root.
 */
@AutoConfiguration
@EnableConfigurationProperties({JwtProperties.class, InternalAuthProperties.class})
public class CommonSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtValidator jwtValidator(JwtProperties jwtProperties) {
        return new JwtValidator(jwtProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "internal-auth", name = "secret")
    public ServiceTokenService serviceTokenService(InternalAuthProperties internalAuthProperties,
                                                   JwtProperties jwtProperties,
                                                   @Value("${spring.application.name}") String serviceName) {
        // A shared key would let any user JWT be replayed as a service token and vice versa.
        if (internalAuthProperties.getSecret().equals(jwtProperties.getSecret())) {
            throw new IllegalStateException("internal-auth.secret must differ from jwt.secret");
        }
        return new ServiceTokenService(internalAuthProperties, serviceName);
    }

    // Method security lets each service declare role rules with @PreAuthorize on its endpoints.
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnClass({OncePerRequestFilter.class, SecurityFilterChain.class})
    @EnableMethodSecurity
    static class ServletJwtSecurityConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public JwtAuthenticationFilter jwtAuthenticationFilter(JwtValidator jwtValidator) {
            return new JwtAuthenticationFilter(jwtValidator);
        }

        @Bean
        @ConditionalOnMissingBean
        public JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint() {
            return new JwtAuthenticationEntryPoint();
        }

        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnProperty(prefix = "internal-auth", name = "secret")
        public ServiceAuthenticationFilter serviceAuthenticationFilter(ServiceTokenService serviceTokenService) {
            return new ServiceAuthenticationFilter(serviceTokenService);
        }

        /**
         * Backs off when a service declares its own chain (identity-service does).
         */
        @Bean
        @ConditionalOnMissingBean(SecurityFilterChain.class)
        public SecurityFilterChain commonJwtSecurityFilterChain(HttpSecurity http,
                                                                JwtAuthenticationFilter jwtAuthenticationFilter,
                                                                JwtAuthenticationEntryPoint entryPoint,
                                                                JwtProperties jwtProperties,
                                                                ObjectProvider<ServiceAuthenticationFilter> serviceAuthenticationFilter)
                throws Exception {
            String[] publicPaths = jwtProperties.getPublicPaths().toArray(new String[0]);

            http
                    .csrf(csrf -> csrf.disable())
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth -> {
                        if (publicPaths.length > 0) {
                            auth.requestMatchers(publicPaths).permitAll();
                        }
                        auth.anyRequest().authenticated();
                    })
                    .exceptionHandling(handling -> handling.authenticationEntryPoint(entryPoint))
                    .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
            // Runs after the user filter so a present service token always decides the identity.
            serviceAuthenticationFilter.ifAvailable(filter ->
                    http.addFilterAfter(filter, JwtAuthenticationFilter.class));

            return http.build();
        }
    }
}
