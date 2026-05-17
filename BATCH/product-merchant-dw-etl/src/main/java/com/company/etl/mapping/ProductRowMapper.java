package com.company.etl.mapping;

import com.company.etl.model.ProductRecord;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.math.BigDecimal;

/**
 * RowMapper for ProductRecord – maps ResultSet rows from dbo.Product
 * to the ProductRecord domain object (FR-SRC-01, §8.1).
 */
@Component
public class ProductRowMapper implements RowMapper<ProductRecord> {

    @Override
    public ProductRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        Timestamp createdTs  = rs.getTimestamp("CreatedDate");
        Timestamp modifiedTs = rs.getTimestamp("ModifiedDate");

        BigDecimal unitPrice = rs.getBigDecimal("UnitPrice");
        if (unitPrice == null) {
            unitPrice = BigDecimal.ZERO;
        }

        int quantityOnHand = rs.getInt("QuantityOnHand");
        if (rs.wasNull()) {
            quantityOnHand = 0;
        }

        return ProductRecord.builder()
                .productId(rs.getInt("ProductID"))
                .productName(rs.getString("ProductName"))
                .productCategory(rs.getString("ProductCategory"))
                .unitPrice(unitPrice)
                .quantityOnHand(quantityOnHand)
                .supplierId(rs.getInt("SupplierID"))
                .productStatus(rs.getString("ProductStatus"))
                .createdDate(createdTs  != null ? createdTs.toLocalDateTime()  : null)
                .modifiedDate(modifiedTs != null ? modifiedTs.toLocalDateTime() : null)
                .warehouseCode(rs.getString("WarehouseCode"))
                .build();
    }
}
