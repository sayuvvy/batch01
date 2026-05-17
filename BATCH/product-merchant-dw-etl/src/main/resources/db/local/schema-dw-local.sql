-- =============================================================
-- LOCAL profile: DataWarehouseDB schema  (H2 / MSSQLServer mode)
-- =============================================================
CREATE SCHEMA IF NOT EXISTS dw;

CREATE TABLE IF NOT EXISTS dw.FACT_Product_Merchant_Summary (
    GroupKey1        NVARCHAR(100),
    GroupKey2        NVARCHAR(50),
    MetricCount      INT,
    MetricSum        DECIMAL(18,2),
    MetricAvg        DECIMAL(18,2),
    MetricMax        DECIMAL(18,2),
    StreamSource     NVARCHAR(30),
    InStockStatus    NVARCHAR(10),
    ETLLoadTimestamp DATETIME2
);

CREATE TABLE IF NOT EXISTS dw.ETL_RunLog_Staging (
    Id          INT AUTO_INCREMENT PRIMARY KEY,
    Info        NVARCHAR(200)
);

CREATE TABLE IF NOT EXISTS dw.ETL_RunLog (
    RunID       NVARCHAR(36),
    MappingName NVARCHAR(200),
    StartTime   DATETIME2,
    Status      NVARCHAR(50)
);

CREATE TABLE IF NOT EXISTS dw.FACT_Product_Merchant_Summary_BKP (
    GroupKey1        NVARCHAR(100),
    GroupKey2        NVARCHAR(50),
    MetricCount      INT,
    MetricSum        DECIMAL(18,2),
    MetricAvg        DECIMAL(18,2),
    MetricMax        DECIMAL(18,2),
    StreamSource     NVARCHAR(30),
    InStockStatus    NVARCHAR(10),
    ETLLoadTimestamp DATETIME2
);

CREATE TABLE IF NOT EXISTS dw.REJ_Product_Merchant (
    ProductID       INT,
    ProductName     NVARCHAR(200),
    StreamSource    NVARCHAR(30),
    RejectionReason NVARCHAR(100),
    RejectedAt      DATETIME2
);
