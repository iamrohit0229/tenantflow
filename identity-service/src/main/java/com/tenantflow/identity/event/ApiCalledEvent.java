package com.tenantflow.identity.event;

import java.time.Instant;
import java.util.UUID;

/**
 * One external API request handled by a service. tenantId/userId are null when the request carried none.
 */
public record ApiCalledEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        String service,
        String tenantId,
        String userId,
        String method,
        String path,
        int status,
        long durationMs
) {

    public static final String TYPE = "API_CALLED";

    public static ApiCalledEvent of(String service, String tenantId, String userId,
                                    String method, String path, int status, long durationMs) {
        return new ApiCalledEvent(UUID.randomUUID(), TYPE, Instant.now(), service, tenantId, userId,
                method, path, status, durationMs);
    }
}
