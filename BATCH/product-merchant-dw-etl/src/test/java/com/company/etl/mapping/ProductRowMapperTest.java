package com.company.etl.mapping;

import com.company.etl.model.ProductRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ProductRowMapper.
 */
class ProductRowMapperTest {

    private final ProductRowMapper mapper = new ProductRowMapper();

    @Test
    @DisplayName("mapRow maps all 10 Product fields correctly")
    void shouldMapAllProductFields() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        LocalDateTime now = LocalDateTime.now();
        Timestamp ts = Timestamp.valueOf(now);

        when(rs.getInt("ProductID")).thenReturn(42);
        when(rs.getString("ProductName")).thenReturn("Widget Pro");
        when(rs.getString("ProductCategory")).thenReturn("Electronics");
        when(rs.getBigDecimal("UnitPrice")).thenReturn(new BigDecimal("299.99"));
        when(rs.getInt("QuantityOnHand")).thenReturn(100);
        when(rs.wasNull()).thenReturn(false);
        when(rs.getInt("SupplierID")).thenReturn(7);
        when(rs.getString("ProductStatus")).thenReturn("Active");
        when(rs.getTimestamp("CreatedDate")).thenReturn(ts);
        when(rs.getTimestamp("ModifiedDate")).thenReturn(ts);
        when(rs.getString("WarehouseCode")).thenReturn("WH-001");

        ProductRecord record = mapper.mapRow(rs, 1);

        assertThat(record.getProductId()).isEqualTo(42);
        assertThat(record.getProductName()).isEqualTo("Widget Pro");
        assertThat(record.getProductCategory()).isEqualTo("Electronics");
        assertThat(record.getUnitPrice()).isEqualByComparingTo(new BigDecimal("299.99"));
        assertThat(record.getQuantityOnHand()).isEqualTo(100);
        assertThat(record.getSupplierId()).isEqualTo(7);
        assertThat(record.getProductStatus()).isEqualTo("Active");
        assertThat(record.getWarehouseCode()).isEqualTo("WH-001");
        assertThat(record.getCreatedDate()).isNotNull();
        assertThat(record.getModifiedDate()).isNotNull();
    }

    @Test
    @DisplayName("mapRow defaults UnitPrice to ZERO when null")
    void shouldDefaultUnitPriceToZero() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getInt("ProductID")).thenReturn(1);
        when(rs.getString("ProductName")).thenReturn("Test");
        when(rs.getString("ProductCategory")).thenReturn(null);
        when(rs.getBigDecimal("UnitPrice")).thenReturn(null);
        when(rs.getInt("QuantityOnHand")).thenReturn(0);
        when(rs.wasNull()).thenReturn(false);
        when(rs.getInt("SupplierID")).thenReturn(0);
        when(rs.getString("ProductStatus")).thenReturn(null);
        when(rs.getTimestamp("CreatedDate")).thenReturn(null);
        when(rs.getTimestamp("ModifiedDate")).thenReturn(null);
        when(rs.getString("WarehouseCode")).thenReturn(null);

        ProductRecord record = mapper.mapRow(rs, 1);
        assertThat(record.getUnitPrice()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("mapRow defaults QuantityOnHand to 0 when SQL null")
    void shouldDefaultQuantityToZeroWhenSqlNull() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getInt("ProductID")).thenReturn(1);
        when(rs.getString("ProductName")).thenReturn("Test");
        when(rs.getString("ProductCategory")).thenReturn(null);
        when(rs.getBigDecimal("UnitPrice")).thenReturn(BigDecimal.TEN);
        when(rs.getInt("QuantityOnHand")).thenReturn(0);
        when(rs.wasNull()).thenReturn(true);  // SQL NULL
        when(rs.getInt("SupplierID")).thenReturn(1);
        when(rs.getString("ProductStatus")).thenReturn(null);
        when(rs.getTimestamp("CreatedDate")).thenReturn(null);
        when(rs.getTimestamp("ModifiedDate")).thenReturn(null);
        when(rs.getString("WarehouseCode")).thenReturn(null);

        ProductRecord record = mapper.mapRow(rs, 1);
        assertThat(record.getQuantityOnHand()).isZero();
    }
}
