package com.tenantflow.audit.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.Map;

@Getter
@Setter
@AllArgsConstructor
public class AuditLogResponse {

    private String id;
    private String eventType;
    private String source;
    private String tenantId;
    private String userId;
    private String message;
    private Instant timestamp;
    private Map<String, Object> payload;
}
