-- =============================================================
-- LOCAL profile: ProductDB schema  (H2 / MSSQLServer mode)
-- =============================================================
CREATE SCHEMA IF NOT EXISTS dbo;

CREATE TABLE IF NOT EXISTS dbo.Product (
    ProductID       INT            NOT NULL PRIMARY KEY,
    ProductName     NVARCHAR(200)  NOT NULL,
    ProductCategory NVARCHAR(100),
    UnitPrice       DECIMAL(18,2),
    QuantityOnHand  INT            DEFAULT 0,
    SupplierID      INT,
    ProductStatus   NVARCHAR(50),
    CreatedDate     DATETIME2,
    ModifiedDate    DATETIME2,
    WarehouseCode   NVARCHAR(20)
);
