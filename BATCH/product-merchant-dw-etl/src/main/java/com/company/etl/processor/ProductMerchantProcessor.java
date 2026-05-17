package com.company.etl.processor;

import com.company.etl.model.EnrichedProductMerchant;
import com.company.etl.model.InventoryApiRecord;
import com.company.etl.model.MerchantRecord;
import com.company.etl.model.ProductRecord;
import com.company.etl.reader.InventoryApiClient;
import com.company.etl.reader.MerchantLookupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Core item processor that applies all transformation and enrichment logic:
 *
 *  1. DQ null checks       (FR-DQ-01, FR-DQ-02, FR-DQ-03)
 *  2. Product enrichment   (FR-TRN-01): tier, standardized category, adjusted price, freshness, qty
 *  3. Inventory API lookup (FR-TRN-03): lkp_InStock, lkp_APIQuantity
 *  4. Merchant enrichment  (FR-TRN-02): risk score, region group, active label, days since reg
 *  5. Inner join           (FR-TRN-04): SupplierID = MerchantID
 *  6. Conditional routing  (FR-TRN-05): HighValue / MediumValue / LowValue_HighRisk / Default
 *  7. Target field mapping (FR-TGT-01): GroupKey1, GroupKey2, MetricCount/Sum/Avg/Max, StreamSource
 *
 * Processor is stateless and deterministic (processor rules 1, 3, 4).
 * Returns null to filter records that fail DQ critical checks (processor rule 2).
 * All exceptions thrown are deterministic – skip policy handles them (processor rule 7).
 */
@Component("productMerchantProcessor")
public class ProductMerchantProcessor implements ItemProcessor<ProductRecord, EnrichedProductMerchant> {

    private static final Logger log = LoggerFactory.getLogger(ProductMerchantProcessor.class);

    private static final BigDecimal PRICE_DISCONTINUED = new BigDecimal("0.70");
    private static final BigDecimal PRICE_CLEARANCE    = new BigDecimal("0.85");
    private static final BigDecimal RISK_LOW           = new BigDecimal("1.0");
    private static final BigDecimal RISK_MED_LOW       = new BigDecimal("2.0");
    private static final BigDecimal RISK_MEDIUM        = new BigDecimal("3.0");
    private static final BigDecimal RISK_HIGH          = new BigDecimal("5.0");
    private static final BigDecimal RISK_UNKNOWN       = new BigDecimal("4.0");

    private static final Set<String> AMERICAS_REGIONS =
            Set.of("NORTH AMERICA", "CANADA", "US", "USA", "MEXICO");
    private static final Set<String> EMEA_REGIONS    =
            Set.of("UK", "GERMANY", "FRANCE", "EUROPE");
    private static final Set<String> APAC_REGIONS    =
            Set.of("INDIA", "CHINA", "JAPAN", "AUSTRALIA", "APAC");

    private final MerchantLookupService merchantLookupService;
    private final InventoryApiClient    inventoryApiClient;

    public ProductMerchantProcessor(
            MerchantLookupService merchantLookupService,
            InventoryApiClient inventoryApiClient) {
        this.merchantLookupService = merchantLookupService;
        this.inventoryApiClient    = inventoryApiClient;
    }

    @Override
    public EnrichedProductMerchant process(ProductRecord product) {

        /* ── Step 1: DQ Null checks (FR-DQ-01) ── */
        if (product.getProductId() == null) {
            log.warn("[DQ] dq-rule-001: ProductID is NULL – skipping record");
            throw new IllegalArgumentException("dq-rule-001: ProductID is NULL");
        }
        if (product.getProductName() == null || product.getProductName().isBlank()) {
            log.warn("[DQ] dq-rule-002: ProductName is NULL for ProductID={}", product.getProductId());
            throw new IllegalArgumentException("dq-rule-002: ProductName is NULL for ProductID=" + product.getProductId());
        }

        /* ── Step 1b: DQ defaults (FR-DQ-02) ── */
        if (product.getUnitPrice() == null) {
            product.setUnitPrice(BigDecimal.ZERO);
        }
        if (product.getQuantityOnHand() == null) {
            product.setQuantityOnHand(0);
        }

        /* ── Step 2: Product enrichment (FR-TRN-01) ── */
        String productTier          = classifyProductTier(product.getUnitPrice());
        String categoryStandardized = standardizeCategory(product.getProductCategory());
        BigDecimal adjustedPrice    = computeAdjustedPrice(product.getUnitPrice(), product.getProductStatus());
        String freshnessFlag        = computeFreshnessFlag(product.getModifiedDate());
        int quantityInitialized     = product.getQuantityOnHand() != null ? product.getQuantityOnHand() : 0;

        /* ── Step 3: REST API Inventory Lookup (FR-TRN-03) ── */
        Map<String, Object> inventoryResult = inventoryApiClient.lookupByProductName(product.getProductName());
        int    lkpApiQuantity = (int)    inventoryResult.getOrDefault("apiQuantity", 0);
        String lkpInStock     = (String) inventoryResult.getOrDefault("apiInStock",  "Unknown");

        /* ── Step 4: Merchant enrichment (FR-TRN-02, FR-TRN-04 inner join) ── */
        Optional<MerchantRecord> merchantOpt = merchantLookupService.findByMerchantId(product.getSupplierId());
        if (merchantOpt.isEmpty()) {
            // Inner join: no matching merchant → filter out (FR-TRN-04)
            log.debug("[JOIN] No merchant found for SupplierID={} – filtering out", product.getSupplierId());
            return null;
        }
        MerchantRecord merchant = merchantOpt.get();

        /* DQ null checks for merchant (FR-DQ-03) */
        if (merchant.getMerchantId() == null) {
            throw new IllegalArgumentException("dq-rule-005: MerchantID is NULL");
        }
        if (merchant.getMerchantName() == null || merchant.getMerchantName().isBlank()) {
            throw new IllegalArgumentException("dq-rule-006: MerchantName is NULL for MerchantID=" + merchant.getMerchantId());
        }

        BigDecimal riskScore           = computeRiskScore(merchant.getCreditLimit(), merchant.getIsActive());
        String     regionGroup         = mapRegionGroup(merchant.getRegion());
        String     activeStatusLabel   = merchant.getIsActive() != null && merchant.getIsActive() == 1 ? "Active" : "Inactive";
        long       daysSinceReg        = computeDaysSinceRegistration(merchant.getRegistrationDate());

        /* ── Step 5: Conditional routing (FR-TRN-05) ── */
        String streamSource = determineStreamSource(productTier, riskScore);

        /* ── Step 6: Build target DW record (FR-TGT-01, §8.4) ── */
        String  groupKey1   = resolveGroupKey1(streamSource, categoryStandardized, regionGroup, productTier);
        String  groupKey2   = resolveGroupKey2(streamSource, lkpInStock);
        int     metricCount = 1;
        BigDecimal metricSum = adjustedPrice.multiply(BigDecimal.valueOf(quantityInitialized));
        BigDecimal metricAvg = adjustedPrice;
        BigDecimal metricMax = adjustedPrice;

        return EnrichedProductMerchant.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .productTier(productTier)
                .categoryStandardized(categoryStandardized)
                .adjustedPrice(adjustedPrice)
                .dataFreshnessFlag(freshnessFlag)
                .quantityInitialized(quantityInitialized)
                .lkpApiQuantity(lkpApiQuantity)
                .lkpInStock(lkpInStock)
                .merchantId(merchant.getMerchantId())
                .merchantName(merchant.getMerchantName())
                .merchantRiskScore(riskScore)
                .regionGroup(regionGroup)
                .activeStatusLabel(activeStatusLabel)
                .daysSinceRegistration(daysSinceReg)
                .groupKey1(groupKey1)
                .groupKey2(groupKey2)
                .metricCount(metricCount)
                .metricSum(metricSum)
                .metricAvg(metricAvg)
                .metricMax(metricMax)
                .streamSource(streamSource)
                .inStockStatus(lkpInStock)
                .etlLoadTimestamp(LocalDateTime.now())
                .build();
    }

    /* ─────── Product Tier Classification (FR-TRN-01) ─────── */
    private String classifyProductTier(BigDecimal unitPrice) {
        if (unitPrice == null) return "BUDGET";
        if (unitPrice.compareTo(new BigDecimal("1000")) >= 0) return "PREMIUM";
        if (unitPrice.compareTo(new BigDecimal("500"))  >= 0) return "STANDARD";
        if (unitPrice.compareTo(new BigDecimal("100"))  >= 0) return "ECONOMY";
        return "BUDGET";
    }

    /* ─────── Category Standardization (FR-TRN-01) ─────── */
    private String standardizeCategory(String category) {
        if (category == null) return "";
        return category.strip().replaceAll("\\s{2,}", " ").toUpperCase();
    }

    /* ─────── Adjusted Price (FR-TRN-01) ─────── */
    private BigDecimal computeAdjustedPrice(BigDecimal unitPrice, String status) {
        if (unitPrice == null) return BigDecimal.ZERO;
        if ("Discontinued".equalsIgnoreCase(status)) {
            return unitPrice.multiply(PRICE_DISCONTINUED).setScale(2, RoundingMode.HALF_UP);
        }
        if ("Clearance".equalsIgnoreCase(status)) {
            return unitPrice.multiply(PRICE_CLEARANCE).setScale(2, RoundingMode.HALF_UP);
        }
        return unitPrice;
    }

    /* ─────── Data Freshness Flag (FR-TRN-01) ─────── */
    private String computeFreshnessFlag(LocalDateTime modifiedDate) {
        if (modifiedDate == null) return "STALE";
        long days = ChronoUnit.DAYS.between(modifiedDate, LocalDateTime.now());
        if (days <= 7)  return "FRESH";
        if (days <= 30) return "RECENT";
        return "STALE";
    }

    /* ─────── Merchant Risk Score (FR-TRN-02) ─────── */
    private BigDecimal computeRiskScore(BigDecimal creditLimit, Integer isActive) {
        if (creditLimit == null) return RISK_UNKNOWN;
        boolean active = isActive != null && isActive == 1;
        if (creditLimit.compareTo(new BigDecimal("100000")) > 0 && active) return RISK_LOW;
        if (creditLimit.compareTo(new BigDecimal("50000"))  > 0 && active) return RISK_MED_LOW;
        if (creditLimit.compareTo(new BigDecimal("10000"))  > 0)           return RISK_MEDIUM;
        if (!active) return RISK_HIGH;
        return RISK_UNKNOWN;
    }

    /* ─────── Region Macro Grouping (FR-TRN-02) ─────── */
    private String mapRegionGroup(String region) {
        if (region == null) return "OTHER";
        String upper = region.toUpperCase().strip();
        if (AMERICAS_REGIONS.contains(upper)) return "AMERICAS";
        if (EMEA_REGIONS.contains(upper))     return "EMEA";
        if (APAC_REGIONS.contains(upper))     return "APAC";
        return "OTHER";
    }

    /* ─────── Days Since Registration (FR-TRN-02) ─────── */
    private long computeDaysSinceRegistration(LocalDateTime registrationDate) {
        if (registrationDate == null) return 0L;
        return ChronoUnit.DAYS.between(registrationDate, LocalDateTime.now());
    }

    /* ─────── Conditional Routing (FR-TRN-05) ─────── */
    private String determineStreamSource(String tier, BigDecimal riskScore) {
        if ("PREMIUM".equals(tier) && riskScore.compareTo(RISK_MED_LOW) <= 0) {
            return "HighValue";
        }
        if (("STANDARD".equals(tier) || "ECONOMY".equals(tier)) && riskScore.compareTo(RISK_MEDIUM) <= 0) {
            return "MediumValue";
        }
        if ("BUDGET".equals(tier) || riskScore.compareTo(RISK_MEDIUM) > 0) {
            return "LowValueHighRisk";
        }
        return "Default";
    }

    /* ─────── GroupKey1 Resolution ─────── */
    private String resolveGroupKey1(String stream, String category, String region, String tier) {
        return switch (stream) {
            case "HighValue"       -> category;
            case "MediumValue"     -> region;
            case "LowValueHighRisk"-> tier;
            default                -> category;
        };
    }

    /* ─────── GroupKey2 Resolution ─────── */
    private String resolveGroupKey2(String stream, String inStock) {
        return "LowValueHighRisk".equals(stream) ? inStock : null;
    }
}
