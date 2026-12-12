package com.tenantflow.billing.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tenantflow.billing.exception.InvalidEventException;
import com.tenantflow.billing.service.UsageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ApiCalledEventListener {

    private static final Logger log = LoggerFactory.getLogger(ApiCalledEventListener.class);
    private static final int MAX_SERVICE_LENGTH = 64;

    private final ObjectMapper objectMapper;
    private final UsageService usageService;

    public ApiCalledEventListener(ObjectMapper objectMapper, UsageService usageService) {
        this.objectMapper = objectMapper;
        this.usageService = usageService;
    }

    @KafkaListener(topics = KafkaTopics.API_CALLED)
    public void onApiCalled(String payload) {
        ApiCalledEvent event = parse(payload);

        // Calls made without a tenant context (login, register, admin calls) are not billable usage.
        if (event.tenantId() == null) {
            return;
        }

        boolean counted = usageService.recordApiCall(event, toTenantId(event.tenantId()));
        if (!counted) {
            log.debug("Skipping already processed event {}", event.eventId());
        }
    }

    private ApiCalledEvent parse(String payload) {
        ApiCalledEvent event;
        try {
            event = objectMapper.readValue(payload, ApiCalledEvent.class);
        } catch (JsonProcessingException ex) {
            throw new InvalidEventException("Unreadable API_CALLED payload", ex);
        }
        if (event.eventId() == null || event.occurredAt() == null
                || event.service() == null || event.service().isBlank()
                || event.service().length() > MAX_SERVICE_LENGTH) {
            throw new InvalidEventException("API_CALLED event is missing required fields: " + event.eventId());
        }
        return event;
    }

    private UUID toTenantId(String tenantId) {
        try {
            return UUID.fromString(tenantId);
        } catch (IllegalArgumentException ex) {
            throw new InvalidEventException("API_CALLED event has an invalid tenantId", ex);
        }
    }
}
