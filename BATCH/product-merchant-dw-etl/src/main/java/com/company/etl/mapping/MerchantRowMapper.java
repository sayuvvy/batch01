package com.company.etl.mapping;

import com.company.etl.model.MerchantRecord;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * RowMapper for MerchantRecord – maps ResultSet rows from dbo.Merchant
 * to the MerchantRecord domain object (FR-SRC-02, §8.2).
 */
@Component
public class MerchantRowMapper implements RowMapper<MerchantRecord> {

    @Override
    public MerchantRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        Timestamp registrationTs = rs.getTimestamp("RegistrationDate");

        int isActive = rs.getInt("IsActive");
        Integer isActiveValue = rs.wasNull() ? null : isActive;

        return MerchantRecord.builder()
                .merchantId(rs.getInt("MerchantID"))
                .merchantName(rs.getString("MerchantName"))
                .merchantType(rs.getString("MerchantType"))
                .contactEmail(rs.getString("ContactEmail"))
                .contactPhone(rs.getString("ContactPhone"))
                .region(rs.getString("Region"))
                .registrationDate(registrationTs != null ? registrationTs.toLocalDateTime() : null)
                .creditLimit(rs.getBigDecimal("CreditLimit"))
                .isActive(isActiveValue)
                .merchantCategory(rs.getString("MerchantCategory"))
                .build();
    }
}
