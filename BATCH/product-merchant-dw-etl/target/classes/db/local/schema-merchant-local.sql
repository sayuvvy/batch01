-- =============================================================
-- LOCAL profile: MerchantDB schema  (H2 / MSSQLServer mode)
-- =============================================================
CREATE SCHEMA IF NOT EXISTS dbo;

CREATE TABLE IF NOT EXISTS dbo.Merchant (
    MerchantID       INT            NOT NULL PRIMARY KEY,
    MerchantName     NVARCHAR(200)  NOT NULL,
    MerchantType     NVARCHAR(50),
    ContactEmail     NVARCHAR(200),
    ContactPhone     NVARCHAR(20),
    Region           NVARCHAR(100),
    RegistrationDate DATETIME2,
    CreditLimit      DECIMAL(18,2),
    IsActive         INT,
    MerchantCategory NVARCHAR(100)
);
