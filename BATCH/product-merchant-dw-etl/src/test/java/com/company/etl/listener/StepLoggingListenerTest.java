package com.company.etl.listener;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.StepExecution;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for StepLoggingListener.
 */
class StepLoggingListenerTest {

    private final StepLoggingListener listener = new StepLoggingListener();

    @Test
    @DisplayName("beforeStep logs without exception")
    void shouldLogBeforeStepWithoutException() {
        StepExecution step = buildStepExecution("testStep");
        assertThatCode(() -> listener.beforeStep(step)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("afterStep returns original ExitStatus")
    void shouldReturnOriginalExitStatus() {
        StepExecution step = buildStepExecution("testStep");
        step.setExitStatus(ExitStatus.COMPLETED);
        ExitStatus result = listener.afterStep(step);
        assertThat(result).isEqualTo(ExitStatus.COMPLETED);
    }

    private StepExecution buildStepExecution(String stepName) {
        JobInstance instance = new JobInstance(1L, "testJob");
        JobExecution jobExec = new JobExecution(instance, new JobParameters());
        return new StepExecution(stepName, jobExec);
    }
}
