package com.company.etl.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * DataSource configuration for the four SQL Server instances:
 *  - productDataSource  : ProductDB    — source read   (FR-SRC-01)
 *  - merchantDataSource : MerchantDB   — source read   (FR-SRC-02)
 *  - dwDataSource       : DataWarehouseDB — target write (FR-TGT-01)  [@Primary]
 *  - metaDataSource     : metadb02     — Spring Batch JobRepository metadata only
 *
 * Keeping Batch metadata in a dedicated instance (metadb02) isolates job
 * execution history from DW data, allows independent backup/retention policies,
 * and prevents Batch table growth from affecting DW query performance.
 *
 * All credentials are parameterized via application.yml (NFR-10).
 * SSL encryption is enforced via JDBC URL properties (NFR-04).
 */
@Configuration
public class DataSourceConfig {

    /* ──────────────────── Product DataSource ──────────────────── */

    @Bean(name = "productDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.product")
    public DataSource productDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "productTransactionManager")
    public PlatformTransactionManager productTransactionManager(
            @Qualifier("productDataSource") DataSource productDataSource) {
        return new DataSourceTransactionManager(productDataSource);
    }

    /* ──────────────────── Merchant DataSource ──────────────────── */

    @Bean(name = "merchantDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.merchant")
    public DataSource merchantDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "merchantTransactionManager")
    public PlatformTransactionManager merchantTransactionManager(
            @Qualifier("merchantDataSource") DataSource merchantDataSource) {
        return new DataSourceTransactionManager(merchantDataSource);
    }

    /* ──────────── DW DataSource (primary / target writes) ─────── */

    @Primary
    @Bean(name = "dwDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.dw")
    public DataSource dwDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Primary
    @Bean(name = "dwTransactionManager")
    public PlatformTransactionManager dwTransactionManager(
            @Qualifier("dwDataSource") DataSource dwDataSource) {
        return new DataSourceTransactionManager(dwDataSource);
    }

    /* ──────── Meta DataSource (metadb02 / Spring Batch JobRepository) ──── */

    @Bean(name = "metaDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.meta")
    public DataSource metaDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "metaTransactionManager")
    public PlatformTransactionManager metaTransactionManager(
            @Qualifier("metaDataSource") DataSource metaDataSource) {
        return new DataSourceTransactionManager(metaDataSource);
    }
}
