-- =============================================================
-- LOCAL seed: dbo.Product — 10,000 rows
-- Compatible: Microsoft SQL Server 2016+ and Azure SQL
--
-- Strategy: recursive CTE (WITH ... AS) generates IDs 1..10000.
--   OPTION (MAXRECURSION 10000) raises the default recursion
--   limit of 100 to allow the full 10k row generation.
--   Column values are derived deterministically from the row
--   number so every tier / status / freshness branch is covered
--   in a repeating cycle — no procedural code needed.
--
-- SQL Server compatibility changes vs H2 version:
--   WITH RECURSIVE  → WITH  (SQL Server uses standard CTE syntax)
--   MOD             → %     (SQL Server modulo operator)
--   LPAD()          → RIGHT('00000' + CAST(n AS VARCHAR(10)), 5)
--   DATEADD('DAY')  → DATEADD(DAY, ...)  (no quotes around unit)
--   CAST(n AS VARCHAR) → CAST(n AS VARCHAR(10))  (explicit length)
--   OPTION (MAXRECURSION 10000) required at end of statement
--
-- Tier distribution  (based on UnitPrice):
--   ID % 10 = 0        → PREMIUM   (>= 1000)
--   ID % 10 in (1,2,3) → STANDARD  (500–999)
--   ID % 10 in (4,5,6) → ECONOMY   (100–499)
--   ID % 10 in (7,8,9) → BUDGET    (<  100)
--
-- ProductStatus cycle  (ID % 7):
--   0,1,2,3,4 → Active  |  5 → Clearance  |  6 → Discontinued
--
-- Freshness cycle  (ModifiedDate offset):
--   ID % 3 = 0 → FRESH  (2 days ago)
--   ID % 3 = 1 → RECENT (15 days ago)
--   ID % 3 = 2 → STALE  (60 days ago)
--
-- NULL edge cases:
--   ID % 50 = 0  → UnitPrice NULL        (DQ default value test)
--   ID % 75 = 0  → QuantityOnHand NULL   (DQ default value test)
--
-- SupplierID cycles 1..5 (matches seed-merchant.sql MerchantIDs)
-- WarehouseCode cycles WH-01..WH-05
-- =============================================================

;WITH seq(n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 10000
)
INSERT INTO dbo.Product
    (ProductID, ProductName, ProductCategory, UnitPrice, QuantityOnHand,
     SupplierID, ProductStatus, CreatedDate, ModifiedDate, WarehouseCode)
SELECT
    -- ProductID
    n,

    -- ProductName  (prefix rotates across 20 names, suffix = zero-padded ID)
    CONCAT(
        CASE (n % 20)
            WHEN  0 THEN 'Laptop'
            WHEN  1 THEN 'Tablet'
            WHEN  2 THEN 'Monitor'
            WHEN  3 THEN 'Keyboard'
            WHEN  4 THEN 'Mouse'
            WHEN  5 THEN 'Headset'
            WHEN  6 THEN 'Webcam'
            WHEN  7 THEN 'USB Hub'
            WHEN  8 THEN 'SSD Drive'
            WHEN  9 THEN 'HDD'
            WHEN 10 THEN 'Docking Station'
            WHEN 11 THEN 'HDMI Cable'
            WHEN 12 THEN 'Power Bank'
            WHEN 13 THEN 'Smart Watch'
            WHEN 14 THEN 'Bluetooth Speaker'
            WHEN 15 THEN 'Wireless Charger'
            WHEN 16 THEN 'Network Switch'
            WHEN 17 THEN 'Security Camera'
            WHEN 18 THEN 'Graphics Card'
            ELSE         'RAM Module'
        END,
        ' ',
        CHAR(65 + (n % 26)),       -- A–Z suffix letter
        '-',
        RIGHT('00000' + CAST(n AS VARCHAR(10)), 5)   -- zero-padded ID
    ),

    -- ProductCategory (10-way cycle)
    CASE (n % 10)
        WHEN 0 THEN 'Electronics'
        WHEN 1 THEN 'Peripherals'
        WHEN 2 THEN 'Accessories'
        WHEN 3 THEN 'Wearables'
        WHEN 4 THEN 'Audio'
        WHEN 5 THEN 'Networking'
        WHEN 6 THEN 'Storage'
        WHEN 7 THEN 'Imaging'
        WHEN 8 THEN 'Industrial'
        ELSE        'Misc'
    END,

    -- UnitPrice — NULL every 50th row, else tier-based
    CASE
        WHEN (n % 50) = 0 THEN NULL
        WHEN (n % 10) = 0 THEN CAST(1000.00 + (n % 4000) AS DECIMAL(18,2))          -- PREMIUM
        WHEN (n % 10) IN (1,2,3) THEN CAST(500.00 + (n % 500) AS DECIMAL(18,2))     -- STANDARD
        WHEN (n % 10) IN (4,5,6) THEN CAST(100.00 + (n % 400) AS DECIMAL(18,2))     -- ECONOMY
        ELSE                          CAST(1.99   + (n % 98)  AS DECIMAL(18,2))      -- BUDGET
    END,

    -- QuantityOnHand — NULL every 75th row, else 0..499 cycle
    CASE
        WHEN (n % 75) = 0 THEN NULL
        ELSE (n % 500)
    END,

    -- SupplierID cycles 1..5
    ((n % 5) + 1),

    -- ProductStatus (7-way cycle → ~71% Active, ~14% Clearance, ~14% Discontinued)
    CASE (n % 7)
        WHEN 5 THEN 'Clearance'
        WHEN 6 THEN 'Discontinued'
        ELSE        'Active'
    END,

    -- CreatedDate — between 30 and 730 days ago (cycles every 701 rows)
    DATEADD(DAY, -( 30 + (n % 701) ), CURRENT_TIMESTAMP),

    -- ModifiedDate — freshness bucket drives the DW pipeline's DataFreshnessFlag
    CASE (n % 3)
        WHEN 0 THEN DATEADD(DAY, -2,  CURRENT_TIMESTAMP)    -- FRESH  (≤ 7 days)
        WHEN 1 THEN DATEADD(DAY, -15, CURRENT_TIMESTAMP)    -- RECENT (8–30 days)
        ELSE        DATEADD(DAY, -60, CURRENT_TIMESTAMP)    -- STALE  (> 30 days)
    END,

    -- WarehouseCode cycles WH-01..WH-05
    CONCAT('WH-0', CAST(((n % 5) + 1) AS VARCHAR(1)))

FROM seq
OPTION (MAXRECURSION 10000);
