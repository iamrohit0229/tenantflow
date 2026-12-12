package com.tenantflow.billing.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

/**
 * Billing's view of the API_CALLED contract published by tenant/identity services.
 * Unknown fields are ignored so producers can add fields without breaking this consumer.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiCalledEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        String service,
        String tenantId,
        String userId,
        String method,
        String path,
        int status
) {
}
