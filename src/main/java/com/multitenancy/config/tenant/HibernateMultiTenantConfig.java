package com.multitenancy.config.tenant;

import lombok.RequiredArgsConstructor;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class HibernateMultiTenantConfig implements HibernatePropertiesCustomizer {

    private final MultiTenantConnectionProviderImpl connectionProvider;
    private final CurrentTenantIdentifierResolverImpl tenantResolver;

    @Override
    public void customize(Map<String, Object> props) {
        props.put("hibernate.multiTenancy", "DATABASE");
        props.put(AvailableSettings.MULTI_TENANT_CONNECTION_PROVIDER, connectionProvider);
        props.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, tenantResolver);
    }
}
