package com.tenantflow.billing.filter;

import com.tenantflow.billing.config.BillingPlanProperties.PlanDefinition;
import com.tenantflow.billing.entity.Plan;
import com.tenantflow.billing.exception.PlanLimitExceededException;
import com.tenantflow.billing.service.PlanService;
import com.tenantflow.billing.service.UsageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanLimitInterceptorTest {

    private static final UUID TENANT_ID = UUID.fromString("72beec24-ff37-4516-b463-4fe911fb1502");

    @Mock
    private PlanService planService;

    @Mock
    private UsageService usageService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    private PlanLimitInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new PlanLimitInterceptor(planService, usageService);
        when(request.getHeader("X-Tenant-ID")).thenReturn(TENANT_ID.toString());
        when(planService.currentPlan(TENANT_ID)).thenReturn(Plan.FREE);
        when(planService.definition(Plan.FREE)).thenReturn(
                new PlanDefinition(new BigDecimal("0.00"), 1_000, new BigDecimal("0.00"), true));
    }

    @Test
    void rejectsRequestWhenMonthlyUsageReachesHardLimit() {
        when(usageService.monthlyCallCount(eq(TENANT_ID), any(YearMonth.class))).thenReturn(1_000L);

        assertThrows(PlanLimitExceededException.class,
                () -> interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void allowsRequestBelowHardLimit() {
        when(usageService.monthlyCallCount(eq(TENANT_ID), any(YearMonth.class))).thenReturn(999L);

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }
}