package com.tenantflow.billing.filter;

import com.tenantflow.billing.config.BillingPlanProperties.PlanDefinition;
import com.tenantflow.billing.entity.Plan;
import com.tenantflow.billing.exception.PlanLimitExceededException;
import com.tenantflow.billing.service.PlanService;
import com.tenantflow.billing.service.UsageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Refuses tenant business requests once a hard-limit plan has used its monthly allowance.
 * Runs after TenantContextFilter, so X-Tenant-ID is already validated against tenant-service.
 */
@Component
public class PlanLimitInterceptor implements HandlerInterceptor {

    private static final String TENANT_ID_HEADER = "X-Tenant-ID";

    private final PlanService planService;
    private final UsageService usageService;

    public PlanLimitInterceptor(PlanService planService, UsageService usageService) {
        this.planService = planService;
        this.usageService = usageService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader(TENANT_ID_HEADER);
        if (header == null) {
            return true;
        }
        UUID tenantId = UUID.fromString(header.trim());

        Plan plan = planService.currentPlan(tenantId);
        PlanDefinition definition = planService.definition(plan);
        if (!definition.hardLimit()) {
            return true;
        }

        long used = usageService.monthlyCallCount(tenantId, YearMonth.now(ZoneOffset.UTC));
        if (used >= definition.includedCalls()) {
            throw new PlanLimitExceededException("Monthly limit of " + definition.includedCalls()
                    + " API calls reached for plan " + plan + "; upgrade the plan to continue");
        }
        return true;
    }
}
