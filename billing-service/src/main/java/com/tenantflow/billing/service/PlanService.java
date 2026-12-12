package com.tenantflow.billing.service;

import com.tenantflow.billing.config.BillingPlanProperties;
import com.tenantflow.billing.config.BillingPlanProperties.PlanDefinition;
import com.tenantflow.billing.dto.PlanResponse;
import com.tenantflow.billing.entity.Plan;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Tenant plan assignments live in billing's platform-level public schema; tenants without a row are on FREE.
 */
@Service
public class PlanService {

    private static final Plan DEFAULT_PLAN = Plan.FREE;

    private static final String SELECT_PLAN = "SELECT plan FROM public.tenant_plans WHERE tenant_id = ?";

    private static final String UPSERT_PLAN = """
            INSERT INTO public.tenant_plans (tenant_id, plan, updated_at) VALUES (?, ?, now())
            ON CONFLICT (tenant_id) DO UPDATE SET plan = EXCLUDED.plan, updated_at = now()
            """;

    private final JdbcTemplate jdbcTemplate;
    private final BillingPlanProperties planProperties;

    public PlanService(JdbcTemplate jdbcTemplate, BillingPlanProperties planProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.planProperties = planProperties;
    }

    public Plan currentPlan(UUID tenantId) {
        List<String> plans = jdbcTemplate.queryForList(SELECT_PLAN, String.class, tenantId);
        return plans.isEmpty() ? DEFAULT_PLAN : Plan.valueOf(plans.get(0));
    }

    public PlanDefinition definition(Plan plan) {
        return planProperties.definition(plan);
    }

    public PlanResponse getPlan(UUID tenantId) {
        return toResponse(tenantId, currentPlan(tenantId));
    }

    public PlanResponse changePlan(UUID tenantId, Plan plan) {
        jdbcTemplate.update(UPSERT_PLAN, tenantId, plan.name());
        return toResponse(tenantId, plan);
    }

    private PlanResponse toResponse(UUID tenantId, Plan plan) {
        PlanDefinition definition = definition(plan);
        return new PlanResponse(tenantId, plan, planProperties.currency(), definition.monthlyFee(),
                definition.includedCalls(), definition.overagePricePerCall(), definition.hardLimit());
    }
}
