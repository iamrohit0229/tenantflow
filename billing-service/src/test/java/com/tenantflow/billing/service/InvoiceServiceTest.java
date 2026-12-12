package com.tenantflow.billing.service;

import com.tenantflow.billing.config.BillingPlanProperties;
import com.tenantflow.billing.config.BillingPlanProperties.PlanDefinition;
import com.tenantflow.billing.dto.InvoiceResponse;
import com.tenantflow.billing.entity.Plan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    private static final UUID TENANT_ID = UUID.fromString("72beec24-ff37-4516-b463-4fe911fb1502");
    private static final YearMonth BILLING_MONTH = YearMonth.of(2026, 12);

    @Mock
    private UsageService usageService;

    @Mock
    private PlanService planService;

    private InvoiceService invoiceService;

    @BeforeEach
    void setUp() {
        Map<Plan, PlanDefinition> plans = new EnumMap<>(Plan.class);
        plans.put(Plan.FREE, new PlanDefinition(new BigDecimal("0.00"), 1_000,
                new BigDecimal("0.00"), true));
        plans.put(Plan.BASIC, new PlanDefinition(new BigDecimal("29.00"), 50_000,
                new BigDecimal("0.0005"), false));
        plans.put(Plan.PRO, new PlanDefinition(new BigDecimal("99.00"), 500_000,
                new BigDecimal("0.0002"), false));

        BillingPlanProperties properties = new BillingPlanProperties("USD", plans);
        invoiceService = new InvoiceService(usageService, planService, properties);
    }

    @Test
    void calculatesBaseFeeAndRoundedOverageForPaidPlan() {
        when(planService.currentPlan(TENANT_ID)).thenReturn(Plan.BASIC);
        when(planService.definition(Plan.BASIC)).thenReturn(
                new PlanDefinition(new BigDecimal("29.00"), 50_000, new BigDecimal("0.0005"), false));
        when(usageService.monthlyCallCount(TENANT_ID, BILLING_MONTH)).thenReturn(53_000L);

        InvoiceResponse invoice = invoiceService.calculate(TENANT_ID, BILLING_MONTH);

        assertEquals(3_000L, invoice.overageCalls());
        assertEquals(0, invoice.overageAmount().compareTo(new BigDecimal("1.50")));
        assertEquals(0, invoice.totalAmount().compareTo(new BigDecimal("30.50")));
        assertEquals("USD", invoice.currency());
        assertEquals("2026-12", invoice.month());
    }

    @Test
    void doesNotBillOverageForHardLimitPlanAndReportsLimitReached() {
        when(planService.currentPlan(TENANT_ID)).thenReturn(Plan.FREE);
        when(planService.definition(Plan.FREE)).thenReturn(
                new PlanDefinition(new BigDecimal("0.00"), 1_000, new BigDecimal("0.00"), true));
        when(usageService.monthlyCallCount(TENANT_ID, BILLING_MONTH)).thenReturn(1_000L);

        InvoiceResponse invoice = invoiceService.calculate(TENANT_ID, BILLING_MONTH);

        assertEquals(0L, invoice.overageCalls());
        assertEquals(0, invoice.totalAmount().compareTo(new BigDecimal("0.00")));
        assertTrue(invoice.limitReached());
    }
}