package com.tenantflow.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.reactive.ServerHttpRequest;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.util.UUID;

@Configuration
public class RateLimitConfig {

    private static final String TENANT_ID_HEADER = "X-Tenant-ID";
    private static final String USER_ID_HEADER = "X-User-Id";

    @Bean
    public RedisRateLimiter redisRateLimiter(
            @Value("${RATE_LIMIT_REPLENISH_RATE:10}") int replenishRate,
            @Value("${RATE_LIMIT_BURST_CAPACITY:20}") int burstCapacity) {
        return new RedisRateLimiter(replenishRate, burstCapacity);
    }

    /**
     * Bucket per tenant; requests without a tenant fall back to a per-user, then per-IP bucket.
     * Runs after JwtAuthenticationGatewayFilter, so these headers are gateway-set, not client-supplied.
     */
    @Bean
    public KeyResolver tenantKeyResolver() {
        return exchange -> {
            ServerHttpRequest request = exchange.getRequest();

            String tenantId = request.getHeaders().getFirst(TENANT_ID_HEADER);
            if (isUuid(tenantId)) {
                return Mono.just("tenant:" + tenantId.trim().toLowerCase());
            }
            String userId = request.getHeaders().getFirst(USER_ID_HEADER);
            if (isUuid(userId)) {
                return Mono.just("user:" + userId.trim().toLowerCase());
            }
            InetSocketAddress remote = request.getRemoteAddress();
            return Mono.just("ip:" + (remote != null && remote.getAddress() != null
                    ? remote.getAddress().getHostAddress() : "unknown"));
        };
    }

    // Only well-formed ids become Redis keys, so arbitrary header values cannot inflate the key space.
    private static boolean isUuid(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            UUID.fromString(value.trim());
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
