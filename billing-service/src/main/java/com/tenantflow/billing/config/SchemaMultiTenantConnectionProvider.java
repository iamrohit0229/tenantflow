package com.tenantflow.billing.config;

import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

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
        // Reset to public schema before returning to pool (security)
        try {
            connection.createStatement().execute("SET search_path TO public");
        } catch (SQLException e) {
            // Log but don't fail — connection is being returned anyway
            System.err.println("Failed to reset search_path: " + e.getMessage());
        }
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        final Connection connection = getAnyConnection();
        try {
            // Switch to tenant's schema
            connection.createStatement().execute("SET search_path TO " + tenantIdentifier);
        } catch (SQLException e) {
            releaseAnyConnection(connection);
            throw new SQLException("Failed to set schema: " + tenantIdentifier, e);
        }
        return connection;
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        // Reset to public before returning to pool
        try {
            connection.createStatement().execute("SET search_path TO public");
        } catch (SQLException e) {
            System.err.println("Failed to reset search_path: " + e.getMessage());
        }
        connection.close();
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
