package com.tenantflow.identity.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes only after the user row is committed, so a rolled-back registration never emits an event.
 */
@Component
public class UserEventListener {

    private final EventPublisher eventPublisher;

    public UserEventListener(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @TransactionalEventListener
    public void onUserRegistered(UserRegisteredEvent event) {
        eventPublisher.publish(KafkaTopics.USER_REGISTERED, event.userId().toString(), event);
    }
}
