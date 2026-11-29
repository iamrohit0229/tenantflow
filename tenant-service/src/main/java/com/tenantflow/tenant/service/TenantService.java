package com.tenantflow.tenant.service;

import com.tenantflow.tenant.dto.CreateTenantRequest;
import com.tenantflow.tenant.dto.TenantResponse;
import com.tenantflow.tenant.entity.Tenant;
import com.tenantflow.tenant.exception.TenantNotFoundException;
import com.tenantflow.tenant.repository.TenantRepository;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;

    public TenantService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public TenantResponse createTenant(CreateTenantRequest request) {
        Tenant tenant = new Tenant();
        tenant.setName(request.getName());
        tenant.setSchemaName(generateSchemaName(request.getName()));
        Tenant saved = tenantRepository.save(tenant);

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

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        return "tenant_" + slug + "_" + suffix;
    }
}
