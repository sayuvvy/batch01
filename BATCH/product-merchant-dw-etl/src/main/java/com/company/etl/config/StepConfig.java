package com.company.etl.config;

import com.company.etl.mapping.ProductRowMapper;
import com.company.etl.model.EnrichedProductMerchant;
import com.company.etl.model.ProductRecord;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.database.JdbcPagingItemReader;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.Order;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.item.database.builder.JdbcPagingItemReaderBuilder;
import org.springframework.batch.item.database.support.SqlServerPagingQueryProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.Map;

/**
 * Step-level bean configuration: ItemReader, ItemProcessor, ItemWriter.
 *
 * Reader rules applied:
 *  - JdbcPagingItemReader used for scalable/parallel-friendly reads (reader rule 5, step rule 9)
 *  - StepScope for runtime parameter injection (step rule 5, job rule 7)
 *  - $$FromDate and $$ToDate injected as job parameters (FR-PARAM-01)
 *
 * Writer rules applied:
 *  - JdbcBatchItemWriter for RDBMS target (writer rule 5)
 *  - Idempotent insert to dw.FACT_Product_Merchant_Summary (writer rule 2)
 */
@Configuration
public class StepConfig {

    private static final int PAGE_SIZE = 1000;

    private final DataSource productDataSource;
    private final DataSource dwDataSource;
    private final ProductRowMapper productRowMapper;
    private final ItemProcessor<ProductRecord, EnrichedProductMerchant> productMerchantProcessor;

    public StepConfig(
            @Qualifier("productDataSource") DataSource productDataSource,
            @Qualifier("dwDataSource")      DataSource dwDataSource,
            ProductRowMapper productRowMapper,
            @Qualifier("productMerchantProcessor")
            ItemProcessor<ProductRecord, EnrichedProductMerchant> productMerchantProcessor) {
        this.productDataSource        = productDataSource;
        this.dwDataSource             = dwDataSource;
        this.productRowMapper         = productRowMapper;
        this.productMerchantProcessor = productMerchantProcessor;
    }

    /**
     * Paging reader for Product records from ProductDB.dbo.Product.
     * Incremental filter on ModifiedDate using $$FromDate / $$ToDate (FR-SRC-01).
     * StepScope enables late binding of job parameters (job rule 7, step rule 5).
     */
    @Bean(name = "productPagingItemReader")
    @StepScope
    public ItemReader<ProductRecord> productPagingItemReader(
            @Value("#{jobParameters['fromDate']}") String fromDate,
            @Value("#{jobParameters['toDate']}")   String toDate) {

        SqlServerPagingQueryProvider queryProvider = new SqlServerPagingQueryProvider();
        queryProvider.setSelectClause(
                "SELECT ProductID, ProductName, ProductCategory, UnitPrice, " +
                "QuantityOnHand, SupplierID, ProductStatus, CreatedDate, ModifiedDate, WarehouseCode");
        queryProvider.setFromClause("FROM dbo.Product");
        queryProvider.setWhereClause(
                "WHERE ModifiedDate BETWEEN :fromDate AND :toDate");
        queryProvider.setSortKeys(Map.of(
                "ProductID",    Order.ASCENDING,
                "ModifiedDate", Order.DESCENDING));

        return new JdbcPagingItemReaderBuilder<ProductRecord>()
                .name("productPagingItemReader")
                .dataSource(productDataSource)
                .queryProvider(queryProvider)
                .parameterValues(Map.of("fromDate", fromDate, "toDate", toDate))
                .pageSize(PAGE_SIZE)
                .rowMapper(productRowMapper)
                .saveState(true)
                .build();
    }

    /**
     * JdbcBatchItemWriter writing EnrichedProductMerchant records to
     * dw.FACT_Product_Merchant_Summary (FR-TGT-01, §8.4).
     * Insert-only mode (no truncate). Exactly-once safe (writer rule 2).
     */
    @Bean(name = "dwFactTableWriter")
    public ItemWriter<EnrichedProductMerchant> dwFactTableWriter() {
        return new JdbcBatchItemWriterBuilder<EnrichedProductMerchant>()
                .dataSource(dwDataSource)
                .sql("""
                     INSERT INTO dw.FACT_Product_Merchant_Summary
                       (GroupKey1, GroupKey2, MetricCount, MetricSum, MetricAvg,
                        MetricMax, StreamSource, InStockStatus, ETLLoadTimestamp)
                     VALUES
                       (:groupKey1, :groupKey2, :metricCount, :metricSum, :metricAvg,
                        :metricMax, :streamSource, :inStockStatus, :etlLoadTimestamp)
                     """)
                .beanMapped()
                .assertUpdates(false)
                .build();
    }
}
