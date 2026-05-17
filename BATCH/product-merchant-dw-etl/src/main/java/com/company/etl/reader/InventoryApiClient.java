package com.company.etl.reader;

import com.company.etl.model.InventoryApiRecord;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Client for the DataMock Inventory REST API (FR-SRC-03).
 *
 * Endpoint: GET https://api.datamock.dev/v1/product
 * Query params: quantity=1, category=Electronics + Technology,
 *               condition=Used - Acceptable, exclude=sku
 *
 * Thread-safe – no mutable state (processor rule 4).
 * Returns cached/computed lookup result from API response (processor rule 6).
 */
@Service
public class InventoryApiClient {

    private static final Logger log = LoggerFactory.getLogger(InventoryApiClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final JavaType inventoryListType;

    @Value("${etl.inventory-api.base-url:https://api.datamock.dev/v1}")
    private String baseUrl;

    @Value("${etl.inventory-api.timeout-seconds:60}")
    private int timeoutSeconds;

    public InventoryApiClient(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate      = restTemplate;
        this.objectMapper      = objectMapper;
        this.inventoryListType = objectMapper.getTypeFactory()
                .constructCollectionType(List.class, InventoryApiRecord.class);
    }

    /**
     * Looks up inventory data for a given product name (FR-TRN-03 lookup condition).
     * Returns a map containing "apiQuantity" and "apiInStock" keys.
     * Defaults: apiQuantity=0, apiInStock="Unknown" if no match found.
     */
    public Map<String, Object> lookupByProductName(String productName) {
        try {
            URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/product")
                    .queryParam("quantity",  "1")
                    .queryParam("category",  "Electronics + Technology")
                    .queryParam("condition", "Used - Acceptable")
                    .queryParam("exclude",   "sku")
                    .build()
                    .toUri();

            String responseJson = restTemplate.getForObject(uri, String.class);
            if (responseJson == null || responseJson.isBlank()) {
                return defaultLookupResult();
            }

            List<InventoryApiRecord> records = objectMapper.readValue(
                    responseJson, inventoryListType);

            return records.stream()
                    .filter(r -> productName != null && productName.equalsIgnoreCase(r.getApiProductName()))
                    .findFirst()
                    .map(r -> Map.<String, Object>of(
                            "apiQuantity", r.getApiQuantity() != null ? r.getApiQuantity() : 0,
                            "apiInStock",  r.getApiInStock()  != null ? r.getApiInStock()  : "Unknown"))
                    .orElseGet(this::defaultLookupResult);

        } catch (Exception ex) {
            log.warn("[API] Inventory API lookup failed for productName='{}': {}", productName, ex.getMessage());
            return defaultLookupResult();
        }
    }

    private Map<String, Object> defaultLookupResult() {
        return Map.of("apiQuantity", 0, "apiInStock", "Unknown");
    }
}
