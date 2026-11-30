package com.tenantflow.billing.service;

import com.tenantflow.billing.context.TenantSchemaNames;
import com.tenantflow.billing.exception.TenantResolutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Creates billing-service's own tables inside a tenant schema the first time that tenant is seen.
 * The schema itself is created by tenant-service; the tables stay owned by this service.
 */
@Component
public class TenantSchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(TenantSchemaInitializer.class);
    private static final Resource TENANT_SCHEMA_SCRIPT = new ClassPathResource("db/tenant-schema.sql");

    private final DataSource dataSource;
    private final Set<String> initializedSchemas = ConcurrentHashMap.newKeySet();

    public TenantSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void ensureInitialized(String schemaName) {
        if (initializedSchemas.contains(schemaName)) {
            return;
        }
        String quotedSchema = TenantSchemaNames.quote(schemaName);

        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                // Concurrent CREATE TABLE IF NOT EXISTS can still collide in PostgreSQL; serialize per schema.
                try (PreparedStatement lock = connection.prepareStatement("SELECT pg_advisory_xact_lock(hashtext(?))")) {
                    lock.setString(1, schemaName);
                    lock.execute();
                }
                try (Statement statement = connection.createStatement()) {
                    // SET LOCAL ends with the transaction, so the pooled connection isn't left pointing at this tenant.
                    statement.execute("SET LOCAL search_path TO " + quotedSchema);
                }
                ScriptUtils.executeSqlScript(connection, TENANT_SCHEMA_SCRIPT);
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException | RuntimeException ex) {
            log.error("Failed to initialize billing tables in schema {}", schemaName, ex);
            throw new TenantResolutionException(HttpStatus.INTERNAL_SERVER_ERROR, "Tenant schema could not be initialized");
        }

        initializedSchemas.add(schemaName);
    }
}
