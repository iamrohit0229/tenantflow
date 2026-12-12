package com.tenantflow.billing.service;

import com.tenantflow.billing.dto.DailyUsage;
import com.tenantflow.billing.dto.UsageResponse;
import com.tenantflow.billing.event.ApiCalledEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * Usage counters live in billing's platform-level public tables, so every statement is schema-qualified
 * and independent of the request's tenant search_path.
 */
@Service
public class UsageService {

    // One statement = atomic without a transaction: the counter only moves if the event id was new.
    private static final String RECORD_API_CALL = """
            WITH new_event AS (
                INSERT INTO public.processed_events (event_id) VALUES (?)
                ON CONFLICT (event_id) DO NOTHING
                RETURNING event_id
            )
            INSERT INTO public.tenant_api_usage (tenant_id, usage_date, service, call_count, error_count, last_event_at)
            SELECT ?, ?, ?, 1, ?, ? FROM new_event
            ON CONFLICT (tenant_id, usage_date, service) DO UPDATE SET
                call_count    = public.tenant_api_usage.call_count + 1,
                error_count   = public.tenant_api_usage.error_count + EXCLUDED.error_count,
                last_event_at = GREATEST(public.tenant_api_usage.last_event_at, EXCLUDED.last_event_at)
            """;

    private static final String SELECT_USAGE = """
            SELECT usage_date, service, call_count, error_count
            FROM public.tenant_api_usage
            WHERE tenant_id = ? AND usage_date BETWEEN ? AND ?
            ORDER BY usage_date, service
            """;

    private static final String SUM_CALLS = """
            SELECT COALESCE(SUM(call_count), 0)
            FROM public.tenant_api_usage
            WHERE tenant_id = ? AND usage_date BETWEEN ? AND ?
            """;

    private final JdbcTemplate jdbcTemplate;

    public UsageService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * @return false when the event was already counted (Kafka redelivery or replay)
     */
    public boolean recordApiCall(ApiCalledEvent event, UUID tenantId) {
        int rows = jdbcTemplate.update(RECORD_API_CALL,
                event.eventId(),
                tenantId,
                event.occurredAt().atOffset(ZoneOffset.UTC).toLocalDate(),
                event.service(),
                event.status() >= 400 ? 1 : 0,
                event.occurredAt().atOffset(ZoneOffset.UTC));
        return rows > 0;
    }

    public UsageResponse getUsage(UUID tenantId, LocalDate from, LocalDate to) {
        List<DailyUsage> days = jdbcTemplate.query(SELECT_USAGE,
                (rs, rowNum) -> new DailyUsage(
                        rs.getObject("usage_date", LocalDate.class),
                        rs.getString("service"),
                        rs.getLong("call_count"),
                        rs.getLong("error_count")),
                tenantId, from, to);

        long totalCalls = days.stream().mapToLong(DailyUsage::callCount).sum();
        long totalErrors = days.stream().mapToLong(DailyUsage::errorCount).sum();
        return new UsageResponse(tenantId, from, to, totalCalls, totalErrors, days);
    }

    public long monthlyCallCount(UUID tenantId, YearMonth month) {
        Long calls = jdbcTemplate.queryForObject(SUM_CALLS, Long.class, tenantId, month.atDay(1), month.atEndOfMonth());
        return calls == null ? 0 : calls;
    }
}
