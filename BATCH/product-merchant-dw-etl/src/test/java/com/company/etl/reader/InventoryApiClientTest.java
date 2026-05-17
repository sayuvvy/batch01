package com.company.etl.reader;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for InventoryApiClient.
 */
@ExtendWith(MockitoExtension.class)
class InventoryApiClientTest {

    @Mock
    private RestTemplate restTemplate;

    private InventoryApiClient client;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        client = new InventoryApiClient(restTemplate, mapper);
    }

    @Test
    @DisplayName("Returns apiInStock from API response when product name matches")
    void shouldReturnInStockFromApiResponse() {
        String json = """
                [{"id":1,"name":"Laptop","quantity":5,"category":"Electronics","condition":"Used - Acceptable","price":999.99,"inStock":"yes"}]
                """;
        when(restTemplate.getForObject(any(URI.class), eq(String.class))).thenReturn(json);

        Map<String, Object> result = client.lookupByProductName("Laptop");
        assertThat(result.get("apiInStock")).isEqualTo("yes");
        assertThat(result.get("apiQuantity")).isEqualTo(5);
    }

    @Test
    @DisplayName("Returns default Unknown when no product name match")
    void shouldReturnDefaultWhenNoMatch() {
        String json = """
                [{"id":1,"name":"Tablet","quantity":3,"inStock":"no"}]
                """;
        when(restTemplate.getForObject(any(URI.class), eq(String.class))).thenReturn(json);

        Map<String, Object> result = client.lookupByProductName("Laptop");
        assertThat(result.get("apiInStock")).isEqualTo("Unknown");
        assertThat(result.get("apiQuantity")).isEqualTo(0);
    }

    @Test
    @DisplayName("Returns default on null API response")
    void shouldReturnDefaultOnNullResponse() {
        when(restTemplate.getForObject(any(URI.class), eq(String.class))).thenReturn(null);

        Map<String, Object> result = client.lookupByProductName("Laptop");
        assertThat(result.get("apiInStock")).isEqualTo("Unknown");
    }

    @Test
    @DisplayName("Returns default on API exception")
    void shouldReturnDefaultOnApiException() {
        when(restTemplate.getForObject(any(URI.class), eq(String.class)))
                .thenThrow(new RuntimeException("API unavailable"));

        Map<String, Object> result = client.lookupByProductName("Laptop");
        assertThat(result.get("apiInStock")).isEqualTo("Unknown");
        assertThat(result.get("apiQuantity")).isEqualTo(0);
    }

    @Test
    @DisplayName("Returns default when product name is null")
    void shouldReturnDefaultWhenProductNameNull() {
        String json = """
                [{"id":1,"name":"Laptop","quantity":5,"inStock":"yes"}]
                """;
        when(restTemplate.getForObject(any(URI.class), eq(String.class))).thenReturn(json);

        Map<String, Object> result = client.lookupByProductName(null);
        assertThat(result.get("apiInStock")).isEqualTo("Unknown");
    }
}
