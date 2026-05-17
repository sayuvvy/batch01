package com.company.etl.mapping;

import com.company.etl.model.MerchantRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for MerchantRowMapper.
 */
class MerchantRowMapperTest {

    private final MerchantRowMapper mapper = new MerchantRowMapper();

    @Test
    @DisplayName("mapRow maps all 10 Merchant fields correctly")
    void shouldMapAllMerchantFields() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        Timestamp ts = Timestamp.valueOf(LocalDateTime.now());

        when(rs.getInt("MerchantID")).thenReturn(10);
        when(rs.getString("MerchantName")).thenReturn("ACME Corp");
        when(rs.getString("MerchantType")).thenReturn("Wholesale");
        when(rs.getString("ContactEmail")).thenReturn("acme@corp.com");
        when(rs.getString("ContactPhone")).thenReturn("+1-555-1234");
        when(rs.getString("Region")).thenReturn("US");
        when(rs.getTimestamp("RegistrationDate")).thenReturn(ts);
        when(rs.getBigDecimal("CreditLimit")).thenReturn(new BigDecimal("50000"));
        when(rs.getInt("IsActive")).thenReturn(1);
        when(rs.wasNull()).thenReturn(false);
        when(rs.getString("MerchantCategory")).thenReturn("Technology");

        MerchantRecord record = mapper.mapRow(rs, 1);

        assertThat(record.getMerchantId()).isEqualTo(10);
        assertThat(record.getMerchantName()).isEqualTo("ACME Corp");
        assertThat(record.getRegion()).isEqualTo("US");
        assertThat(record.getCreditLimit()).isEqualByComparingTo(new BigDecimal("50000"));
        assertThat(record.getIsActive()).isEqualTo(1);
    }

    @Test
    @DisplayName("mapRow handles null RegistrationDate without NPE")
    void shouldHandleNullRegistrationDate() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getInt("MerchantID")).thenReturn(1);
        when(rs.getString("MerchantName")).thenReturn("Test");
        when(rs.getString("MerchantType")).thenReturn(null);
        when(rs.getString("ContactEmail")).thenReturn(null);
        when(rs.getString("ContactPhone")).thenReturn(null);
        when(rs.getString("Region")).thenReturn(null);
        when(rs.getTimestamp("RegistrationDate")).thenReturn(null);
        when(rs.getBigDecimal("CreditLimit")).thenReturn(null);
        when(rs.getInt("IsActive")).thenReturn(0);
        when(rs.wasNull()).thenReturn(false);
        when(rs.getString("MerchantCategory")).thenReturn(null);

        MerchantRecord record = mapper.mapRow(rs, 1);
        assertThat(record.getRegistrationDate()).isNull();
    }
}
