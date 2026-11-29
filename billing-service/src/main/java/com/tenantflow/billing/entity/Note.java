package com.tenantflow.billing.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Note entity — stored in tenant-specific schema.
 * No tenant_id field needed; schema isolation handles multi-tenancy.
 */
@Entity
@Table(name = "notes")
public class Note {

    @Id
    @Column(columnDefinition = "UUID")
    private UUID id;

    @Column(nullable = false, length = 255)
    private String text;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Note() {}

    public Note(UUID id, String text, Instant createdAt) {
        this.id = id;
        this.text = text;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
