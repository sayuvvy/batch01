package com.company.etl.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * Domain model representing an inventory record fetched from the DataMock REST API.
 * Maps to FR-SRC-03 (7 API response fields).
 * Endpoint: https://api.datamock.dev/v1/product
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class InventoryApiRecord {

    /** Product identifier from API ($.id). */
    @JsonProperty("id")
    private Integer apiProductId;

    /** Product name – used as lookup join key against ProductName ($.name). */
    @JsonProperty("name")
    private String apiProductName;

    /** Available inventory quantity ($.quantity). */
    @JsonProperty("quantity")
    private Integer apiQuantity;

    /** Product category from API ($.category). */
    @JsonProperty("category")
    private String apiCategory;

    /** Product condition ($.condition). */
    @JsonProperty("condition")
    private String apiCondition;

    /** API product price ($.price). */
    @JsonProperty("price")
    private BigDecimal apiPrice;

    /** InStock flag – maps to InStockStatus in target ($.inStock). */
    @JsonProperty("inStock")
    private String apiInStock;
}
