package com.company.etl.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ChunkListener;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.stereotype.Component;

/**
 * Logs chunk lifecycle events for throughput monitoring (job rule 12, NFR-06).
 * Logs chunk index, step name, and any chunk-level exceptions.
 * Stateless (step rule 6).
 */
@Component
public class ChunkLoggingListener implements ChunkListener {

    private static final Logger log = LoggerFactory.getLogger(ChunkLoggingListener.class);

    @Override
    public void beforeChunk(ChunkContext context) {
        log.debug("[CHUNK] Before chunk | StepName={} | JobExecutionId={}",
                context.getStepContext().getStepName(),
                context.getStepContext().getStepExecution().getJobExecutionId());
    }

    @Override
    public void afterChunk(ChunkContext context) {
        log.info("[CHUNK] After chunk | StepName={} | JobExecutionId={} | ItemCount={}",
                context.getStepContext().getStepName(),
                context.getStepContext().getStepExecution().getJobExecutionId(),
                context.getStepContext().getStepExecution().getWriteCount());
    }

    @Override
    public void afterChunkError(ChunkContext context) {
        log.error("[CHUNK] Chunk error | StepName={} | JobExecutionId={}",
                context.getStepContext().getStepName(),
                context.getStepContext().getStepExecution().getJobExecutionId());
    }
}
