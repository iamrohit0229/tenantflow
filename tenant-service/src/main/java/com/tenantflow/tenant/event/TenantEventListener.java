package com.tenantflow.tenant.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes only after the tenant row and schema are committed, so a rolled-back tenant never emits an event.
 */
@Component
public class TenantEventListener {

    private final EventPublisher eventPublisher;

    public TenantEventListener(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @TransactionalEventListener
    public void onTenantCreated(TenantCreatedEvent event) {
        eventPublisher.publish(KafkaTopics.TENANT_CREATED, event.tenantId().toString(), event);
    }
}
