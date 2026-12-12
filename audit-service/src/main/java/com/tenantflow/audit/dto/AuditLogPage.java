package com.tenantflow.audit.dto;

import java.util.List;

public record AuditLogPage(List<AuditLogResponse> items, int page, int size, long totalElements) {
}
