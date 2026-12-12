package com.tenantflow.billing.config;

import com.tenantflow.billing.entity.Plan;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/**
 * Plan catalogue from Config Server; every {@link Plan} must be defined or startup fails.
 */
@ConfigurationProperties(prefix = "tenantflow.billing")
public record BillingPlanProperties(String currency, Map<Plan, PlanDefinition> plans) {

    public BillingPlanProperties {
        if (currency == null || currency.isBlank()) {
            throw new IllegalStateException("tenantflow.billing.currency must be configured");
        }
        if (plans == null) {
            throw new IllegalStateException("tenantflow.billing.plans must be configured");
        }
        for (Plan plan : Plan.values()) {
            PlanDefinition definition = plans.get(plan);
            if (definition == null) {
                throw new IllegalStateException("Missing billing configuration for plan " + plan);
            }
            definition.validate(plan);
        }
        plans = new EnumMap<>(plans);
    }

    public PlanDefinition definition(Plan plan) {
        return plans.get(plan);
    }

    /**
     * @param hardLimit true: requests are refused once includedCalls is reached; false: extra calls are billed as overage
     */
    public record PlanDefinition(BigDecimal monthlyFee, long includedCalls,
                                 BigDecimal overagePricePerCall, boolean hardLimit) {

        void validate(Plan plan) {
            if (monthlyFee == null || monthlyFee.signum() < 0
                    || overagePricePerCall == null || overagePricePerCall.signum() < 0
                    || includedCalls < 0) {
                throw new IllegalStateException("Invalid billing configuration for plan " + plan);
            }
        }
    }
}
