package com.company.etl.config;

import com.company.etl.interceptor.DqStepExecutionListener;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.beans.factory.annotation.Qualifier;

/**
 * Interceptor configuration – registers the DqStepExecutionListener
 * as a named bean so it can be injected into step builders.
 *
 * The listener is a StepExecutionListener that captures DQ rejection metrics
 * and logs them after each step (NFR-06, FR-DQ-06).
 */
@Configuration
public class InterceptorConfig {

    @Bean
    public DqStepExecutionListener dqStepExecutionListener() {
        return new DqStepExecutionListener();
    }
}
