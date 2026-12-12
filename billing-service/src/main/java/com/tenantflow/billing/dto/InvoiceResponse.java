package com.tenantflow.billing.dto;

import com.tenantflow.billing.entity.Plan;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceResponse(
        UUID tenantId,
        String month,
        Plan plan,
        String currency,
        BigDecimal baseFee,
        long includedCalls,
        long usedCalls,
        long overageCalls,
        BigDecimal overagePricePerCall,
        BigDecimal overageAmount,
        BigDecimal totalAmount,
        boolean limitReached
) {
}
