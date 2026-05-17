package com.company.etl.writer;

import com.company.etl.model.EnrichedProductMerchant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.item.Chunk;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for RejectTableWriter (FR-DQ-06).
 */
@ExtendWith(MockitoExtension.class)
class RejectTableWriterTest {

    @Mock
    private DataSource dwDataSource;

    @Mock
    private JdbcTemplate jdbcTemplate;

    private RejectTableWriter writer;

    @BeforeEach
    void setUp() throws Exception {
        writer = new RejectTableWriter(dwDataSource);
        // Inject mock JdbcTemplate via reflection
        java.lang.reflect.Field field = RejectTableWriter.class.getDeclaredField("dwJdbcTemplate");
        field.setAccessible(true);
        field.set(writer, jdbcTemplate);
    }

    @Test
    @DisplayName("Writes single rejected record to dw.REJ_Product_Merchant")
    void shouldWriteSingleRejectRecord() throws Exception {
        EnrichedProductMerchant item = EnrichedProductMerchant.builder()
                .productId(1)
                .productName("Widget")
                .streamSource("HighValue")
                .etlLoadTimestamp(LocalDateTime.now())
                .build();

        writer.write(new Chunk<>(List.of(item)));

        verify(jdbcTemplate, times(1))
                .update(contains("INSERT INTO dw.REJ_Product_Merchant"),
                        eq(1), eq("Widget"), eq("HighValue"), eq("DQ_REJECTION"), any());
    }

    @Test
    @DisplayName("Writes multiple rejected records – one update per record")
    void shouldWriteMultipleRejectRecords() throws Exception {
        EnrichedProductMerchant item1 = EnrichedProductMerchant.builder()
                .productId(1).productName("A").streamSource("S1")
                .etlLoadTimestamp(LocalDateTime.now()).build();
        EnrichedProductMerchant item2 = EnrichedProductMerchant.builder()
                .productId(2).productName("B").streamSource("S2")
                .etlLoadTimestamp(LocalDateTime.now()).build();
        EnrichedProductMerchant item3 = EnrichedProductMerchant.builder()
                .productId(3).productName("C").streamSource("S3")
                .etlLoadTimestamp(LocalDateTime.now()).build();

        writer.write(new Chunk<>(List.of(item1, item2, item3)));

        verify(jdbcTemplate, times(3)).update(anyString(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Handles null etlLoadTimestamp – falls back to current system time")
    void shouldHandleNullTimestamp() throws Exception {
        EnrichedProductMerchant item = EnrichedProductMerchant.builder()
                .productId(5).productName("NullTs").streamSource("S")
                .etlLoadTimestamp(null).build();

        writer.write(new Chunk<>(List.of(item)));

        verify(jdbcTemplate, times(1)).update(anyString(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Empty chunk produces no DB calls")
    void shouldHandleEmptyChunk() throws Exception {
        writer.write(new Chunk<>(List.of()));
        verifyNoInteractions(jdbcTemplate);
    }
}
