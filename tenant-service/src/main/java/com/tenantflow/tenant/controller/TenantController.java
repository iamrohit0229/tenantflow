package com.tenantflow.tenant.controller;

import com.tenantflow.tenant.dto.ApiResponse;
import com.tenantflow.tenant.dto.CreateTenantRequest;
import com.tenantflow.tenant.dto.TenantResponse;
import com.tenantflow.tenant.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TenantResponse>> createTenant(
            @Valid @RequestBody CreateTenantRequest request) {
        TenantResponse tenant = tenantService.createTenant(request);
        ApiResponse<TenantResponse> response = new ApiResponse<>(
                HttpStatus.CREATED.value(),
                "Tenant created successfully",
                tenant
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // USER access is required: billing-service resolves X-Tenant-ID here with the caller's token.
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<ApiResponse<TenantResponse>> getTenantById(
            @PathVariable UUID id) {
        TenantResponse tenant = tenantService.getTenantById(id);
        ApiResponse<TenantResponse> response = new ApiResponse<>(
                HttpStatus.OK.value(),
                "Tenant fetched successfully",
                tenant
        );
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
