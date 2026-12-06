package com.tenantflow.tenant.event;

import java.time.Instant;
import java.util.UUID;

public record TenantCreatedEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        UUID tenantId,
        String name,
        String schemaName
) {

    public static final String TYPE = "TENANT_CREATED";

    public static TenantCreatedEvent of(UUID tenantId, String name, String schemaName) {
        return new TenantCreatedEvent(UUID.randomUUID(), TYPE, Instant.now(), tenantId, name, schemaName);
    }
}
