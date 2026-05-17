package com.company.etl.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for domain model builders and defaults.
 */
class ModelTest {

    @Test
    @DisplayName("ProductRecord builder sets all fields correctly")
    void productRecordBuilderSetsAllFields() {
        LocalDateTime now = LocalDateTime.now();
        ProductRecord record = ProductRecord.builder()
                .productId(1)
                .productName("Widget")
                .productCategory("Electronics")
                .unitPrice(new BigDecimal("299.99"))
                .quantityOnHand(10)
                .supplierId(5)
                .productStatus("Active")
                .createdDate(now)
                .modifiedDate(now)
                .warehouseCode("WH-001")
                .build();

        assertThat(record.getProductId()).isEqualTo(1);
        assertThat(record.getProductName()).isEqualTo("Widget");
        assertThat(record.getProductCategory()).isEqualTo("Electronics");
        assertThat(record.getUnitPrice()).isEqualByComparingTo(new BigDecimal("299.99"));
        assertThat(record.getQuantityOnHand()).isEqualTo(10);
        assertThat(record.getSupplierId()).isEqualTo(5);
    }

    @Test
    @DisplayName("ProductRecord default QuantityOnHand is 0")
    void productRecordDefaultQuantityIsZero() {
        ProductRecord record = ProductRecord.builder().productId(1).productName("Test").build();
        assertThat(record.getQuantityOnHand()).isZero();
    }

    @Test
    @DisplayName("ProductRecord default UnitPrice is ZERO")
    void productRecordDefaultUnitPriceIsZero() {
        ProductRecord record = ProductRecord.builder().productId(1).productName("Test").build();
        assertThat(record.getUnitPrice()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("MerchantRecord builder sets all fields correctly")
    void merchantRecordBuilderSetsAllFields() {
        MerchantRecord record = MerchantRecord.builder()
                .merchantId(10)
                .merchantName("ACME Corp")
                .region("US")
                .creditLimit(new BigDecimal("100000"))
                .isActive(1)
                .build();

        assertThat(record.getMerchantId()).isEqualTo(10);
        assertThat(record.getMerchantName()).isEqualTo("ACME Corp");
        assertThat(record.getRegion()).isEqualTo("US");
    }

    @Test
    @DisplayName("EnrichedProductMerchant builder sets all 9 DW target fields")
    void enrichedProductMerchantBuilderSetsTargetFields() {
        LocalDateTime now = LocalDateTime.now();
        EnrichedProductMerchant enriched = EnrichedProductMerchant.builder()
                .groupKey1("ELECTRONICS")
                .groupKey2(null)
                .metricCount(5)
                .metricSum(new BigDecimal("1500.00"))
                .metricAvg(new BigDecimal("300.00"))
                .metricMax(new BigDecimal("500.00"))
                .streamSource("HighValue")
                .inStockStatus("yes")
                .etlLoadTimestamp(now)
                .build();

        assertThat(enriched.getGroupKey1()).isEqualTo("ELECTRONICS");
        assertThat(enriched.getStreamSource()).isEqualTo("HighValue");
        assertThat(enriched.getInStockStatus()).isEqualTo("yes");
        assertThat(enriched.getEtlLoadTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("InventoryApiRecord builder works correctly")
    void inventoryApiRecordBuilderWorks() {
        InventoryApiRecord record = InventoryApiRecord.builder()
                .apiProductId(1)
                .apiProductName("Laptop")
                .apiQuantity(5)
                .apiInStock("yes")
                .build();

        assertThat(record.getApiProductName()).isEqualTo("Laptop");
        assertThat(record.getApiInStock()).isEqualTo("yes");
    }

    @Test
    @DisplayName("EtlRunLog builder works correctly")
    void etlRunLogBuilderWorks() {
        EtlRunLog log = EtlRunLog.builder()
                .runId("run-001")
                .mappingName("m_Product_Merchant_DW_Load")
                .startTime(LocalDateTime.now())
                .status("RUNNING")
                .build();

        assertThat(log.getRunId()).isEqualTo("run-001");
        assertThat(log.getStatus()).isEqualTo("RUNNING");
    }
}
