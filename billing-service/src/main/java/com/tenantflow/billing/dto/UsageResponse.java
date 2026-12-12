package com.tenantflow.billing.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record UsageResponse(
        UUID tenantId,
        LocalDate from,
        LocalDate to,
        long totalCalls,
        long totalErrors,
        List<DailyUsage> days
) {
}
