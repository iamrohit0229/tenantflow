package com.tenantflow.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

/**
 * Issues and verifies short-lived tokens that identify one service to another.
 * The subject is the calling service; the audience is the only service allowed to accept it.
 */
public class ServiceTokenService {

    public static final String HEADER = "X-Service-Token";
    public static final String ROLE = "ROLE_SERVICE";

    private static final String TOKEN_USE_CLAIM = "token_use";
    private static final String TOKEN_USE_SERVICE = "service";

    private final SecretKey signingKey;
    private final long ttlMs;
    private final String serviceName;

    public ServiceTokenService(InternalAuthProperties properties, String serviceName) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.getSecret()));
        this.ttlMs = properties.getTokenTtlMs();
        this.serviceName = serviceName;
    }

    public String issue(String targetService) {
        Date now = new Date();
        return Jwts.builder()
                .subject(serviceName)
                .audience().add(targetService).and()
                .claim(TOKEN_USE_CLAIM, TOKEN_USE_SERVICE)
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttlMs))
                .signWith(signingKey)
                .compact();
    }

    /**
     * @return the calling service's name
     * @throws JwtValidationException if the token is invalid, expired, or addressed to another service
     */
    public String verify(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireAudience(serviceName)
                    .require(TOKEN_USE_CLAIM, TOKEN_USE_SERVICE)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (claims.getSubject() == null || claims.getSubject().isBlank()) {
                throw new JwtValidationException("Service token has no subject", null);
            }
            return claims.getSubject();
        } catch (JwtException | IllegalArgumentException ex) {
            throw new JwtValidationException("Invalid service token", ex);
        }
    }
}
