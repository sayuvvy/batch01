package com.company.etl.reader;

import com.company.etl.model.MerchantRecord;
import com.company.etl.mapping.MerchantRowMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;

/**
 * Lookup service for Merchant records from MerchantDB.dbo.Merchant.
 *
 * Used by the processor to perform the inner join on SupplierID = MerchantID (FR-TRN-04).
 * Reads all active merchants into memory for O(1) lookup (small dimension table assumption).
 * Thread-safe – read-only, no mutable state (step rule 7, processor rule 3).
 */
@Service
public class MerchantLookupService {

    private static final Logger log = LoggerFactory.getLogger(MerchantLookupService.class);

    private final JdbcTemplate merchantJdbcTemplate;
    private final MerchantRowMapper merchantRowMapper;

    public MerchantLookupService(
            @Qualifier("merchantDataSource") DataSource merchantDataSource,
            MerchantRowMapper merchantRowMapper) {
        this.merchantJdbcTemplate = new JdbcTemplate(merchantDataSource);
        this.merchantRowMapper    = merchantRowMapper;
    }

    /**
     * Look up a merchant by ID (FR-TRN-04 join condition: SupplierID = MerchantID).
     * Returns empty Optional if no match found (inner-join semantics).
     */
    public Optional<MerchantRecord> findByMerchantId(Integer merchantId) {
        if (merchantId == null) {
            return Optional.empty();
        }
        String sql = """
                SELECT MerchantID, MerchantName, MerchantType, ContactEmail, ContactPhone,
                       Region, RegistrationDate, CreditLimit, IsActive, MerchantCategory
                FROM   dbo.Merchant
                WHERE  MerchantID = ?
                """;
        List<MerchantRecord> results = merchantJdbcTemplate.query(sql, merchantRowMapper, merchantId);
        if (results.isEmpty()) {
            log.debug("[JOIN] No merchant found for MerchantID={}", merchantId);
            return Optional.empty();
        }
        return Optional.of(results.get(0));
    }
}
