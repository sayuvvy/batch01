package com.company.etl.listener;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.JobParameters;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Unit tests for JobLoggingListener.
 */
class JobLoggingListenerTest {

    private final JobLoggingListener listener = new JobLoggingListener();

    @Test
    @DisplayName("beforeJob logs without exception")
    void shouldLogBeforeJobWithoutException() {
        JobExecution exec = buildJobExecution(BatchStatus.STARTED);
        assertThatCode(() -> listener.beforeJob(exec)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("afterJob logs COMPLETED without exception")
    void shouldLogAfterJobCompletedWithoutException() {
        JobExecution exec = buildJobExecution(BatchStatus.COMPLETED);
        assertThatCode(() -> listener.afterJob(exec)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("afterJob logs FAILED without exception")
    void shouldLogAfterJobFailedWithoutException() {
        JobExecution exec = buildJobExecution(BatchStatus.FAILED);
        exec.addFailureException(new RuntimeException("Test failure"));
        assertThatCode(() -> listener.afterJob(exec)).doesNotThrowAnyException();
    }

    private JobExecution buildJobExecution(BatchStatus status) {
        JobInstance instance = new JobInstance(1L, "productMerchantDwLoadJob");
        JobExecution exec = new JobExecution(instance, new JobParameters());
        exec.setStatus(status);
        exec.setStartTime(LocalDateTime.now().minusMinutes(5));
        exec.setEndTime(LocalDateTime.now());
        return exec;
    }
}
