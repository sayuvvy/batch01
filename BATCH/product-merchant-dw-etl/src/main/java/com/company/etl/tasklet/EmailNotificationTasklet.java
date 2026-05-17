package com.company.etl.tasklet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Email Notification Tasklet (FR-NOTIFY-01, FR-NOTIFY-02, FR-NOTIFY-03, FR-TF-04).
 *
 * Evaluates row counts from the preceding chunk step and dispatches:
 *  - SUCCESS email  (SuccessRows > 0 → Normal priority)   FR-NOTIFY-01
 *  - WARNING email  (SuccessRows = 0 → High priority)     FR-NOTIFY-02
 *  - FAILURE email  (any exception  → High priority)      FR-NOTIFY-03
 *
 * Tasklet = notification / control logic only (step rule 8, job rule 11).
 * Idempotent – sending the same email twice is safe (job rule 6).
 */
@Component("emailNotificationTasklet")
public class EmailNotificationTasklet implements Tasklet {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationTasklet.class);

    private final JavaMailSender mailSender;

    @Value("${etl.notification.to.etl-team:etl-team@company.com}")
    private String etlTeamEmail;

    @Value("${etl.notification.to.data-ops:data-ops@company.com}")
    private String dataOpsEmail;

    @Value("${etl.notification.to.oncall:oncall@company.com}")
    private String oncallEmail;

    @Value("${etl.notification.cc.manager:manager@company.com}")
    private String managerEmail;

    @Value("${etl.notification.from:etl-notifications@company.com}")
    private String fromEmail;

    public EmailNotificationTasklet(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        long jobExecutionId = chunkContext.getStepContext().getStepExecution().getJobExecutionId();
        log.info("[NOTIFY] Evaluating notification trigger | JobExecutionId={}", jobExecutionId);

        // Read write count from productExtractStep's ExecutionContext
        long successRows = getSuccessRowCount(chunkContext);
        boolean jobFailed = isJobFailed(chunkContext);

        if (jobFailed) {
            sendFailureEmail(jobExecutionId, chunkContext);
        } else if (successRows == 0) {
            sendWarningEmail(jobExecutionId, chunkContext);
        } else {
            sendSuccessEmail(jobExecutionId, successRows, chunkContext);
        }

        return RepeatStatus.FINISHED;
    }

    private long getSuccessRowCount(ChunkContext chunkContext) {
        try {
            return chunkContext.getStepContext()
                    .getStepExecution()
                    .getJobExecution()
                    .getStepExecutions()
                    .stream()
                    .filter(se -> "productExtractStep".equals(se.getStepName()))
                    .mapToLong(se -> se.getWriteCount())
                    .sum();
        } catch (Exception e) {
            log.warn("[NOTIFY] Could not read success row count: {}", e.getMessage());
            return 0L;
        }
    }

    private boolean isJobFailed(ChunkContext chunkContext) {
        return chunkContext.getStepContext()
                .getStepExecution()
                .getJobExecution()
                .getStepExecutions()
                .stream()
                .anyMatch(se -> "FAILED".equals(se.getExitStatus().getExitCode()));
    }

    private void sendSuccessEmail(long jobExecutionId, long successRows, ChunkContext chunkContext) {
        String fromDate = getParam(chunkContext, "fromDate");
        String toDate   = getParam(chunkContext, "toDate");
        String subject  = "SUCCESS: Product-Merchant DW Load Pipeline Completed";
        String body = String.format("""
                The Product-Merchant Data Warehouse ETL pipeline completed successfully.

                Run Details:
                - JobExecutionId : %d
                - From Date      : %s
                - To Date        : %s
                - Success Rows   : %d

                Please review the data warehouse tables for the latest data.""",
                jobExecutionId, fromDate, toDate, successRows);

        sendEmail(new String[]{etlTeamEmail, dataOpsEmail}, new String[]{managerEmail}, subject, body);
        log.info("[NOTIFY] SUCCESS email dispatched | JobExecutionId={}", jobExecutionId);
    }

    private void sendWarningEmail(long jobExecutionId, ChunkContext chunkContext) {
        String fromDate = getParam(chunkContext, "fromDate");
        String toDate   = getParam(chunkContext, "toDate");
        String subject  = "WARNING: Product-Merchant DW Load - Zero Rows Produced";
        String body = String.format("""
                The Product-Merchant Data Warehouse ETL pipeline completed but produced ZERO output rows.

                Run Details:
                - JobExecutionId : %d
                - From Date      : %s
                - To Date        : %s
                - Success Rows   : 0

                Please investigate the source data and DQ rejection logs.""",
                jobExecutionId, fromDate, toDate);

        sendEmail(new String[]{etlTeamEmail}, new String[]{managerEmail}, subject, body);
        log.warn("[NOTIFY] WARNING email dispatched (zero rows) | JobExecutionId={}", jobExecutionId);
    }

    private void sendFailureEmail(long jobExecutionId, ChunkContext chunkContext) {
        String fromDate = getParam(chunkContext, "fromDate");
        String toDate   = getParam(chunkContext, "toDate");
        String subject  = "FAILURE: Product-Merchant DW Load Pipeline Failed";
        String body = String.format("""
                The Product-Merchant Data Warehouse ETL pipeline has FAILED.

                Run Details:
                - JobExecutionId : %d
                - From Date      : %s
                - To Date        : %s

                Immediate attention required. Check session logs for details.""",
                jobExecutionId, fromDate, toDate);

        sendEmail(new String[]{etlTeamEmail, dataOpsEmail, oncallEmail}, new String[]{managerEmail}, subject, body);
        log.error("[NOTIFY] FAILURE email dispatched | JobExecutionId={}", jobExecutionId);
    }

    private void sendEmail(String[] to, String[] cc, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setCc(cc);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception ex) {
            log.error("[NOTIFY] Failed to send email '{}': {}", subject, ex.getMessage(), ex);
        }
    }

    private String getParam(ChunkContext chunkContext, String paramName) {
        try {
            return chunkContext.getStepContext()
                    .getStepExecution()
                    .getJobParameters()
                    .getString(paramName);
        } catch (Exception e) {
            return "N/A";
        }
    }
}
