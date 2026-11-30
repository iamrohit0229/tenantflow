package com.tenantflow.billing.context;

import java.util.regex.Pattern;

public final class TenantSchemaNames {

    // Schema names get interpolated into SQL (identifiers can't be bound), so only this shape is accepted.
    private static final Pattern VALID = Pattern.compile("^(public|tenant_[a-z0-9_]{1,56})$");

    private TenantSchemaNames() {
    }

    public static boolean isValid(String schemaName) {
        return schemaName != null && VALID.matcher(schemaName).matches();
    }

    public static String quote(String schemaName) {
        if (!isValid(schemaName)) {
            throw new IllegalArgumentException("Invalid tenant schema name: " + schemaName);
        }
        return "\"" + schemaName + "\"";
    }
}
