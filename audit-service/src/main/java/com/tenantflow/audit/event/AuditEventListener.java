package com.tenantflow.audit.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tenantflow.audit.entity.AuditLog;
import com.tenantflow.audit.exception.InvalidEventException;
import com.tenantflow.audit.service.AuditService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.UUID;

/**
 * Turns every published domain/usage event into an audit_logs document.
 */
@Component
public class AuditEventListener {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public AuditEventListener(ObjectMapper objectMapper, AuditService auditService) {
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @KafkaListener(topics = {KafkaTopics.TENANT_CREATED, KafkaTopics.USER_REGISTERED, KafkaTopics.API_CALLED})
    public void onEvent(ConsumerRecord<String, String> record) {
        Map<String, Object> payload = parse(record.value());

        String eventType = requireText(payload, "eventType");
        AuditLog auditLog = new AuditLog();
        auditLog.setId(requireEventId(payload));
        auditLog.setEventType(eventType);
        auditLog.setTimestamp(requireInstant(payload, "occurredAt"));
        auditLog.setReceivedAt(Instant.now());
        auditLog.setSource(KafkaTopics.TOPIC_SOURCES.getOrDefault(record.topic(), text(payload, "service")));
        auditLog.setTenantId(text(payload, "tenantId"));
        auditLog.setUserId(text(payload, "userId"));
        auditLog.setMessage(describe(eventType, payload));
        auditLog.setTopic(record.topic());
        auditLog.setPartition(record.partition());
        auditLog.setOffset(record.offset());
        auditLog.setPayload(payload);

        auditService.record(auditLog);
    }

    private Map<String, Object> parse(String value) {
        if (value == null) {
            throw new InvalidEventException("Empty event payload");
        }
        try {
            return objectMapper.readValue(value, MAP_TYPE);
        } catch (JsonProcessingException ex) {
            throw new InvalidEventException("Unreadable event payload", ex);
        }
    }

    private static String describe(String eventType, Map<String, Object> payload) {
        return switch (eventType) {
            case "TENANT_CREATED" -> "Tenant '%s' created with schema %s"
                    .formatted(text(payload, "name"), text(payload, "schemaName"));
            case "USER_REGISTERED" -> "User %s registered with role %s"
                    .formatted(text(payload, "email"), text(payload, "role"));
            case "API_CALLED" -> "%s %s -> %s (%s ms)".formatted(text(payload, "method"), text(payload, "path"),
                    text(payload, "status"), text(payload, "durationMs"));
            default -> "Event " + eventType + " received";
        };
    }

    private static String requireEventId(Map<String, Object> payload) {
        String eventId = requireText(payload, "eventId");
        try {
            return UUID.fromString(eventId).toString();
        } catch (IllegalArgumentException ex) {
            throw new InvalidEventException("Event has an invalid eventId: " + eventId, ex);
        }
    }

    private static Instant requireInstant(Map<String, Object> payload, String field) {
        Object raw = payload.get(field);
        if (raw instanceof Number number) {
            try {
                BigDecimal value = new BigDecimal(number.toString());
                if (value.abs().compareTo(new BigDecimal("100000000000")) >= 0) {
                    return Instant.ofEpochMilli(value.longValue());
                }
                long seconds = value.longValue();
                int nanos = value.subtract(BigDecimal.valueOf(seconds)).movePointRight(9).intValue();
                return Instant.ofEpochSecond(seconds, nanos);
            } catch (RuntimeException ex) {
                throw new InvalidEventException("Event has an invalid " + field + ": " + raw, ex);
            }
        }
        String value = raw instanceof String text ? text : null;
        if (value == null || value.isBlank()) {
            throw new InvalidEventException("Event is missing required field '" + field + "'");
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ex) {
            throw new InvalidEventException("Event has an invalid " + field + ": " + value, ex);
        }
    }

    private static String requireText(Map<String, Object> payload, String field) {
        String value = text(payload, field);
        if (value == null || value.isBlank()) {
            throw new InvalidEventException("Event is missing required field '" + field + "'");
        }
        return value;
    }

    private static String text(Map<String, Object> payload, String field) {
        Object value = payload.get(field);
        return value == null ? null : value.toString();
    }
}
