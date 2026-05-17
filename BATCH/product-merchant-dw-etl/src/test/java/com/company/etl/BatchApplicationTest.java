package com.company.etl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Spring Boot context load test.
 * Verifies the application context starts successfully with test profile.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-test.yml")
class BatchApplicationTest {

    @Test
    @DisplayName("Spring application context loads successfully")
    void contextLoads() {
        // Context load assertion – if this test passes, the app context is healthy
    }
}
