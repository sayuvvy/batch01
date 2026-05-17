-- =============================================================
-- LOCAL seed: dbo.Merchant — covers all risk-score / region
--             branches in ProductMerchantProcessor
-- =============================================================
-- Risk 1.0 — CreditLimit > 100k, IsActive = 1, Region = US (AMERICAS)
INSERT INTO dbo.Merchant VALUES (1, 'TechVision USA',    'Distributor', 'info@techvision.com',  '+1-555-0100', 'US',     DATEADD('DAY', -365, CURRENT_TIMESTAMP), 250000.00, 1, 'Electronics');
-- Risk 2.5 — CreditLimit <= 100k, IsActive = 1, Region = UK (EMEA)
INSERT INTO dbo.Merchant VALUES (2, 'EuroTech Ltd',      'Retailer',    'contact@eurotech.co',  '+44-555-0200', 'UK',    DATEADD('DAY', -180, CURRENT_TIMESTAMP),  45000.00, 1, 'Peripherals');
-- Risk 5.0 — IsActive = 0, Region = INDIA (APAC)
INSERT INTO dbo.Merchant VALUES (3, 'IndiaSupply Co',    'Wholesaler',  'sales@indiasupply.in', '+91-555-0300', 'INDIA', DATEADD('DAY', -500, CURRENT_TIMESTAMP),  75000.00, 0, 'Industrial');
-- Risk 1.0 — CreditLimit > 100k, IsActive = 1, Region = CA (AMERICAS)
INSERT INTO dbo.Merchant VALUES (4, 'CanadaMart Inc',    'Distributor', 'info@canadamart.ca',   '+1-555-0400', 'CA',    DATEADD('DAY', -200, CURRENT_TIMESTAMP), 180000.00, 1, 'Accessories');
-- Risk 2.5 — CreditLimit <= 100k, IsActive = 1, Region = AU (APAC)
INSERT INTO dbo.Merchant VALUES (5, 'AustraliaTech Pty', 'Retailer',    'au@austtech.com',      '+61-555-0500', 'AU',   DATEADD('DAY', -90,  CURRENT_TIMESTAMP),  60000.00, 1, 'Electronics');
