package com.tenantflow.billing.dto;

import java.time.LocalDate;

public record DailyUsage(LocalDate date, String service, long callCount, long errorCount) {
}
