package com.company.etl.processor;

import com.company.etl.model.EnrichedProductMerchant;
import com.company.etl.model.MerchantRecord;
import com.company.etl.model.ProductRecord;
import com.company.etl.reader.InventoryApiClient;
import com.company.etl.reader.MerchantLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ProductMerchantProcessor covering all transformation branches.
 */
@ExtendWith(MockitoExtension.class)
class ProductMerchantProcessorTest {

    @Mock
    private MerchantLookupService merchantLookupService;

    @Mock
    private InventoryApiClient inventoryApiClient;

    private ProductMerchantProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new ProductMerchantProcessor(merchantLookupService, inventoryApiClient);
        lenient().when(inventoryApiClient.lookupByProductName(anyString()))
                .thenReturn(Map.of("apiQuantity", 5, "apiInStock", "yes"));
    }

    // ─── DQ Tests ───────────────────────────────────────────────

    @Test
    @DisplayName("dq-rule-001: Null ProductID throws IllegalArgumentException")
    void shouldThrowWhenProductIdIsNull() {
        ProductRecord product = buildProduct(null, "Widget", "1200.00", "Active", 1);
        assertThatThrownBy(() -> processor.process(product))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dq-rule-001");
    }

    @Test
    @DisplayName("dq-rule-002: Null ProductName throws IllegalArgumentException")
    void shouldThrowWhenProductNameIsNull() {
        ProductRecord product = buildProduct(1, null, "1200.00", "Active", 1);
        assertThatThrownBy(() -> processor.process(product))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dq-rule-002");
    }

    @Test
    @DisplayName("dq-rule-002: Blank ProductName throws IllegalArgumentException")
    void shouldThrowWhenProductNameIsBlank() {
        ProductRecord product = buildProduct(1, "  ", "1200.00", "Active", 1);
        assertThatThrownBy(() -> processor.process(product))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dq-rule-002");
    }

    @Test
    @DisplayName("dq-rule-003: Null UnitPrice defaults to ZERO")
    void shouldDefaultNullUnitPriceToZero() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", null, "Active", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result).isNotNull();
        assertThat(result.getAdjustedPrice()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("dq-rule-004: Null QuantityOnHand defaults to 0")
    void shouldDefaultNullQuantityToZero() throws Exception {
        ProductRecord product = ProductRecord.builder()
                .productId(1).productName("Widget").supplierId(1)
                .unitPrice(new BigDecimal("100")).quantityOnHand(null)
                .productStatus("Active").modifiedDate(LocalDateTime.now())
                .build();
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result).isNotNull();
        assertThat(result.getQuantityInitialized()).isZero();
    }

    // ─── Product Tier Tests ──────────────────────────────────────

    @Test
    @DisplayName("FR-TRN-01: UnitPrice >= 1000 → PREMIUM tier")
    void shouldClassifyAsPremium() throws Exception {
        ProductRecord product = buildProduct(1, "Laptop", "1500.00", "Active", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getProductTier()).isEqualTo("PREMIUM");
    }

    @Test
    @DisplayName("FR-TRN-01: UnitPrice in 500-999 → STANDARD tier")
    void shouldClassifyAsStandard() throws Exception {
        ProductRecord product = buildProduct(1, "Tablet", "750.00", "Active", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getProductTier()).isEqualTo("STANDARD");
    }

    @Test
    @DisplayName("FR-TRN-01: UnitPrice in 100-499 → ECONOMY tier")
    void shouldClassifyAsEconomy() throws Exception {
        ProductRecord product = buildProduct(1, "Mouse", "150.00", "Active", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getProductTier()).isEqualTo("ECONOMY");
    }

    @Test
    @DisplayName("FR-TRN-01: UnitPrice < 100 → BUDGET tier")
    void shouldClassifyAsBudget() throws Exception {
        ProductRecord product = buildProduct(1, "Cable", "9.99", "Active", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getProductTier()).isEqualTo("BUDGET");
    }

    // ─── Price Adjustment Tests ──────────────────────────────────

    @Test
    @DisplayName("FR-TRN-01: Discontinued product → 30% discount")
    void shouldApply30PercentDiscountForDiscontinued() throws Exception {
        ProductRecord product = buildProduct(1, "OldPhone", "1000.00", "Discontinued", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getAdjustedPrice()).isEqualByComparingTo(new BigDecimal("700.00"));
    }

    @Test
    @DisplayName("FR-TRN-01: Clearance product → 15% discount")
    void shouldApply15PercentDiscountForClearance() throws Exception {
        ProductRecord product = buildProduct(1, "SaleItem", "1000.00", "Clearance", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getAdjustedPrice()).isEqualByComparingTo(new BigDecimal("850.00"));
    }

    @Test
    @DisplayName("FR-TRN-01: Active product → no discount")
    void shouldApplyNoDiscountForActive() throws Exception {
        ProductRecord product = buildProduct(1, "NewProduct", "1000.00", "Active", 1);
        stubMerchant(1);
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getAdjustedPrice()).isEqualByComparingTo(new BigDecimal("1000.00"));
    }

    // ─── Freshness Flag Tests ────────────────────────────────────

    @Test
    @DisplayName("FR-TRN-01: ModifiedDate <= 7 days ago → FRESH")
    void shouldFlagAsFresh() throws Exception {
        ProductRecord product = buildProduct(1, "FreshItem", "500.00", "Active", 1);
        product.setModifiedDate(LocalDateTime.now().minusDays(3));
        stubMerchant(1);
        assertThat(processor.process(product).getDataFreshnessFlag()).isEqualTo("FRESH");
    }

    @Test
    @DisplayName("FR-TRN-01: ModifiedDate 8-30 days ago → RECENT")
    void shouldFlagAsRecent() throws Exception {
        ProductRecord product = buildProduct(1, "RecentItem", "500.00", "Active", 1);
        product.setModifiedDate(LocalDateTime.now().minusDays(15));
        stubMerchant(1);
        assertThat(processor.process(product).getDataFreshnessFlag()).isEqualTo("RECENT");
    }

    @Test
    @DisplayName("FR-TRN-01: ModifiedDate > 30 days ago → STALE")
    void shouldFlagAsStale() throws Exception {
        ProductRecord product = buildProduct(1, "StaleItem", "500.00", "Active", 1);
        product.setModifiedDate(LocalDateTime.now().minusDays(60));
        stubMerchant(1);
        assertThat(processor.process(product).getDataFreshnessFlag()).isEqualTo("STALE");
    }

    // ─── Merchant Risk Score Tests ───────────────────────────────

    @Test
    @DisplayName("FR-TRN-02: CreditLimit > 100k AND active → risk 1.0")
    void shouldScoreRisk1ForHighCreditActive() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "1500.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "BigCorp", "US", new BigDecimal("150000"), 1);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getMerchantRiskScore()).isEqualByComparingTo(new BigDecimal("1.0"));
    }

    @Test
    @DisplayName("FR-TRN-02: IsActive=0 → risk 5.0")
    void shouldScoreRisk5ForInactive() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "Inactive Corp", "US", new BigDecimal("5000"), 0);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        EnrichedProductMerchant result = processor.process(product);
        assertThat(result.getMerchantRiskScore()).isEqualByComparingTo(new BigDecimal("5.0"));
    }

    // ─── Region Grouping Tests ───────────────────────────────────

    @Test
    @DisplayName("FR-TRN-02: Region 'US' → AMERICAS")
    void shouldGroupUsAsAmericas() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "US Merchant", "US", new BigDecimal("200000"), 1);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        assertThat(processor.process(product).getRegionGroup()).isEqualTo("AMERICAS");
    }

    @Test
    @DisplayName("FR-TRN-02: Region 'UK' → EMEA")
    void shouldGroupUkAsEmea() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "UK Merchant", "UK", new BigDecimal("200000"), 1);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        assertThat(processor.process(product).getRegionGroup()).isEqualTo("EMEA");
    }

    @Test
    @DisplayName("FR-TRN-02: Region 'INDIA' → APAC")
    void shouldGroupIndiaAsApac() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "India Merchant", "INDIA", new BigDecimal("200000"), 1);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        assertThat(processor.process(product).getRegionGroup()).isEqualTo("APAC");
    }

    @Test
    @DisplayName("FR-TRN-02: Unknown region → OTHER")
    void shouldGroupUnknownRegionAsOther() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "Mars Corp", "Mars", new BigDecimal("200000"), 1);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        assertThat(processor.process(product).getRegionGroup()).isEqualTo("OTHER");
    }

    // ─── Stream Source / Routing Tests ──────────────────────────

    @Test
    @DisplayName("FR-TRN-05: PREMIUM + risk<=2 → HighValue stream")
    void shouldRouteToHighValue() throws Exception {
        ProductRecord product = buildProduct(1, "Laptop", "1500.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "LowRisk Corp", "US", new BigDecimal("200000"), 1);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        assertThat(processor.process(product).getStreamSource()).isEqualTo("HighValue");
    }

    @Test
    @DisplayName("FR-TRN-05: BUDGET → LowValueHighRisk stream")
    void shouldRouteToLowValueHighRisk() throws Exception {
        ProductRecord product = buildProduct(1, "Cable", "5.00", "Active", 1);
        MerchantRecord merchant = buildMerchant(1, "Budget Merchant", "US", new BigDecimal("200000"), 1);
        when(merchantLookupService.findByMerchantId(1)).thenReturn(Optional.of(merchant));
        assertThat(processor.process(product).getStreamSource()).isEqualTo("LowValueHighRisk");
    }

    // ─── Inner Join Tests ────────────────────────────────────────

    @Test
    @DisplayName("FR-TRN-04: No matching merchant → filter (return null)")
    void shouldReturnNullWhenNoMerchantMatch() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 99);
        when(merchantLookupService.findByMerchantId(99)).thenReturn(Optional.empty());
        assertThat(processor.process(product)).isNull();
    }

    // ─── Category Standardization Tests ─────────────────────────

    @Test
    @DisplayName("FR-TRN-01: Category standardized to uppercase with collapsed spaces")
    void shouldStandardizeCategory() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 1);
        product.setProductCategory("  electronics  &  tech  ");
        stubMerchant(1);
        assertThat(processor.process(product).getCategoryStandardized())
                .isEqualTo("ELECTRONICS & TECH");
    }

    // ─── ETLLoadTimestamp Test ───────────────────────────────────

    @Test
    @DisplayName("FR-TGT-01: ETLLoadTimestamp is set to current time")
    void shouldSetEtlLoadTimestamp() throws Exception {
        ProductRecord product = buildProduct(1, "Widget", "200.00", "Active", 1);
        stubMerchant(1);
        assertThat(processor.process(product).getEtlLoadTimestamp()).isNotNull();
    }

    // ─── Helpers ─────────────────────────────────────────────────

    private ProductRecord buildProduct(Integer id, String name, String price, String status, Integer supplierId) {
        return ProductRecord.builder()
                .productId(id)
                .productName(name)
                .unitPrice(price != null ? new BigDecimal(price) : null)
                .quantityOnHand(10)
                .productStatus(status)
                .supplierId(supplierId)
                .productCategory("Electronics")
                .modifiedDate(LocalDateTime.now().minusDays(2))
                .build();
    }

    private MerchantRecord buildMerchant(Integer id, String name, String region, BigDecimal creditLimit, int isActive) {
        return MerchantRecord.builder()
                .merchantId(id).merchantName(name).region(region)
                .creditLimit(creditLimit).isActive(isActive)
                .registrationDate(LocalDateTime.now().minusDays(100))
                .build();
    }

    private void stubMerchant(int merchantId) {
        MerchantRecord merchant = buildMerchant(merchantId, "Default Corp", "US", new BigDecimal("200000"), 1);
        when(merchantLookupService.findByMerchantId(merchantId)).thenReturn(Optional.of(merchant));
    }
}
