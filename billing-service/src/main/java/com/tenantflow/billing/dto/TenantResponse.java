package com.tenantflow.billing.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * The subset of tenant-service's tenant payload that billing-service needs for schema routing.
 */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TenantResponse {

    private UUID id;
    private String schemaName;
}
