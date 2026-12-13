package com.tenantflow.identity.event;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.core.task.support.ContextPropagatingTaskDecorator;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

/**
 * Fire-and-forget publishing on a dedicated thread, so a slow or unavailable broker never blocks
 * the HTTP request that produced the event. Failed sends are logged, not retried.
 */
@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ThreadPoolTaskExecutor executor;

    public EventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        this.executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(10_000);
        executor.setThreadNamePrefix("kafka-events-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        // Carries the request's trace context onto the publishing thread so the Kafka span joins the same trace.
        executor.setTaskDecorator(new ContextPropagatingTaskDecorator());
        executor.initialize();
    }

    public void publish(String topic, String key, Object event) {
        try {
            executor.execute(() -> send(topic, key, event));
        } catch (TaskRejectedException ex) {
            log.warn("Event queue full, dropping event for topic {}", topic);
        }
    }

    private void send(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, event).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.warn("Failed to publish event to {}: {}", topic, ex.getMessage());
                } else {
                    log.debug("Published event to {}-{}@{}", topic,
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException ex) {
            log.warn("Failed to publish event to {}: {}", topic, ex.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }
}
