package com.company.etl.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Enriched domain model produced by the processor after joining Product + Merchant
 * and applying all transformation logic.  This is the item written to
 * dw.FACT_Product_Merchant_Summary (FR-TGT-01).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrichedProductMerchant {

    /* ── Product enrichment fields (FR-TRN-01) ── */
    private Integer productId;
    private String  productName;
    private String  productTier;          // PREMIUM / STANDARD / ECONOMY / BUDGET
    private String  categoryStandardized; // trimmed, collapsed, uppercased
    private BigDecimal adjustedPrice;     // price after status discount
    private String  dataFreshnessFlag;    // FRESH / RECENT / STALE
    private Integer quantityInitialized;  // 0 if originally null

    /* ── API Lookup fields (FR-TRN-03) ── */
    private Integer lkpApiQuantity;
    private String  lkpInStock;           // api_InStock or 'Unknown'

    /* ── Merchant enrichment fields (FR-TRN-02) ── */
    private Integer merchantId;
    private String  merchantName;
    private BigDecimal merchantRiskScore; // 1.0 – 5.0
    private String  regionGroup;          // AMERICAS / EMEA / APAC / OTHER
    private String  activeStatusLabel;    // 'Active' / 'Inactive'
    private Long    daysSinceRegistration;

    /* ── Target DW summary fields (FR-TGT-01 / §8.4) ── */
    private String     groupKey1;
    private String     groupKey2;
    private Integer    metricCount;
    private BigDecimal metricSum;
    private BigDecimal metricAvg;
    private BigDecimal metricMax;
    private String     streamSource; // HighValue / MediumValue / LowValueHighRisk / Default
    private String     inStockStatus;
    private LocalDateTime etlLoadTimestamp;
}
