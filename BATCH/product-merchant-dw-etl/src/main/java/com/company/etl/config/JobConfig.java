package com.company.etl.config;

import com.company.etl.listener.ChunkLoggingListener;
import com.company.etl.listener.JobLoggingListener;
import com.company.etl.listener.StepLoggingListener;
import com.company.etl.model.ProductRecord;
import com.company.etl.model.EnrichedProductMerchant;
import com.company.etl.interceptor.DqStepExecutionListener;
import com.company.etl.policy.EtlSkipRetryPolicy;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Spring Batch Job configuration.
 *
 * Job: productMerchantDwLoadJob
 *   Step 1: preSessionSqlStep   – Tasklet: staging cleanup, ETL log, backup, stats (FR-MT-03)
 *   Step 2: productExtractStep  – Chunk: read Product → enrich/validate → write to DW (FR-SRC-01, FR-TRN-01..09)
 *   Step 3: postJobNotifyStep   – Tasklet: send email notification based on row counts (FR-TF-04, FR-NOTIFY-01..03)
 *
 * Rules applied:
 *  - JobBuilder used (no deprecated JobBuilderFactory) – job rule 16
 *  - StepBuilder used (no deprecated StepBuilderFactory) – step rule 11
 *  - Job is restartable and idempotent – job rule 6
 *  - saveState enabled – job rule 8
 *  - Job/Step listeners registered – job rule 10
 *  - Chunk size 1000 – job rule 3
 *  - Skip + Retry policy – job rule 4/5
 *  - Transaction manager wired – job rule 2
 *  - JobRepository wired – job rule 1
 */
@Configuration
public class JobConfig {

    private static final String JOB_NAME  = "productMerchantDwLoadJob";
    private static final int    CHUNK_SIZE = 1000;

    private final JobRepository            jobRepository;
    private final PlatformTransactionManager dwTransactionManager;
    private final JobLoggingListener        jobLoggingListener;
    private final StepLoggingListener       stepLoggingListener;
    private final ChunkLoggingListener      chunkLoggingListener;
    private final DqStepExecutionListener   dqStepExecutionListener;
    private final EtlSkipRetryPolicy        etlSkipRetryPolicy;

    public JobConfig(
            JobRepository jobRepository,
            @Qualifier("dwTransactionManager") PlatformTransactionManager dwTransactionManager,
            JobLoggingListener jobLoggingListener,
            StepLoggingListener stepLoggingListener,
            ChunkLoggingListener chunkLoggingListener,
            DqStepExecutionListener dqStepExecutionListener,
            EtlSkipRetryPolicy etlSkipRetryPolicy) {
        this.jobRepository           = jobRepository;
        this.dwTransactionManager    = dwTransactionManager;
        this.jobLoggingListener      = jobLoggingListener;
        this.stepLoggingListener     = stepLoggingListener;
        this.chunkLoggingListener    = chunkLoggingListener;
        this.dqStepExecutionListener = dqStepExecutionListener;
        this.etlSkipRetryPolicy      = etlSkipRetryPolicy;
    }

    /**
     * Main ETL Job: productMerchantDwLoadJob.
     * Restartable and idempotent – re-running produces the same final outcome (job rule 6).
     */
    @Bean(name = JOB_NAME)
    public Job productMerchantDwLoadJob(
            @Qualifier("preSessionSqlStep")  Step preSessionSqlStep,
            @Qualifier("productExtractStep") Step productExtractStep,
            @Qualifier("postJobNotifyStep")  Step postJobNotifyStep) {

        return new JobBuilder(JOB_NAME, jobRepository)
                .listener(jobLoggingListener)
                .start(preSessionSqlStep)
                .next(productExtractStep)
                .next(postJobNotifyStep)
                .build();
    }

    /**
     * Step 1 – Pre-session SQL Tasklet.
     * Performs staging cleanup, ETL run logging, target backup and stats update (FR-MT-03).
     * Responsibility: control / pre-processing logic only (step rule 8).
     */
    @Bean(name = "preSessionSqlStep")
    public Step preSessionSqlStep(
            @Qualifier("preSessionSqlTasklet")
            org.springframework.batch.core.step.tasklet.Tasklet preSessionSqlTasklet) {

        return new StepBuilder("preSessionSqlStep", jobRepository)
                .tasklet(preSessionSqlTasklet, dwTransactionManager)
                .listener(stepLoggingListener)
                .build();
    }

    /**
     * Step 2 – Product extract & enrich chunk step.
     * Reads Product records, applies DQ + enrichment + join + routing + aggregation,
     * then writes to dw.FACT_Product_Merchant_Summary (FR-SRC-01..03, FR-TRN-01..09, FR-TGT-01).
     * Chunk size = 1000 (job rule 3).
     * Skip / Retry wired via EtlSkipRetryPolicy (job rules 4/5).
     */
    @Bean(name = "productExtractStep")
    public Step productExtractStep(
            @Qualifier("productPagingItemReader")
            ItemReader<ProductRecord> productPagingItemReader,
            @Qualifier("productMerchantProcessor")
            ItemProcessor<ProductRecord, EnrichedProductMerchant> productMerchantProcessor,
            @Qualifier("dwFactTableWriter")
            ItemWriter<EnrichedProductMerchant> dwFactTableWriter) {

        return new StepBuilder("productExtractStep", jobRepository)
                .<ProductRecord, EnrichedProductMerchant>chunk(CHUNK_SIZE, dwTransactionManager)
                .reader(productPagingItemReader)
                .processor(productMerchantProcessor)
                .writer(dwFactTableWriter)
                .faultTolerant()
                .skipPolicy(etlSkipRetryPolicy)
                .retryPolicy(etlSkipRetryPolicy)
                .listener(stepLoggingListener)
                .listener(chunkLoggingListener)
                .listener(dqStepExecutionListener)
                .build();
    }

    /**
     * Step 3 – Post-job notification Tasklet.
     * Evaluates row counts and dispatches Success / Warning / Failure email (FR-NOTIFY-01..03).
     * Responsibility: notification logic only (step rule 8).
     */
    @Bean(name = "postJobNotifyStep")
    public Step postJobNotifyStep(
            @Qualifier("emailNotificationTasklet")
            org.springframework.batch.core.step.tasklet.Tasklet emailNotificationTasklet) {

        return new StepBuilder("postJobNotifyStep", jobRepository)
                .tasklet(emailNotificationTasklet, dwTransactionManager)
                .listener(stepLoggingListener)
                .build();
    }
}
