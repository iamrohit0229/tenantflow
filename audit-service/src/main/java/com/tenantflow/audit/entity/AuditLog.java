package com.tenantflow.audit.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

@Document(collection = "audit_logs")
@CompoundIndex(name = "tenant_timestamp", def = "{'tenantId': 1, 'timestamp': -1}")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    // The Kafka eventId: redelivered events overwrite the same document instead of duplicating it.
    @Id
    private String id;

    @Indexed
    private String eventType;

    private String source;

    private String tenantId;

    @Indexed
    private String userId;

    private String message;

    // When the event happened (producer's occurredAt), not when audit received it.
    @Indexed
    private Instant timestamp;

    private Instant receivedAt;

    private String topic;

    private Integer partition;

    private Long offset;

    private Map<String, Object> payload;
}
