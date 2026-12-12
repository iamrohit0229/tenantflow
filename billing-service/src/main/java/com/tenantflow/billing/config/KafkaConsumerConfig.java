package com.tenantflow.billing.config;

import com.tenantflow.billing.event.KafkaTopics;
import com.tenantflow.billing.exception.InvalidEventException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerConfig {

    private static final long RETRY_INTERVAL_MS = 1_000;
    private static final long MAX_RETRIES = 3;

    // Same partition count as the source topic: the recoverer keeps each record's partition number.
    @Bean
    public NewTopic apiCalledDeadLetterTopic(@Value("${tenantflow.kafka.topic-partitions}") int partitions,
                                             @Value("${tenantflow.kafka.topic-replicas}") int replicas) {
        return TopicBuilder.name(KafkaTopics.API_CALLED_DLT).partitions(partitions).replicas(replicas).build();
    }

    /**
     * Transient failures (e.g. database down) are retried; anything still failing, or never processable,
     * is parked on the DLT so one bad record cannot block the partition.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(kafkaTemplate),
                new FixedBackOff(RETRY_INTERVAL_MS, MAX_RETRIES));
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }
}
