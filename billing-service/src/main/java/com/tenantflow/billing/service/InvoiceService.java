package com.tenantflow.billing.service;

import com.tenantflow.billing.config.BillingPlanProperties;
import com.tenantflow.billing.config.BillingPlanProperties.PlanDefinition;
import com.tenantflow.billing.dto.InvoiceResponse;
import com.tenantflow.billing.entity.Plan;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.UUID;

/**
 * Usage-based monthly charge: base fee + (calls beyond the included allowance x overage price).
 * Uses the tenant's current plan for the whole month (no proration).
 */
@Service
public class InvoiceService {

    private static final int MONEY_SCALE = 2;

    private final UsageService usageService;
    private final PlanService planService;
    private final BillingPlanProperties planProperties;

    public InvoiceService(UsageService usageService, PlanService planService, BillingPlanProperties planProperties) {
        this.usageService = usageService;
        this.planService = planService;
        this.planProperties = planProperties;
    }

    public InvoiceResponse calculate(UUID tenantId, YearMonth month) {
        Plan plan = planService.currentPlan(tenantId);
        PlanDefinition definition = planService.definition(plan);
        long usedCalls = usageService.monthlyCallCount(tenantId, month);

        long overageCalls = Math.max(0, usedCalls - definition.includedCalls());
        // Hard-limit plans never bill overage; calls past the limit are refused instead.
        long billableOverage = definition.hardLimit() ? 0 : overageCalls;

        BigDecimal baseFee = definition.monthlyFee().setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal overageAmount = definition.overagePricePerCall()
                .multiply(BigDecimal.valueOf(billableOverage))
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

        return new InvoiceResponse(
                tenantId,
                month.toString(),
                plan,
                planProperties.currency(),
                baseFee,
                definition.includedCalls(),
                usedCalls,
                billableOverage,
                definition.overagePricePerCall(),
                overageAmount,
                baseFee.add(overageAmount),
                definition.hardLimit() && usedCalls >= definition.includedCalls());
    }
}
