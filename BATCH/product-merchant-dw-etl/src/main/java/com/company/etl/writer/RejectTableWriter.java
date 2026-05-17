package com.company.etl.writer;

import com.company.etl.model.EnrichedProductMerchant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.util.List;

/**
 * JDBC Batch writer for rejected/skipped records to dw.REJ_Product_Merchant (FR-DQ-06).
 *
 * Writes DQ-rejected items to the reject table for auditability (NFR-06, NFR-08).
 * Stateless, restart-safe (writer rules 1, 2).
 */
@Component("rejectTableWriter")
public class RejectTableWriter implements ItemWriter<EnrichedProductMerchant> {

    private static final Logger log = LoggerFactory.getLogger(RejectTableWriter.class);

    private final JdbcTemplate dwJdbcTemplate;

    public RejectTableWriter(@Qualifier("dwDataSource") DataSource dwDataSource) {
        this.dwJdbcTemplate = new JdbcTemplate(dwDataSource);
    }

    @Override
    public void write(Chunk<? extends EnrichedProductMerchant> chunk) {
        log.info("[REJECT-WRITER] Writing {} rejected records to dw.REJ_Product_Merchant", chunk.size());

        for (EnrichedProductMerchant item : chunk) {
            dwJdbcTemplate.update(
                    "INSERT INTO dw.REJ_Product_Merchant " +
                    "(ProductID, ProductName, StreamSource, RejectionReason, RejectedAt) " +
                    "VALUES (?, ?, ?, ?, ?)",
                    item.getProductId(),
                    item.getProductName(),
                    item.getStreamSource(),
                    "DQ_REJECTION",
                    item.getEtlLoadTimestamp() != null
                            ? Timestamp.valueOf(item.getEtlLoadTimestamp())
                            : new Timestamp(System.currentTimeMillis()));
        }
    }
}
