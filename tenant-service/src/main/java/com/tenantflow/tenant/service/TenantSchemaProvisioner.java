package com.tenantflow.tenant.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class TenantSchemaProvisioner {

    // Identifiers can't be bound as JDBC parameters, so the name is allowlisted before being quoted into DDL.
    private static final Pattern SCHEMA_NAME = Pattern.compile("^tenant_[a-z0-9_]{1,56}$");

    private final JdbcTemplate jdbcTemplate;

    public TenantSchemaProvisioner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void createSchema(String schemaName) {
        if (schemaName == null || !SCHEMA_NAME.matcher(schemaName).matches()) {
            throw new IllegalArgumentException("Invalid tenant schema name: " + schemaName);
        }
        jdbcTemplate.execute("CREATE SCHEMA \"" + schemaName + "\"");
    }
}
