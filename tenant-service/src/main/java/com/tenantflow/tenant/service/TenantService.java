package com.tenantflow.tenant.service;

import com.tenantflow.tenant.dto.CreateTenantRequest;
import com.tenantflow.tenant.dto.TenantResponse;
import com.tenantflow.tenant.entity.Tenant;
import com.tenantflow.tenant.event.TenantCreatedEvent;
import com.tenantflow.tenant.exception.TenantNotFoundException;
import com.tenantflow.tenant.repository.TenantRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class TenantService {

    // Keeps "tenant_" + slug + "_" + 8-char suffix within PostgreSQL's 63-byte identifier limit.
    private static final int MAX_SLUG_LENGTH = 40;

    private final TenantRepository tenantRepository;
    private final TenantSchemaProvisioner schemaProvisioner;
    private final ApplicationEventPublisher applicationEventPublisher;

    public TenantService(TenantRepository tenantRepository,
                         TenantSchemaProvisioner schemaProvisioner,
                         ApplicationEventPublisher applicationEventPublisher) {
        this.tenantRepository = tenantRepository;
        this.schemaProvisioner = schemaProvisioner;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    // PostgreSQL DDL is transactional: a failed insert or CREATE SCHEMA rolls back both.
    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        Tenant tenant = new Tenant();
        tenant.setName(request.getName());
        tenant.setSchemaName(generateSchemaName(request.getName()));
        Tenant saved = tenantRepository.saveAndFlush(tenant);
        schemaProvisioner.createSchema(saved.getSchemaName());
        // Delivered to Kafka by TenantEventListener only once this transaction commits.
        applicationEventPublisher.publishEvent(
                TenantCreatedEvent.of(saved.getId(), saved.getName(), saved.getSchemaName()));

        return new TenantResponse(saved.getId(), saved.getName(), saved.getSchemaName(), saved.getCreatedAt());
    }

    public TenantResponse getTenantById(UUID id) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() ->
                        new TenantNotFoundException(
                                "Tenant not found with id: " + id
                        )
                );

        return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSchemaName(),
                tenant.getCreatedAt()
        );
    }

    private String generateSchemaName(String name) {
        String slug = name
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (slug.length() > MAX_SLUG_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_LENGTH).replaceAll("_+$", "");
        }
        if (slug.isEmpty()) {
            slug = "org";
        }

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        return "tenant_" + slug + "_" + suffix;
    }
}
