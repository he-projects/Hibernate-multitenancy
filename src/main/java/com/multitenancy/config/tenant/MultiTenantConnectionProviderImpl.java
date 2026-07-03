package com.multitenancy.config.tenant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

@Component
@RequiredArgsConstructor
@Slf4j
public class MultiTenantConnectionProviderImpl implements MultiTenantConnectionProvider<Long> {

    private final TenantDataSourceProvider provider;

    @Override
    public Connection getAnyConnection() throws SQLException {
        return provider.getDataSource(0L).getConnection();
    }

    @Override
    public Connection getConnection(Long tenantId) throws SQLException {
        Long tempTenantId = TenantContext.getTemp();
        if (!Objects.isNull(tempTenantId) && !tempTenantId.equals(tenantId)) {
            log.debug("Overriding tenant {} with temp tenant {}", tenantId, tempTenantId);
            tenantId = tempTenantId;
        }
        Long resolved = Objects.isNull(tenantId) ? 0L : tenantId;
        log.debug("Acquiring connection for tenantId={}", resolved);
        return provider.getDataSource(resolved).getConnection();
    }

    @Override
    public void releaseConnection(Long tenantIdentifier, Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class unwrapType) {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        return null;
    }
}
