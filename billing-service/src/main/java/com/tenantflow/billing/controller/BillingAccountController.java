package com.tenantflow.billing.controller;

import com.tenantflow.billing.dto.ApiResponse;
import com.tenantflow.billing.dto.InvoiceResponse;
import com.tenantflow.billing.dto.PlanResponse;
import com.tenantflow.billing.dto.UpdatePlanRequest;
import com.tenantflow.billing.service.InvoiceService;
import com.tenantflow.billing.service.PlanService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.UUID;

// X-Tenant-ID is already validated against tenant-service by TenantContextFilter.
@RestController
@RequestMapping("/api/billing")
public class BillingAccountController {

    private final PlanService planService;
    private final InvoiceService invoiceService;

    public BillingAccountController(PlanService planService, InvoiceService invoiceService) {
        this.planService = planService;
        this.invoiceService = invoiceService;
    }

    @GetMapping("/plan")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PlanResponse>> getPlan(@RequestHeader("X-Tenant-ID") UUID tenantId) {
        return ResponseEntity.ok(new ApiResponse<>(HttpStatus.OK.value(), "Plan fetched successfully",
                planService.getPlan(tenantId)));
    }

    @PutMapping("/plan")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PlanResponse>> changePlan(@RequestHeader("X-Tenant-ID") UUID tenantId,
                                                                @Valid @RequestBody UpdatePlanRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(HttpStatus.OK.value(), "Plan updated successfully",
                planService.changePlan(tenantId, request.plan())));
    }

    @GetMapping("/invoice")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoice(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        YearMonth billingMonth = month != null ? month : YearMonth.now(ZoneOffset.UTC);
        return ResponseEntity.ok(new ApiResponse<>(HttpStatus.OK.value(), "Invoice calculated successfully",
                invoiceService.calculate(tenantId, billingMonth)));
    }
}
