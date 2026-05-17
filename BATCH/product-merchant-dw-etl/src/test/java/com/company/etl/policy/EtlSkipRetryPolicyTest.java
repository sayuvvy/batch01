package com.company.etl.policy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.step.skip.SkipLimitExceededException;

import java.sql.SQLTransientException;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for EtlSkipRetryPolicy.
 */
class EtlSkipRetryPolicyTest {

    private EtlSkipRetryPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new EtlSkipRetryPolicy();
    }

    @Test
    @DisplayName("IllegalArgumentException should be skipped (deterministic DQ failure)")
    void shouldSkipIllegalArgumentException() {
        assertThat(policy.shouldSkip(new IllegalArgumentException("DQ failure"), 0)).isTrue();
    }

    @Test
    @DisplayName("IllegalStateException should be skipped (deterministic failure)")
    void shouldSkipIllegalStateException() {
        assertThat(policy.shouldSkip(new IllegalStateException("State error"), 1)).isTrue();
    }

    @Test
    @DisplayName("SQLTransientException should NOT be skipped (transient – let retry handle it)")
    void shouldNotSkipSQLTransientException() {
        assertThat(policy.shouldSkip(new SQLTransientException("DB timeout"), 0)).isFalse();
    }

    @Test
    @DisplayName("Skip limit exceeded throws SkipLimitExceededException")
    void shouldThrowWhenSkipLimitExceeded() {
        assertThatThrownBy(() -> policy.shouldSkip(new IllegalArgumentException("overflow"), 100))
                .isInstanceOf(SkipLimitExceededException.class);
    }

    @Test
    @DisplayName("RetryPolicy: open returns non-null context")
    void shouldReturnNonNullRetryContext() {
        assertThat(policy.open(null)).isNotNull();
    }

    @Test
    @DisplayName("RetryPolicy: canRetry is true on fresh context")
    void shouldAllowRetryOnFreshContext() {
        org.springframework.retry.RetryContext ctx = policy.open(null);
        assertThat(policy.canRetry(ctx)).isTrue();
    }
}
