package com.tenantflow.billing.config;

import com.tenantflow.billing.context.TenantSchemaNames;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Provides database connections with schema routing for multi-tenancy.
 * 
 * For each connection:
 * 1. Obtain connection from DataSource
 * 2. Execute SET search_path = <schema_name>
 * 3. Return to Hibernate
 * 
 * On release:
 * 1. Reset search_path to public (security)
 * 2. Return connection to pool
 */
@Component
public class SchemaMultiTenantConnectionProvider implements MultiTenantConnectionProvider<String> {

    private final DataSource dataSource;

    public SchemaMultiTenantConnectionProvider(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        final Connection connection = getAnyConnection();
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO " + TenantSchemaNames.quote(tenantIdentifier));
        } catch (SQLException | RuntimeException ex) {
            connection.close();
            throw ex;
        }
        return connection;
    }

    // Reset before returning to the pool, otherwise the next borrower inherits this tenant's schema.
    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO public");
        } finally {
            connection.close();
        }
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        return null;
    }
}
