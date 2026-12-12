package com.tenantflow.billing.dto;

import com.tenantflow.billing.entity.Plan;
import jakarta.validation.constraints.NotNull;

public record UpdatePlanRequest(@NotNull(message = "plan is required") Plan plan) {
}
