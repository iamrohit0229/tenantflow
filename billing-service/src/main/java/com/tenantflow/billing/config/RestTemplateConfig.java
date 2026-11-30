package com.tenantflow.billing.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Provides @LoadBalanced RestTemplate for inter-service discovery.
 * Enables automatic Eureka service name resolution (e.g., http://tenant-service/...).
 */
@Configuration
public class RestTemplateConfig {

    // Built from Boot's builder so it uses the app ObjectMapper (lenient on unknown fields, JSR-310 dates).
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder.build();
    }
}
