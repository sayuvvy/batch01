package com.company.etl.interceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.stereotype.Component;

/**
 * StepExecutionListener that tracks DQ rejection metrics per step.
 *
 * Captures skip counts (DQ rejections) from StepExecution after each step
 * and logs them for NFR-06 (auditability) and FR-DQ-06 (rejection tracking).
 *
 * This class is stateless – all state is read directly from StepExecution (step rule 6).
 */
@Component
public class DqStepExecutionListener implements StepExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(DqStepExecutionListener.class);

    @Override
    public void beforeStep(StepExecution stepExecution) {
        log.info("[DQ-Interceptor] Step '{}' starting | JobExecutionId={}",
                stepExecution.getStepName(),
                stepExecution.getJobExecutionId());
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        long skipCount   = stepExecution.getSkipCount();
        long readCount   = stepExecution.getReadCount();
        long writeCount  = stepExecution.getWriteCount();
        long filterCount = stepExecution.getFilterCount();

        log.info("""
                [DQ-Interceptor] Step '{}' completed | JobExecutionId={} \
                | ReadCount={} | WriteCount={} | FilterCount={} | SkipCount={}""",
                stepExecution.getStepName(),
                stepExecution.getJobExecutionId(),
                readCount, writeCount, filterCount, skipCount);

        if (skipCount > 0) {
            log.warn("[DQ-Interceptor] {} row(s) skipped/rejected in step '{}'",
                    skipCount, stepExecution.getStepName());
        }
        return stepExecution.getExitStatus();
    }
}
