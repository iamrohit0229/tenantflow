package com.tenantflow.identity.service;

import com.tenantflow.identity.config.RefreshTokenProperties;
import com.tenantflow.identity.entity.RefreshToken;
import com.tenantflow.identity.entity.User;
import com.tenantflow.identity.exception.InvalidRefreshTokenException;
import com.tenantflow.identity.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class RefreshTokenService {

    /**
     * The raw token is never persisted, so rotation has to hand it back alongside the owner.
     */
    public record RotationResult(User user, String rawToken) {
    }

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenProperties refreshTokenProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,RefreshTokenProperties refreshTokenProperties) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenProperties = refreshTokenProperties;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    public String issue(User user) {
        String rawToken = generateRawToken();
        UUID familyId = UUID.randomUUID();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setFamilyId(familyId);
        refreshToken.setUsers(user);
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshTokenProperties.getExpirationMs()));


        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    // noRollbackFor: the family revoke below must survive the exception that rejects the request.
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public RotationResult rotate(String rawToken) {

        String tokenHash = hashToken(rawToken);

        RefreshToken existingToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidRefreshTokenException::new);

        // A replay means the token leaked; kill the whole rotation chain rather than just this link.
        if (existingToken.getRevokedAt() != null) {
            refreshTokenRepository.revokeTokenFamily(existingToken.getFamilyId(), Instant.now());
            throw new InvalidRefreshTokenException();
        }

        if (existingToken.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidRefreshTokenException();
        }

        existingToken.setRevokedAt(Instant.now());

        User user = existingToken.getUsers();
        user.getEmail(); // forces the lazy proxy open before it escapes the transaction

        String newRawToken = generateRawToken();

        RefreshToken newToken = new RefreshToken();
        newToken.setTokenHash(hashToken(newRawToken));
        newToken.setFamilyId(existingToken.getFamilyId());
        newToken.setUsers(user);
        newToken.setExpiresAt(Instant.now().plusMillis(refreshTokenProperties.getExpirationMs()));

        refreshTokenRepository.save(newToken);

        return new RotationResult(user, newRawToken);
    }

    @Transactional
    public void revoke(String rawToken) {

        String tokenHash = hashToken(rawToken);

        refreshTokenRepository.findByTokenHash(tokenHash)
                .ifPresent(token -> {
                    if (token.getRevokedAt() == null) {
                        token.setRevokedAt(Instant.now());
                    }
                });
    }
}
