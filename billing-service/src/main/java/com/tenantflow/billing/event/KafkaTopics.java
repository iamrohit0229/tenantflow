package com.tenantflow.billing.event;

public final class KafkaTopics {

    public static final String API_CALLED = "tenantflow.api.called";
    public static final String API_CALLED_DLT = API_CALLED + ".DLT";

    private KafkaTopics() {
    }
}
