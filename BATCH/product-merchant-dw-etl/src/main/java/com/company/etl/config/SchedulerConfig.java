package com.company.etl.config;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Spring Scheduler that triggers the productMerchantDwLoadJob.
 *
 * Schedule: Monday–Friday at 02:00 AM UTC (FR-SCH-01).
 * Date parameters auto-computed to yesterday's full day (FR-SCH-02).
 * Retry logic is delegated to Spring Batch job restart capability (FR-SCH-03).
 */
@Component
public class SchedulerConfig {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JobLauncher jobLauncher;
    private final Job         productMerchantDwLoadJob;

    public SchedulerConfig(
            JobLauncher jobLauncher,
            @Qualifier("productMerchantDwLoadJob") Job productMerchantDwLoadJob) {
        this.jobLauncher              = jobLauncher;
        this.productMerchantDwLoadJob = productMerchantDwLoadJob;
    }

    /**
     * Cron: 0 0 2 * * MON-FRI  → Mon–Fri at 02:00 AM UTC (FR-SCH-01).
     * fromDate = yesterday 00:00:00, toDate = yesterday 23:59:59 (FR-SCH-02).
     * A unique run timestamp is appended so that each run produces a distinct
     * JobInstance, preserving idempotency (job rule 6, 8).
     */
    @Scheduled(cron = "0 0 2 * * MON-FRI", zone = "UTC")
    public void launchDailyEtlJob() throws Exception {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        String fromDate = yesterday.atStartOfDay().format(DATE_FMT);
        String toDate   = yesterday.atTime(23, 59, 59).format(DATE_FMT);

        JobParameters params = new JobParametersBuilder()
                .addString("fromDate",    fromDate)
                .addString("toDate",      toDate)
                .addLocalDateTime("runAt", LocalDateTime.now())
                .toJobParameters();

        jobLauncher.run(productMerchantDwLoadJob, params);
    }
}
