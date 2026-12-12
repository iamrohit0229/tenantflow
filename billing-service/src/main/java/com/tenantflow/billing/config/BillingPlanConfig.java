package com.tenantflow.billing.config;

import com.tenantflow.billing.filter.PlanLimitInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(BillingPlanProperties.class)
public class BillingPlanConfig implements WebMvcConfigurer {

    private final PlanLimitInterceptor planLimitInterceptor;

    public BillingPlanConfig(PlanLimitInterceptor planLimitInterceptor) {
        this.planLimitInterceptor = planLimitInterceptor;
    }

    // Only tenant business endpoints are limited; plan, invoice and usage stay reachable so an admin can upgrade.
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(planLimitInterceptor).addPathPatterns("/api/billing/notes", "/api/billing/notes/**");
    }
}
