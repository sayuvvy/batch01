package com.company.etl.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * LOCAL-ONLY REST controller to trigger the ETL job on demand.
 *
 * Active only when spring.profiles.active=local (never deployed to higher envs).
 *
 * Usage:
 *   POST http://localhost:8080/local/job/run
 *   POST http://localhost:8080/local/job/run?fromDate=2026-04-01T00:00:00&toDate=2026-04-07T23:59:59
 */
@RestController
@RequestMapping("/local/job")
@Profile("local")
public class LocalJobLauncherController {

    private static final Logger log = LoggerFactory.getLogger(LocalJobLauncherController.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final JobLauncher jobLauncher;
    private final Job productMerchantDwLoadJob;

    public LocalJobLauncherController(JobLauncher jobLauncher,
                                      @Qualifier("productMerchantDwLoadJob") Job productMerchantDwLoadJob) {
        this.jobLauncher            = jobLauncher;
        this.productMerchantDwLoadJob = productMerchantDwLoadJob;
    }

    /**
     * Trigger the job with optional fromDate / toDate overrides.
     * Defaults to yesterday's full day window if not supplied.
     */
    @PostMapping("/run")
    public String runJob(
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate) {

        LocalDate yesterday  = LocalDate.now().minusDays(1);
        String resolvedFrom  = (fromDate != null && !fromDate.isBlank())
                ? fromDate
                : yesterday.atStartOfDay().format(FMT);
        String resolvedTo    = (toDate != null && !toDate.isBlank())
                ? toDate
                : yesterday.atTime(23, 59, 59).format(FMT);

        log.info("[LOCAL] Triggering job | fromDate={} | toDate={}", resolvedFrom, resolvedTo);

        try {
            JobParameters params = new JobParametersBuilder()
                    .addString("fromDate", resolvedFrom)
                    .addString("toDate",   resolvedTo)
                    .addString("runAt",    LocalDateTime.now().format(FMT))
                    .toJobParameters();

            var execution = jobLauncher.run(productMerchantDwLoadJob, params);
            String msg = String.format("Job launched | ExecutionId=%d | Status=%s",
                    execution.getId(), execution.getStatus());
            log.info("[LOCAL] {}", msg);
            return msg;

        } catch (Exception ex) {
            log.error("[LOCAL] Job launch failed: {}", ex.getMessage(), ex);
            return "Job launch FAILED: " + ex.getMessage();
        }
    }
}
