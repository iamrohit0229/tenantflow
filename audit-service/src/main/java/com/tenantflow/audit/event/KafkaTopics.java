package com.tenantflow.audit.event;

import java.util.Map;

public final class KafkaTopics {

    public static final String TENANT_CREATED = "tenantflow.tenant.created";
    public static final String USER_REGISTERED = "tenantflow.user.registered";
    public static final String API_CALLED = "tenantflow.api.called";

    // Audit's own dead-letter suffix keeps its failures apart from other consumers' DLTs.
    public static final String DLT_SUFFIX = ".audit-service.DLT";

    // Producer of each domain topic; API_CALLED carries its producer in the "service" field.
    public static final Map<String, String> TOPIC_SOURCES = Map.of(
            TENANT_CREATED, "tenant-service",
            USER_REGISTERED, "identity-service");

    private KafkaTopics() {
    }
}
