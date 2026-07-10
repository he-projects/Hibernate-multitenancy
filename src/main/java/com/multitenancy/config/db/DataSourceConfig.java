package com.multitenancy.config.db;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;

import javax.sql.DataSource;

/**
 * Registers the master database datasource, JDBC template, and transaction manager.
 */
@Configuration
public class DataSourceConfig {

    /**
     * Binds {@code spring.datasource.*} properties for the shared master database.
     *
     * @return datasource properties loaded from application configuration
     */
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource")
    public DataSourceProperties masterDataSourceProperties() {
        return new DataSourceProperties();
    }

    /**
     * Builds the primary {@link DataSource} used for master-database access and
     * tenant metadata queries.
     *
     * @return initialized master datasource
     */
    @Bean
    @Primary
    public DataSource masterDataSource() {
        return masterDataSourceProperties().initializeDataSourceBuilder().build();
    }

    /**
     * Provides a JDBC template bound to the master datasource for direct SQL access.
     *
     * @param masterDataSource primary datasource bean
     * @return JDBC template for the master database
     */
    @Bean
    @Primary
    public JdbcTemplate masterJdbcTemplate(DataSource masterDataSource) {
        return new JdbcTemplate(masterDataSource);
    }

    /**
     * Creates a JPA transaction manager that propagates read-only state into
     * {@link TransactionContext} for the duration of each transaction.
     *
     * @param emf shared entity manager factory
     * @return primary platform transaction manager
     */
    @Bean(name = "transactionManager")
    @Primary
    public PlatformTransactionManager transactionManager(EntityManagerFactory emf) {
        return new JpaTransactionManager(emf) {
            /** Records whether the current transaction is read-only before it starts. */
            @Override
            protected void doBegin(Object transaction, TransactionDefinition definition) {
                TransactionContext.setReadOnly(definition.isReadOnly());
                super.doBegin(transaction, definition);
            }

            /** Clears thread-local transaction state after commit or rollback. */
            @Override
            protected void doCleanupAfterCompletion(Object transaction) {
                try {
                    super.doCleanupAfterCompletion(transaction);
                } finally {
                    TransactionContext.clear();
                }
            }
        };
    }
}
