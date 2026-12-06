package com.tenantflow.identity.event;

import java.time.Instant;
import java.util.UUID;

public record UserRegisteredEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        UUID userId,
        String email,
        String role
) {

    public static final String TYPE = "USER_REGISTERED";

    public static UserRegisteredEvent of(UUID userId, String email, String role) {
        return new UserRegisteredEvent(UUID.randomUUID(), TYPE, Instant.now(), userId, email, role);
    }
}
