package com.company.etl.tasklet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Unit tests for EmailNotificationTasklet (FR-NOTIFY-01/02/03).
 */
@ExtendWith(MockitoExtension.class)
class EmailNotificationTaskletTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private ChunkContext chunkContext;

    @Mock
    private StepContext stepContext;

    @Mock
    private StepExecution currentStepExecution;

    @Mock
    private JobExecution jobExecution;

    @Mock
    private StepContribution contribution;

    private EmailNotificationTasklet tasklet;

    @BeforeEach
    void setUp() {
        tasklet = new EmailNotificationTasklet(mailSender);
        ReflectionTestUtils.setField(tasklet, "etlTeamEmail",   "etl-team@company.com");
        ReflectionTestUtils.setField(tasklet, "dataOpsEmail",    "data-ops@company.com");
        ReflectionTestUtils.setField(tasklet, "oncallEmail",     "oncall@company.com");
        ReflectionTestUtils.setField(tasklet, "managerEmail",    "manager@company.com");
        ReflectionTestUtils.setField(tasklet, "fromEmail",       "etl-notifications@company.com");

        when(chunkContext.getStepContext()).thenReturn(stepContext);
        when(stepContext.getStepExecution()).thenReturn(currentStepExecution);
        when(currentStepExecution.getJobExecutionId()).thenReturn(10L);
        when(currentStepExecution.getJobExecution()).thenReturn(jobExecution);
        when(currentStepExecution.getJobParameters()).thenReturn(new JobParameters());
    }

    // ── helper to build a product extract step stub ──────────────

    private Collection<StepExecution> buildStepExecutions(long writeCount, boolean failed) {
        StepExecution se = mock(StepExecution.class);
        lenient().when(se.getStepName()).thenReturn("productExtractStep");
        lenient().when(se.getWriteCount()).thenReturn(writeCount);
        ExitStatus exitStatus = failed ? ExitStatus.FAILED : ExitStatus.COMPLETED;
        lenient().when(se.getExitStatus()).thenReturn(exitStatus);
        Collection<StepExecution> col = new ArrayList<>();
        col.add(se);
        return col;
    }

    // ── SUCCESS scenario ──────────────────────────────────────────

    @Test
    @DisplayName("FR-NOTIFY-01: Sends SUCCESS email when successRows > 0")
    void shouldSendSuccessEmail() throws Exception {
        Collection<StepExecution> steps = buildStepExecutions(50L, false);
        when(jobExecution.getStepExecutions()).thenReturn(steps);

        RepeatStatus status = tasklet.execute(contribution, chunkContext);

        assertThat(status).isEqualTo(RepeatStatus.FINISHED);
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage msg = captor.getValue();
        assertThat(msg.getSubject()).contains("SUCCESS");
        assertThat(msg.getText()).contains("50");
    }

    // ── WARNING scenario ──────────────────────────────────────────

    @Test
    @DisplayName("FR-NOTIFY-02: Sends WARNING email when successRows = 0 and no failure")
    void shouldSendWarningEmail() throws Exception {
        Collection<StepExecution> steps = buildStepExecutions(0L, false);
        when(jobExecution.getStepExecutions()).thenReturn(steps);

        RepeatStatus status = tasklet.execute(contribution, chunkContext);

        assertThat(status).isEqualTo(RepeatStatus.FINISHED);
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage msg = captor.getValue();
        assertThat(msg.getSubject()).contains("WARNING");
    }

    // ── FAILURE scenario ──────────────────────────────────────────

    @Test
    @DisplayName("FR-NOTIFY-03: Sends FAILURE email when step has FAILED exit code")
    void shouldSendFailureEmail() throws Exception {
        Collection<StepExecution> steps = buildStepExecutions(0L, true);
        when(jobExecution.getStepExecutions()).thenReturn(steps);

        RepeatStatus status = tasklet.execute(contribution, chunkContext);

        assertThat(status).isEqualTo(RepeatStatus.FINISHED);
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage msg = captor.getValue();
        assertThat(msg.getSubject()).contains("FAILURE");
    }

    // ── Mail send failure is swallowed (no re-throw) ──────────────

    @Test
    @DisplayName("Email send exception does not propagate (tasklet is robust)")
    void shouldNotThrowWhenMailFails() throws Exception {
        Collection<StepExecution> steps = buildStepExecutions(100L, false);
        when(jobExecution.getStepExecutions()).thenReturn(steps);
        doThrow(new RuntimeException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));

        RepeatStatus status = tasklet.execute(contribution, chunkContext);
        assertThat(status).isEqualTo(RepeatStatus.FINISHED);
    }

    // ── Empty step-execution list ─────────────────────────────────

    @Test
    @DisplayName("No productExtractStep in list → treated as zero rows, sends WARNING")
    void shouldHandleNoProductExtractStep() throws Exception {
        when(jobExecution.getStepExecutions()).thenReturn(new ArrayList<>());

        tasklet.execute(contribution, chunkContext);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getSubject()).contains("WARNING");
    }
}
