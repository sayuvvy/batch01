-- =============================================================
-- LOCAL seed: dbo.Merchant — 10,000 rows
-- Target DB : merchdb02  (localhost\SQLEXPRESS01)
-- Compatible: Microsoft SQL Server 2016+ and Azure SQL
--
-- Strategy: recursive CTE generates IDs 1..10000.
--   OPTION (MAXRECURSION 10000) raises the default 100-row limit.
--   All column values are derived deterministically from the row
--   number (n) so every risk/region/type combination exercised
--   by ProductMerchantProcessor is fully covered.
--
-- Risk Score coverage (matches computeRiskScore() in processor):
--   RISK 1.0  — CreditLimit > 100k  AND IsActive = 1   → n % 5 = 0
--   RISK 2.0  — CreditLimit > 50k   AND IsActive = 1   → n % 5 = 1
--   RISK 3.0  — CreditLimit > 10k   (any IsActive)     → n % 5 = 2
--   RISK 4.0  — CreditLimit = NULL  (UNKNOWN)           → n % 5 = 3
--   RISK 5.0  — IsActive = 0        (HIGH / Inactive)  → n % 5 = 4
--
-- Region coverage (matches mapRegionGroup() in processor):
--   AMERICAS  — US, USA, CANADA, NORTH AMERICA, MEXICO   (n % 15 in 0..4)
--   EMEA      — UK, GERMANY, FRANCE, EUROPE               (n % 15 in 5..8)
--   APAC      — INDIA, CHINA, JAPAN, AUSTRALIA, APAC      (n % 15 in 9..13)
--   OTHER     — OTHER                                      (n % 15 = 14)
--
-- MerchantType cycle (6-way): Distributor, Retailer, Wholesaler,
--   Manufacturer, Broker, Direct
--
-- MerchantCategory (10-way): Electronics, Peripherals, Accessories,
--   Wearables, Audio, Networking, Storage, Imaging, Industrial, Misc
--   — mirrors dbo.Product category cycle so join keys align.
--
-- CreditLimit tiers:
--   n % 5 = 0 → 110000 + (n % 400000)   RISK_LOW    (> 100k, active)
--   n % 5 = 1 →  55000 + (n % 45000)    RISK_MED_LOW(> 50k, active)
--   n % 5 = 2 →  15000 + (n % 85000)    RISK_MEDIUM (> 10k)
--   n % 5 = 3 →  NULL                   RISK_UNKNOWN
--   n % 5 = 4 →  25000 + (n % 50000)    RISK_HIGH   (IsActive=0)
--
-- IsActive:
--   0 (Inactive) only when n % 5 = 4  (~20% of rows)
--   1 (Active)   for all other buckets (~80% of rows)
--
-- RegistrationDate: between 30 and 3650 days ago (10-year spread)
-- ContactEmail: deterministic pattern — merchant{n}@domain{n%20}.com
-- ContactPhone: +1-555-XXXX (zero-padded n % 10000)
--
-- NULL edge cases:
--   n % 50  = 0  → CreditLimit NULL        (UNKNOWN risk path)
--   n % 100 = 0  → ContactEmail NULL       (optional field)
--   n % 150 = 0  → ContactPhone NULL       (optional field)
--   n % 200 = 0  → Region NULL             (OTHER group in processor)
-- =============================================================

;WITH seq(n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 10000
)
INSERT INTO dbo.Merchant
    (MerchantID, MerchantName, MerchantType, ContactEmail, ContactPhone,
     Region, RegistrationDate, CreditLimit, IsActive, MerchantCategory)
SELECT
    -- MerchantID
    n,

    -- MerchantName  (prefix cycles 20 company archetypes, suffix = zero-padded ID)
    CONCAT(
        CASE (n % 20)
            WHEN  0 THEN 'TechVision'
            WHEN  1 THEN 'GlobalTrade'
            WHEN  2 THEN 'NexusSupply'
            WHEN  3 THEN 'AlphaMart'
            WHEN  4 THEN 'PrimeSource'
            WHEN  5 THEN 'EuroTech'
            WHEN  6 THEN 'AsiaPacific'
            WHEN  7 THEN 'OmegaDist'
            WHEN  8 THEN 'SkyBridge'
            WHEN  9 THEN 'CoreLogix'
            WHEN 10 THEN 'SwiftMerch'
            WHEN 11 THEN 'TrustGoods'
            WHEN 12 THEN 'PeakRetail'
            WHEN 13 THEN 'NovaTrade'
            WHEN 14 THEN 'MetroLink'
            WHEN 15 THEN 'GreenLeaf'
            WHEN 16 THEN 'IronWorks'
            WHEN 17 THEN 'BlueStar'
            WHEN 18 THEN 'RedRock'
            ELSE         'SilverLine'
        END,
        ' ',
        CHAR(65 + (n % 26)),                                     -- A–Z suffix letter
        '-',
        RIGHT('00000' + CAST(n AS VARCHAR(10)), 5)               -- zero-padded ID
    ),

    -- MerchantType (6-way cycle)
    CASE (n % 6)
        WHEN 0 THEN 'Distributor'
        WHEN 1 THEN 'Retailer'
        WHEN 2 THEN 'Wholesaler'
        WHEN 3 THEN 'Manufacturer'
        WHEN 4 THEN 'Broker'
        ELSE        'Direct'
    END,

    -- ContactEmail — NULL every 100th row, else deterministic address
    CASE
        WHEN (n % 100) = 0 THEN NULL
        ELSE CONCAT(
                 'merchant',
                 CAST(n AS VARCHAR(10)),
                 '@',
                 CASE (n % 20)
                     WHEN  0 THEN 'techvision.com'
                     WHEN  1 THEN 'globaltrade.net'
                     WHEN  2 THEN 'nexussupply.co'
                     WHEN  3 THEN 'alphamart.com'
                     WHEN  4 THEN 'primesource.io'
                     WHEN  5 THEN 'eurotech.eu'
                     WHEN  6 THEN 'asiapac.com'
                     WHEN  7 THEN 'omegadist.net'
                     WHEN  8 THEN 'skybridge.com'
                     WHEN  9 THEN 'corelogix.io'
                     WHEN 10 THEN 'swiftmerch.com'
                     WHEN 11 THEN 'trustgoods.net'
                     WHEN 12 THEN 'peakretail.com'
                     WHEN 13 THEN 'novatrade.co'
                     WHEN 14 THEN 'metrolink.com'
                     WHEN 15 THEN 'greenleaf.org'
                     WHEN 16 THEN 'ironworks.net'
                     WHEN 17 THEN 'bluestar.com'
                     WHEN 18 THEN 'redrock.io'
                     ELSE        'silverline.com'
                 END
             )
    END,

    -- ContactPhone — NULL every 150th row, else +1-555-XXXX
    CASE
        WHEN (n % 150) = 0 THEN NULL
        ELSE CONCAT('+1-555-', RIGHT('0000' + CAST((n % 10000) AS VARCHAR(10)), 4))
    END,

    -- Region — NULL every 200th row → maps to OTHER in processor
    CASE
        WHEN (n % 200) = 0 THEN NULL
        ELSE CASE (n % 15)
            WHEN  0 THEN 'US'
            WHEN  1 THEN 'USA'
            WHEN  2 THEN 'CANADA'
            WHEN  3 THEN 'NORTH AMERICA'
            WHEN  4 THEN 'MEXICO'
            WHEN  5 THEN 'UK'
            WHEN  6 THEN 'GERMANY'
            WHEN  7 THEN 'FRANCE'
            WHEN  8 THEN 'EUROPE'
            WHEN  9 THEN 'INDIA'
            WHEN 10 THEN 'CHINA'
            WHEN 11 THEN 'JAPAN'
            WHEN 12 THEN 'AUSTRALIA'
            WHEN 13 THEN 'APAC'
            ELSE        'OTHER'
        END
    END,

    -- RegistrationDate: 30–3650 days ago (10-year spread, cycles every 3621 rows)
    DATEADD(DAY, -(30 + (n % 3621)), CURRENT_TIMESTAMP),

    -- CreditLimit — risk-tier based, NULL every 50th row (UNKNOWN path)
    CASE
        WHEN (n % 50) = 0 THEN NULL                                              -- UNKNOWN (4.0)
        WHEN (n % 5)  = 0 THEN CAST(110000 + (n % 400000) AS DECIMAL(18,2))     -- RISK_LOW (1.0)
        WHEN (n % 5)  = 1 THEN CAST(55000  + (n % 45000)  AS DECIMAL(18,2))     -- RISK_MED_LOW (2.0)
        WHEN (n % 5)  = 2 THEN CAST(15000  + (n % 85000)  AS DECIMAL(18,2))     -- RISK_MEDIUM (3.0)
        WHEN (n % 5)  = 3 THEN NULL                                              -- UNKNOWN (4.0)
        ELSE                   CAST(25000  + (n % 50000)  AS DECIMAL(18,2))      -- RISK_HIGH/Inactive (5.0)
    END,

    -- IsActive — 0 (Inactive) when n % 5 = 4, else 1 (Active)
    CASE (n % 5)
        WHEN 4 THEN 0
        ELSE        1
    END,

    -- MerchantCategory (10-way cycle, mirrors dbo.Product ProductCategory)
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
    END

FROM seq
OPTION (MAXRECURSION 10000);
