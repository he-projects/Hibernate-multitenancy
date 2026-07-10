package com.multitenancy.config.tenant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Supplies JDBC connections to Hibernate based on the resolved tenant identifier.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MultiTenantConnectionProviderImpl implements MultiTenantConnectionProvider<Long> {

    private final TenantDataSourceProvider provider;

    /**
     * Returns a connection from the master datasource when no tenant is specified.
     *
     * @return JDBC connection for the default (master) database
     * @throws SQLException if the connection cannot be obtained
     */
    @Override
    public Connection getAnyConnection() throws SQLException {
        return provider.getDataSource(0L).getConnection();
    }

    /**
     * Acquires a connection for the given tenant, honoring any temporary tenant
     * override set via {@link TenantContext#setTemp(Long)}.
     *
     * @param tenantId Hibernate-resolved tenant identifier
     * @return JDBC connection for the target tenant database
     * @throws SQLException if the connection cannot be obtained
     */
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

    /**
     * Closes a tenant-specific connection after Hibernate finishes using it.
     *
     * @param tenantIdentifier tenant that owned the connection
     * @param connection       connection to release
     * @throws SQLException if closing the connection fails
     */
    @Override
    public void releaseConnection(Long tenantIdentifier, Connection connection) throws SQLException {
        connection.close();
    }

    /**
     * Closes a connection obtained via {@link #getAnyConnection()}.
     *
     * @param connection connection to release
     * @throws SQLException if closing the connection fails
     */
    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    /**
     * Disables aggressive connection release; pools manage connection lifecycle.
     *
     * @return {@code false} because connections are returned to the pool explicitly
     */
    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    /**
     * Indicates this provider cannot be unwrapped to another type.
     *
     * @param unwrapType requested unwrap target class
     * @return {@code false} for all types
     */
    @Override
    public boolean isUnwrappableAs(Class unwrapType) {
        return false;
    }

    /**
     * Unwrapping is not supported by this provider.
     *
     * @param unwrapType requested unwrap target class
     * @param <T>        target type parameter
     * @return always {@code null}
     */
    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        return null;
    }
}
