-- =============================================================
-- LOCAL seed: dbo.Product — covers all tier/status/freshness
--             branches in ProductMerchantProcessor
-- =============================================================
-- PREMIUM  tier (>= 1000) — Active — FRESH
INSERT INTO dbo.Product VALUES (1,  'Laptop Pro',         'Electronics',  1499.99, 25, 1, 'Active',       CURRENT_TIMESTAMP, DATEADD('DAY', -2,  CURRENT_TIMESTAMP), 'WH-01');
-- STANDARD tier (500-999) — Active — RECENT
INSERT INTO dbo.Product VALUES (2,  'Tablet Ultra',       'Electronics',   799.00, 50, 2, 'Active',       DATEADD('DAY', -15, CURRENT_TIMESTAMP), DATEADD('DAY', -15, CURRENT_TIMESTAMP), 'WH-01');
-- ECONOMY  tier (100-499) — Clearance — RECENT
INSERT INTO dbo.Product VALUES (3,  'Wireless Mouse',     'Peripherals',   149.99, 10, 1, 'Clearance',    DATEADD('DAY', -20, CURRENT_TIMESTAMP), DATEADD('DAY', -20, CURRENT_TIMESTAMP), 'WH-02');
-- BUDGET   tier (< 100)   — Active  — STALE
INSERT INTO dbo.Product VALUES (4,  'USB Cable',          'Accessories',    12.99,  0, 2, 'Active',       DATEADD('DAY', -90, CURRENT_TIMESTAMP), DATEADD('DAY', -90, CURRENT_TIMESTAMP), 'WH-02');
-- PREMIUM  tier            — Discontinued — FRESH
INSERT INTO dbo.Product VALUES (5,  'Smart Watch Elite',  'Wearables',    1200.00, 15, 3, 'Discontinued', CURRENT_TIMESTAMP, DATEADD('DAY', -1,  CURRENT_TIMESTAMP), 'WH-03');
-- STANDARD tier            — Active — FRESH — no supplier
INSERT INTO dbo.Product VALUES (6,  'Bluetooth Speaker',  'Audio',         599.00, 30, 2, 'Active',       CURRENT_TIMESTAMP, DATEADD('DAY', -3,  CURRENT_TIMESTAMP), 'WH-01');
-- ECONOMY  tier            — Active — STALE
INSERT INTO dbo.Product VALUES (7,  'HDMI Cable 4K',      'Accessories',   199.99, 12, 3, 'Active',       DATEADD('DAY', -45, CURRENT_TIMESTAMP), DATEADD('DAY', -45, CURRENT_TIMESTAMP), 'WH-03');
-- BUDGET   tier            — Clearance — RECENT
INSERT INTO dbo.Product VALUES (8,  'Screen Cleaner Kit', 'Accessories',    24.99, 75, 1, 'Clearance',    DATEADD('DAY', -10, CURRENT_TIMESTAMP), DATEADD('DAY', -10, CURRENT_TIMESTAMP), 'WH-02');
-- NULL unit price (defaults to 0.00)
INSERT INTO dbo.Product VALUES (9,  'Unknown Widget',     'Misc',           NULL,   5, 2, 'Active',       CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'WH-01');
-- NULL quantity (defaults to 0)
INSERT INTO dbo.Product (ProductID, ProductName, ProductCategory, UnitPrice, SupplierID, ProductStatus, CreatedDate, ModifiedDate, WarehouseCode)
                  VALUES (10, 'Spare Part X',   'Industrial',    250.00,  3, 'Active', CURRENT_TIMESTAMP, DATEADD('DAY', -5, CURRENT_TIMESTAMP), 'WH-03');
