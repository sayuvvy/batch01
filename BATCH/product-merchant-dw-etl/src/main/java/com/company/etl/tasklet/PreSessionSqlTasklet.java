package com.company.etl.tasklet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * Pre-session SQL Tasklet (FR-MT-03).
 *
 * Executes 4 SQL operations against the DW target before the chunk step:
 *  1. Truncate ETL_RunLog_Staging  (clean staging)
 *  2. Insert into ETL_RunLog        (audit log run start)
 *  3. Backup FACT_Product_Merchant_Summary → _BKP  (rollback safety)
 *  4. Update Statistics             (optimizer performance)
 *
 * Tasklet = control / pre-processing logic only (step rule 8, job rule 11).
 * Idempotent – re-execution is safe (job rule 6).
 */
@Component("preSessionSqlTasklet")
public class PreSessionSqlTasklet implements Tasklet {

    private static final Logger log = LoggerFactory.getLogger(PreSessionSqlTasklet.class);

    private static final String MAPPING_NAME = "m_Product_Merchant_DW_Load";

    private final JdbcTemplate dwJdbcTemplate;

    public PreSessionSqlTasklet(@Qualifier("dwDataSource") DataSource dwDataSource) {
        this.dwJdbcTemplate = new JdbcTemplate(dwDataSource);
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        long jobExecutionId = chunkContext.getStepContext().getStepExecution().getJobExecutionId();
        log.info("[PRE-SESSION] Starting pre-session SQL | JobExecutionId={}", jobExecutionId);

        /* Step 1: Clean staging area */
        log.info("[PRE-SESSION] Step 1: Truncating ETL_RunLog_Staging");
        dwJdbcTemplate.execute("TRUNCATE TABLE dw.ETL_RunLog_Staging");

        /* Step 2: Log ETL run start */
        log.info("[PRE-SESSION] Step 2: Inserting ETL run log entry");
        dwJdbcTemplate.update(
                "INSERT INTO dw.ETL_RunLog (RunID, MappingName, StartTime, Status) " +
                "VALUES (NEWID(), ?, GETDATE(), 'RUNNING')",
                MAPPING_NAME);

        /* Step 3: Backup target table (idempotent – drops existing BKP first) */
        log.info("[PRE-SESSION] Step 3: Backing up FACT_Product_Merchant_Summary");
        dwJdbcTemplate.execute(
                "IF OBJECT_ID('dw.FACT_Product_Merchant_Summary_BKP', 'U') IS NOT NULL " +
                "DROP TABLE dw.FACT_Product_Merchant_Summary_BKP; " +
                "SELECT * INTO dw.FACT_Product_Merchant_Summary_BKP " +
                "FROM dw.FACT_Product_Merchant_Summary");

        /* Step 4: Update statistics for query optimizer */
        log.info("[PRE-SESSION] Step 4: Updating statistics on FACT_Product_Merchant_Summary");
        dwJdbcTemplate.execute("UPDATE STATISTICS dw.FACT_Product_Merchant_Summary WITH FULLSCAN");

        log.info("[PRE-SESSION] Pre-session SQL completed | JobExecutionId={}", jobExecutionId);
        return RepeatStatus.FINISHED;
    }
}
