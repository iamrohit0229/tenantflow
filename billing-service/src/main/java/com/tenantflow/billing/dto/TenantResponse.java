package com.tenantflow.billing.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for tenant response from tenant-service.
 * Used by TenantContextFilter to resolve schema name.
 */
public class TenantResponse {
    private UUID id;
    private String name;
    private String schemaName;
    private Instant createdAt;

    public TenantResponse() {}

    public TenantResponse(UUID id, String name, String schemaName, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.schemaName = schemaName;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSchemaName() { return schemaName; }
    public void setSchemaName(String schemaName) { this.schemaName = schemaName; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
