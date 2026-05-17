package com.company.etl.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.stereotype.Component;

/**
 * Logs step lifecycle events and metrics (job rule 10, NFR-06).
 * Logs read/write/skip counts, commit/rollback counts, and duration.
 * Stateless – all state is read from StepExecution (step rule 6).
 */
@Component
public class StepLoggingListener implements StepExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(StepLoggingListener.class);

    @Override
    public void beforeStep(StepExecution stepExecution) {
        log.info("[STEP] Starting | StepName={} | JobExecutionId={}",
                stepExecution.getStepName(),
                stepExecution.getJobExecutionId());
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        log.info("""
                [STEP] Completed | StepName={} | JobExecutionId={} | ExitStatus={} \
                | ReadCount={} | WriteCount={} | CommitCount={} | RollbackCount={} | SkipCount={}""",
                stepExecution.getStepName(),
                stepExecution.getJobExecutionId(),
                stepExecution.getExitStatus().getExitCode(),
                stepExecution.getReadCount(),
                stepExecution.getWriteCount(),
                stepExecution.getCommitCount(),
                stepExecution.getRollbackCount(),
                stepExecution.getSkipCount());

        return stepExecution.getExitStatus();
    }
}
