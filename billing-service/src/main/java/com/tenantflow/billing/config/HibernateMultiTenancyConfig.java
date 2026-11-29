package com.tenantflow.billing.config;

import org.springframework.boot.autoconfigure.orm.jpa.HibernateProperties;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateSettings;
import org.springframework.boot.autoconfigure.orm.jpa.JpaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * Hibernate multi-tenancy configuration.
 * 
 * Enables SCHEMA_LEVEL multi-tenancy with custom connection provider
 * and tenant identifier resolver.
 * 
 * For Hibernate 6 with Spring Boot 3.2, these beans are auto-detected
 * and wired by Spring's JPA auto-configuration.
 */
@Configuration
public class HibernateMultiTenancyConfig {

    private final TenantIdentifierResolver tenantIdentifierResolver;
    private final SchemaMultiTenantConnectionProvider connectionProvider;
    private final JpaProperties jpaProperties;

    public HibernateMultiTenancyConfig(
            TenantIdentifierResolver tenantIdentifierResolver,
            SchemaMultiTenantConnectionProvider connectionProvider,
            JpaProperties jpaProperties) {
        this.tenantIdentifierResolver = tenantIdentifierResolver;
        this.connectionProvider = connectionProvider;
        this.jpaProperties = jpaProperties;
    }

    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
        LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();
        emf.setDataSource(dataSource);
        emf.setPackagesToScan("com.tenantflow.billing.entity");
        emf.setJpaVendorAdapter(new HibernateJpaVendorAdapter());

        // Merge JPA properties with multi-tenancy settings
        Map<String, Object> properties = new HashMap<>(getJpaProperties());
        properties.put("hibernate.multiTenancy", "SCHEMA");
        properties.put("hibernate.multi_tenant_identifier_resolver", tenantIdentifierResolver);
        properties.put("hibernate.multi_tenant_connection_provider", connectionProvider);

        emf.setJpaPropertyMap(properties);
        return emf;
    }

    /**
     * Extract JPA properties from application config.
     */
    private Map<String, Object> getJpaProperties() {
        HibernateProperties hibernateProperties = new HibernateProperties();
        return hibernateProperties.determineHibernateProperties(
                jpaProperties.getProperties(),
                new HibernateSettings()
        );
    }
}
