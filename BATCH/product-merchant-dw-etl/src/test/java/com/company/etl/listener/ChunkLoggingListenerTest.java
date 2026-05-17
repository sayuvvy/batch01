package com.company.etl.listener;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.scope.context.StepContext;

import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Unit tests for ChunkLoggingListener.
 */
class ChunkLoggingListenerTest {

    private final ChunkLoggingListener listener = new ChunkLoggingListener();

    @Test
    @DisplayName("beforeChunk logs without exception")
    void shouldLogBeforeChunkWithoutException() {
        assertThatCode(() -> listener.beforeChunk(buildChunkContext())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("afterChunk logs without exception")
    void shouldLogAfterChunkWithoutException() {
        assertThatCode(() -> listener.afterChunk(buildChunkContext())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("afterChunkError logs without exception")
    void shouldLogAfterChunkErrorWithoutException() {
        assertThatCode(() -> listener.afterChunkError(buildChunkContext())).doesNotThrowAnyException();
    }

    private ChunkContext buildChunkContext() {
        JobInstance instance = new JobInstance(1L, "testJob");
        JobExecution jobExec = new JobExecution(instance, new JobParameters());
        StepExecution stepExec = new StepExecution("testStep", jobExec);
        StepContext stepContext = new StepContext(stepExec);
        return new ChunkContext(stepContext);
    }
}
