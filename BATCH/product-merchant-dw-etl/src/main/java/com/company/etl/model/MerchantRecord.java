package com.company.etl.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Domain model representing a Merchant record from MerchantDB.dbo.Merchant.
 * Maps to FR-SRC-02 (10 source fields).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantRecord {

    /** Primary key – must never be null (dq-rule-005). */
    private Integer merchantId;

    /** Merchant name – must never be null (dq-rule-006). */
    private String merchantName;

    /** Merchant type. */
    private String merchantType;

    /** Contact email. */
    private String contactEmail;

    /** Contact phone. */
    private String contactPhone;

    /** Region – drives region macro-grouping. */
    private String region;

    /** Registration date – used for incremental filter and dedup sort key. */
    private LocalDateTime registrationDate;

    /** Credit limit – drives risk score calculation. */
    private BigDecimal creditLimit;

    /** Is active flag (1=Active, 0=Inactive). */
    private Integer isActive;

    /** Merchant category. */
    private String merchantCategory;
}
