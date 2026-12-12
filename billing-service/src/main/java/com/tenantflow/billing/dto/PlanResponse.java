package com.tenantflow.billing.dto;

import com.tenantflow.billing.entity.Plan;

import java.math.BigDecimal;
import java.util.UUID;

public record PlanResponse(
        UUID tenantId,
        Plan plan,
        String currency,
        BigDecimal monthlyFee,
        long includedCalls,
        BigDecimal overagePricePerCall,
        boolean hardLimit
) {
}
