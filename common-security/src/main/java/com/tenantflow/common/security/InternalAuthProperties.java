package com.tenantflow.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "internal-auth")
public class InternalAuthProperties {

    /**
     * Base64-encoded HS256 key for service-to-service tokens. Must differ from jwt.secret.
     */
    private String secret;

    private long tokenTtlMs = 60_000;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getTokenTtlMs() {
        return tokenTtlMs;
    }

    public void setTokenTtlMs(long tokenTtlMs) {
        this.tokenTtlMs = tokenTtlMs;
    }
}
