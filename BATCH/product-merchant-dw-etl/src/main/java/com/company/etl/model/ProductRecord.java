package com.company.etl.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Domain model representing a Product record from ProductDB.dbo.Product.
 * Maps to FR-SRC-01 (10 source fields).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductRecord {

    /** Primary key – must never be null (dq-rule-001). */
    private Integer productId;

    /** Product name – must never be null (dq-rule-002). */
    private String productName;

    /** Product category – nullable, standardized upstream. */
    private String productCategory;

    /** Unit price – defaults to 0.00 if null (dq-rule-003). */
    @Builder.Default
    private BigDecimal unitPrice = BigDecimal.ZERO;

    /** Quantity on hand – defaults to 0 if null (dq-rule-004). */
    @Builder.Default
    private Integer quantityOnHand = 0;

    /** Supplier ID – used as join key to MerchantID. */
    private Integer supplierId;

    /** Product status (Active / Discontinued / Clearance). Drives price adjustment. */
    private String productStatus;

    /** Creation date – datetime2. */
    private LocalDateTime createdDate;

    /** Last modified date – used for incremental filter and dedup sort key. */
    private LocalDateTime modifiedDate;

    /** Warehouse code. */
    private String warehouseCode;
}
