package com.company.etl.tasklet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for PreSessionSqlTasklet (FR-MT-03).
 */
@ExtendWith(MockitoExtension.class)
class PreSessionSqlTaskletTest {

    @Mock
    private DataSource dwDataSource;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private ChunkContext chunkContext;

    @Mock
    private StepContext stepContext;

    @Mock
    private StepExecution stepExecution;

    @Mock
    private JobExecution jobExecution;

    @Mock
    private StepContribution contribution;

    private PreSessionSqlTasklet tasklet;

    @BeforeEach
    void setUp() throws Exception {
        when(chunkContext.getStepContext()).thenReturn(stepContext);
        when(stepContext.getStepExecution()).thenReturn(stepExecution);
        when(stepExecution.getJobExecutionId()).thenReturn(42L);

        tasklet = new PreSessionSqlTasklet(dwDataSource);
        // Replace the internal JdbcTemplate with mock via reflection
        java.lang.reflect.Field field = PreSessionSqlTasklet.class.getDeclaredField("dwJdbcTemplate");
        field.setAccessible(true);
        field.set(tasklet, jdbcTemplate);
    }

    @Test
    @DisplayName("execute() completes successfully and returns FINISHED")
    void shouldReturnFinished() throws Exception {
        RepeatStatus status = tasklet.execute(contribution, chunkContext);
        assertThat(status).isEqualTo(RepeatStatus.FINISHED);
    }

    @Test
    @DisplayName("execute() truncates ETL_RunLog_Staging")
    void shouldTruncateStagingTable() throws Exception {
        tasklet.execute(contribution, chunkContext);
        verify(jdbcTemplate).execute(contains("TRUNCATE TABLE dw.ETL_RunLog_Staging"));
    }

    @Test
    @DisplayName("execute() inserts ETL run log entry")
    void shouldInsertEtlRunLog() throws Exception {
        tasklet.execute(contribution, chunkContext);
        verify(jdbcTemplate).update(contains("INSERT INTO dw.ETL_RunLog"), eq("m_Product_Merchant_DW_Load"));
    }

    @Test
    @DisplayName("execute() creates backup table")
    void shouldCreateBackupTable() throws Exception {
        tasklet.execute(contribution, chunkContext);
        verify(jdbcTemplate).execute(contains("FACT_Product_Merchant_Summary_BKP"));
    }

    @Test
    @DisplayName("execute() updates statistics")
    void shouldUpdateStatistics() throws Exception {
        tasklet.execute(contribution, chunkContext);
        verify(jdbcTemplate).execute(contains("UPDATE STATISTICS dw.FACT_Product_Merchant_Summary"));
    }

    @Test
    @DisplayName("execute() executes exactly 3 execute() calls and 1 update() call")
    void shouldExecuteCorrectNumberOfSqlOperations() throws Exception {
        tasklet.execute(contribution, chunkContext);
        verify(jdbcTemplate, times(3)).execute(anyString());
        verify(jdbcTemplate, times(1)).update(anyString(), any(Object.class));
    }
}
