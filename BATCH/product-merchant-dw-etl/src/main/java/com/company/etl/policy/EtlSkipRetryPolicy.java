package com.company.etl.policy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.batch.core.step.skip.SkipLimitExceededException;
import org.springframework.classify.Classifier;
import org.springframework.retry.RetryPolicy;
import org.springframework.retry.policy.CompositeRetryPolicy;
import org.springframework.retry.policy.NeverRetryPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.sql.BatchUpdateException;
import java.sql.SQLTransientException;
import java.util.HashMap;
import java.util.Map;

/**
 * Combined Skip and Retry policy for the ETL pipeline.
 *
 * Skip Policy (job rule 4, step rule 1):
 *  - Skip deterministic / validation exceptions up to 100 rows (NFR-03 error threshold).
 *  - Reject rows with null primary keys (DQ rules dq-rule-001, dq-rule-005).
 *
 * Retry Policy (job rule 5, step rule 1):
 *  - Retry transient exceptions up to 2 times (NFR-03 max retries = 2).
 *  - Do NOT retry deterministic validation failures.
 *
 * Implements both SkipPolicy and RetryPolicy so they can be wired at step level (job rule 4/5).
 */
@Component
public class EtlSkipRetryPolicy implements SkipPolicy, RetryPolicy {

    private static final Logger log = LoggerFactory.getLogger(EtlSkipRetryPolicy.class);

    /** Maximum rows to skip before aborting the step (NFR-03 error threshold = 100). */
    private static final int SKIP_LIMIT = 100;

    /** Maximum transient retry attempts (NFR-03). */
    private static final int MAX_RETRIES = 2;

    private final RetryPolicy delegateRetryPolicy;

    public EtlSkipRetryPolicy() {
        Map<Class<? extends Throwable>, Boolean> retryableExceptions = new HashMap<>();
        // Retry transient DB / IO exceptions
        retryableExceptions.put(SQLTransientException.class, true);
        retryableExceptions.put(BatchUpdateException.class,  true);
        retryableExceptions.put(IOException.class,           true);
        // Do NOT retry validation / DQ failures
        retryableExceptions.put(IllegalArgumentException.class, false);

        SimpleRetryPolicy simpleRetry = new SimpleRetryPolicy(MAX_RETRIES, retryableExceptions, true);
        CompositeRetryPolicy composite = new CompositeRetryPolicy();
        composite.setPolicies(new RetryPolicy[]{ simpleRetry });
        this.delegateRetryPolicy = composite;
    }

    /* ─────────────────── SkipPolicy ─────────────────── */

    @Override
    public boolean shouldSkip(Throwable t, long skipCount) throws SkipLimitExceededException {
        if (skipCount >= SKIP_LIMIT) {
            throw new SkipLimitExceededException(SKIP_LIMIT, t);
        }
        // Skip deterministic validation / DQ failures
        if (t instanceof IllegalArgumentException || t instanceof IllegalStateException) {
            log.warn("DQ skip at count={}: {}", skipCount, t.getMessage());
            return true;
        }
        // Do not skip transient exceptions – let retry handle them
        return false;
    }

    /* ─────────────────── RetryPolicy delegation ─────────────────── */

    @Override
    public boolean canRetry(org.springframework.retry.RetryContext context) {
        return delegateRetryPolicy.canRetry(context);
    }

    @Override
    public org.springframework.retry.RetryContext open(org.springframework.retry.RetryContext parent) {
        return delegateRetryPolicy.open(parent);
    }

    @Override
    public void close(org.springframework.retry.RetryContext context) {
        delegateRetryPolicy.close(context);
    }

    @Override
    public void registerThrowable(org.springframework.retry.RetryContext context, Throwable throwable) {
        delegateRetryPolicy.registerThrowable(context, throwable);
    }
}
