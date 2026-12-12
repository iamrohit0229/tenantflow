package com.tenantflow.audit.service;

import com.tenantflow.audit.dto.AuditLogPage;
import com.tenantflow.audit.dto.AuditLogResponse;
import com.tenantflow.audit.entity.AuditLog;
import com.tenantflow.audit.repository.AuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final MongoTemplate mongoTemplate;

    public AuditService(AuditLogRepository auditLogRepository, MongoTemplate mongoTemplate) {
        this.auditLogRepository = auditLogRepository;
        this.mongoTemplate = mongoTemplate;
    }

    // save() upserts by id (= eventId), so Kafka redeliveries and replays are idempotent.
    public void record(AuditLog auditLog) {
        auditLogRepository.save(auditLog);
    }

    public AuditLogPage search(String tenantId, String userId, String eventType,
                               Instant from, Instant to, int page, int size) {
        Criteria criteria = new Criteria();
        if (tenantId != null) {
            criteria.and("tenantId").is(tenantId);
        }
        if (userId != null) {
            criteria.and("userId").is(userId);
        }
        if (eventType != null) {
            criteria.and("eventType").is(eventType);
        }
        if (from != null || to != null) {
            Criteria time = criteria.and("timestamp");
            if (from != null) {
                time.gte(from);
            }
            if (to != null) {
                time.lte(to);
            }
        }

        Query query = Query.query(criteria);
        long total = mongoTemplate.count(query, AuditLog.class);
        query.with(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp")));

        List<AuditLogResponse> items = mongoTemplate.find(query, AuditLog.class).stream()
                .map(log -> new AuditLogResponse(log.getId(), log.getEventType(), log.getSource(),
                        log.getTenantId(), log.getUserId(), log.getMessage(), log.getTimestamp(), log.getPayload()))
                .toList();
        return new AuditLogPage(items, page, size, total);
    }
}
