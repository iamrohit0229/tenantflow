package com.tenantflow.identity.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tenantflow.identity.event.EventPublisher;
import com.tenantflow.identity.event.KafkaTopics;
import com.tenantflow.identity.filter.ApiCallEventFilter;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
public class KafkaEventConfig {

    @Value("${tenantflow.kafka.topic-partitions}")
    private int partitions;

    @Value("${tenantflow.kafka.topic-replicas}")
    private int replicas;

    @Bean
    public NewTopic userRegisteredTopic() {
        return TopicBuilder.name(KafkaTopics.USER_REGISTERED).partitions(partitions).replicas(replicas).build();
    }

    // Boot's mapper writes Instants as ISO-8601; noTypeInfo keeps the JSON contract free of Java class names.
    @Bean
    @SuppressWarnings("unchecked")
    public DefaultKafkaProducerFactoryCustomizer jsonValueSerializerCustomizer(ObjectMapper objectMapper) {
        return factory -> ((DefaultKafkaProducerFactory<Object, Object>) factory)
                .setValueSerializer(new JsonSerializer<>(objectMapper).noTypeInfo());
    }

    @Bean
    public NewTopic apiCalledTopic() {
        return TopicBuilder.name(KafkaTopics.API_CALLED).partitions(partitions).replicas(replicas).build();
    }

    // Right after Spring Security's chain, so the authenticated caller is known.
    @Bean
    public FilterRegistrationBean<ApiCallEventFilter> apiCallEventFilter(
            EventPublisher eventPublisher,
            @Value("${spring.application.name}") String serviceName) {
        FilterRegistrationBean<ApiCallEventFilter> registration =
                new FilterRegistrationBean<>(new ApiCallEventFilter(eventPublisher, serviceName));
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER + 1);
        registration.addUrlPatterns("/api/*");
        return registration;
    }
}
