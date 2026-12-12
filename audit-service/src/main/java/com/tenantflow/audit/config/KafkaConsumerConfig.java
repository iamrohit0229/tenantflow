package com.tenantflow.audit.config;

import com.tenantflow.audit.event.KafkaTopics;
import com.tenantflow.audit.exception.InvalidEventException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerConfig {

    private static final long RETRY_INTERVAL_MS = 1_000;
    private static final long MAX_RETRIES = 3;

    // Same partition count as the source topics: failed records keep their partition number on the DLT.
    @Bean
    public KafkaAdmin.NewTopics auditDeadLetterTopics(@Value("${tenantflow.kafka.topic-partitions}") int partitions,
                                                      @Value("${tenantflow.kafka.topic-replicas}") int replicas) {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(KafkaTopics.TENANT_CREATED + KafkaTopics.DLT_SUFFIX)
                        .partitions(partitions).replicas(replicas).build(),
                TopicBuilder.name(KafkaTopics.USER_REGISTERED + KafkaTopics.DLT_SUFFIX)
                        .partitions(partitions).replicas(replicas).build(),
                TopicBuilder.name(KafkaTopics.API_CALLED + KafkaTopics.DLT_SUFFIX)
                        .partitions(partitions).replicas(replicas).build());
    }

    /**
     * Transient failures (e.g. MongoDB down) are retried; anything still failing, or never processable,
     * is parked on the audit DLT so one bad record cannot block the partition.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, record.partition()));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(RETRY_INTERVAL_MS, MAX_RETRIES));
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }
}
