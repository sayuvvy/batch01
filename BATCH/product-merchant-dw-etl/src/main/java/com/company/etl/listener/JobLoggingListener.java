package com.company.etl.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.stereotype.Component;

/**
 * Logs job lifecycle events: before and after job execution.
 * Tracks job execution ID, parameters, status, and duration (job rule 10, NFR-06).
 */
@Component
public class JobLoggingListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(JobLoggingListener.class);

    @Override
    public void beforeJob(JobExecution jobExecution) {
        log.info("""
                [JOB] Starting | JobName={} | JobExecutionId={} | Params={}""",
                jobExecution.getJobInstance().getJobName(),
                jobExecution.getId(),
                jobExecution.getJobParameters());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        long durationMs = jobExecution.getEndTime() != null && jobExecution.getStartTime() != null
                ? java.time.Duration.between(jobExecution.getStartTime(), jobExecution.getEndTime()).toMillis()
                : -1L;

        log.info("""
                [JOB] Completed | JobName={} | JobExecutionId={} | Status={} | DurationMs={}""",
                jobExecution.getJobInstance().getJobName(),
                jobExecution.getId(),
                jobExecution.getStatus(),
                durationMs);

        if (!jobExecution.getAllFailureExceptions().isEmpty()) {
            jobExecution.getAllFailureExceptions().forEach(ex ->
                    log.error("[JOB] Failure exception | JobExecutionId={} | Error={}",
                            jobExecution.getId(), ex.getMessage(), ex));
        }
    }
}
