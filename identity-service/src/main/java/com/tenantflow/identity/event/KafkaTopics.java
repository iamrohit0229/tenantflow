package com.tenantflow.identity.event;

public final class KafkaTopics {

    public static final String USER_REGISTERED = "tenantflow.user.registered";
    public static final String API_CALLED = "tenantflow.api.called";

    private KafkaTopics() {
    }
}
