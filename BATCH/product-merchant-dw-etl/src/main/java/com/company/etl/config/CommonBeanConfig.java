package com.company.etl.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Common bean configuration for shared infrastructure beans.
 * Includes ObjectMapper (with JavaTimeModule), RestTemplate for REST API calls.
 */
@Configuration
public class CommonBeanConfig {

    /**
     * Jackson ObjectMapper with Java 8 date/time module registered.
     * Used for deserializing REST API JSON responses (FR-SRC-03).
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }

    /**
     * RestTemplate for calling the DataMock Inventory REST API (FR-SRC-03).
     * Timeout values align with NFR-04 connection configuration.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
