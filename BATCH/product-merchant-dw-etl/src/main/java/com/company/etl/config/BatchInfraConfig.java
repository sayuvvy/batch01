package com.company.etl.config;

import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.repository.support.JobRepositoryFactoryBean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * Explicit Spring Batch JobRepository configuration.
 *
 * Spring Batch requires a persistent store for job metadata:
 *   BATCH_JOB_INSTANCE, BATCH_JOB_EXECUTION, BATCH_JOB_EXECUTION_PARAMS,
 *   BATCH_STEP_EXECUTION, BATCH_STEP_EXECUTION_CONTEXT,
 *   BATCH_JOB_EXECUTION_CONTEXT, BATCH_SEQUENCE (or equivalent sequences).
 *
 * Design decision:
 *   Job metadata is stored in a DEDICATED SQL Server instance: metadb02.
 *   This isolates Batch execution history from DW data (DataWarehouseDB),
 *   allowing independent:
 *     - Backup / restore cadence   (metadata retained longer than DW staging)
 *     - Retention policies         (purge old BATCH_* rows without touching DW)
 *     - Performance tuning         (no Batch table scans competing with DW queries)
 *     - Security ACLs              (DBA can restrict BATCH_* access separately)
 *
 * Connection: spring.datasource.meta  →  metadb02 SQL Server instance
 *
 * Schema creation:
 *   spring.batch.jdbc.initialize-schema=always  →  Spring Boot auto-creates
 *   the BATCH_* tables in metaDataSource on every startup (dev/test).
 *   For production, set to 'never' and apply the schema script manually once:
 *     org/springframework/batch/core/schema-sqlserver.sql  (inside spring-batch-core jar)
 *
 * Table prefix:
 *   Default "BATCH_" places tables in metadb02's default [dbo] schema.
 *   Change to "batch.BATCH_" if the DBA creates a dedicated [batch] schema.
 */
@Configuration
public class BatchInfraConfig {

    /**
     * JobRepository bound exclusively to metaDataSource (metadb02) +
     * metaTransactionManager.
     *
     * Decoupled from dwDataSource so DW step transactions and Batch metadata
     * transactions are managed independently — no XA / distributed transaction
     * required because each operates on its own connection.
     */
    @Bean
    @Primary
    public JobRepository jobRepository(
            @Qualifier("metaDataSource") DataSource metaDataSource,
            @Qualifier("metaTransactionManager") PlatformTransactionManager metaTransactionManager)
            throws Exception {

        JobRepositoryFactoryBean factory = new JobRepositoryFactoryBean();

        // ── Datasource: metadb02 (dedicated Batch metadata instance) ──────────
        factory.setDataSource(metaDataSource);

        // ── Transaction manager: metaTransactionManager ───────────────────────
        factory.setTransactionManager(metaTransactionManager);

        // ── Table prefix: "BATCH_" in [dbo] schema of metadb02 ───────────────
        // Change to "batch.BATCH_" to use a dedicated [batch] schema:
        //   factory.setTablePrefix("batch.BATCH_");
        factory.setTablePrefix("BATCH_");

        // ── Isolation level for job-instance creation lock ────────────────────
        // SERIALIZABLE prevents duplicate JobInstance rows under concurrent
        // scheduler triggers (e.g. two nodes firing at the same second).
        factory.setIsolationLevelForCreate("ISOLATION_SERIALIZABLE");

        // ── Validate datasource connection on factory initialisation ──────────
        factory.setValidateTransactionState(true);

        factory.afterPropertiesSet();
        return factory.getObject();
    }
}
