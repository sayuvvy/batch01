# Product-Merchant DW ETL Pipeline

A Spring Batch ETL pipeline that extracts product records from a SQL Server source database, enriches and joins them with merchant data, and loads the results into a data warehouse fact table. Runs on a weekday schedule with email notifications on completion.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.4.0 + Spring Batch |
| Databases | SQL Server (Product DB, Merchant DB, Data Warehouse, Metadata DB) |
| Connection Pool | HikariCP |
| Serialization | Jackson 2 |
| Metrics | Micrometer |
| Testing | JUnit 5, Mockito, Spring Batch Test, H2 (in-memory) |
| Build | Maven (JaCoCo coverage gate: 80%) |

---

## Architecture

The pipeline is a single Spring Batch job (`productMerchantDwLoadJob`) with three sequential steps:

```
┌─────────────────────────────────────────────────────────────┐
│  productMerchantDwLoadJob                                   │
│                                                             │
│  Step 1: preSessionSqlStep (Tasklet)                        │
│    └─ Staging cleanup, ETL run log, target backup,         │
│       statistics update                                     │
│                                                             │
│  Step 2: productExtractStep (Chunk — 1,000 records)         │
│    ├─ Reader:     JdbcPagingItemReader → ProductRecord       │
│    │              (ProductDB.dbo.Product, date-windowed)    │
│    ├─ Processor:  productMerchantProcessor                  │
│    │              (quality checks, enrichment, joining,     │
│    │               routing, aggregation)                    │
│    └─ Writer:     JdbcBatchItemWriter → EnrichedProductMerchant │
│                   (dw.FACT_Product_Merchant_Summary)        │
│                                                             │
│  Step 3: postJobNotifyStep (Tasklet)                        │
│    └─ Evaluates row counts, sends email (success/warn/fail) │
└─────────────────────────────────────────────────────────────┘
```

**Key design properties:**
- **Idempotent** — re-running produces the same final result (insert-only writes, no truncate)
- **Fault-tolerant** — skip and retry via `EtlSkipRetryPolicy` (error threshold: 100, max retries: 2)
- **Date-windowed** — each run processes one calendar day: `fromDate = yesterday 00:00:00`, `toDate = yesterday 23:59:59`
- **Scheduler-triggered only** — `spring.batch.job.enabled=false`; cron fires the job

---

## Project Structure

```
BATCH/product-merchant-dw-etl/
├── src/
│   ├── main/
│   │   ├── java/com/company/etl/
│   │   │   ├── config/          # Job, Step, DataSource, Scheduler, Interceptor config
│   │   │   ├── interceptor/     # Request/process interceptors
│   │   │   ├── listener/        # Job & step event listeners
│   │   │   ├── mapping/         # RowMapper implementations
│   │   │   ├── model/           # ProductRecord, EnrichedProductMerchant, etc.
│   │   │   ├── policy/          # EtlSkipRetryPolicy
│   │   │   ├── processor/       # productMerchantProcessor
│   │   │   ├── reader/          # Supporting reader components
│   │   │   ├── tasklet/         # Pre-session and post-notify tasklets
│   │   │   ├── writer/          # Supporting writer components
│   │   │   └── BatchApplication.java
│   │   └── resources/
│   │       ├── application.yml          # Default config (env-var driven)
│   │       ├── application-local.yml    # Local override
│   │       └── db/local/               # Local SQL scripts
│   └── test/
│       └── java/com/company/etl/       # JUnit 5 + Mockito tests
└── pom.xml
```

---

## Prerequisites

- Java 17+
- Maven 3.8+
- SQL Server instances for:
  - ProductDB (source)
  - MerchantDB (source)
  - DataWarehouseDB (target)
  - BatchMetaDB (Spring Batch metadata)
- SMTP server for email notifications

---

## Configuration

All sensitive config is environment-variable driven. Copy `.env.example` to `.env` (or export directly) before running locally.

| Environment Variable | Default | Description |
|---|---|---|
| `ETL_PRODUCT_DB_HOST` | `sqlserver-product.company.com` | Product source DB host |
| `ETL_MERCHANT_DB_HOST` | `sqlserver-merchant.company.com` | Merchant source DB host |
| `ETL_DW_DB_HOST` | `sqlserver-dw.company.com` | Data warehouse target DB host |
| `ETL_META_DB_HOST` | `metadb02.company.com` | Spring Batch metadata DB host |
| `ETL_META_DB_NAME` | `BatchMetaDB` | Metadata database name |
| `ETL_SMTP_HOST` | `smtp.company.com` | SMTP relay host |
| `ETL_NOTIFY_ETL_TEAM` | `etl-team@company.com` | Primary notification recipient |
| `ETL_NOTIFY_DATA_OPS` | `data-ops@company.com` | Data operations team |
| `ETL_NOTIFY_ONCALL` | `oncall@company.com` | On-call engineer |
| `ETL_NOTIFY_MANAGER` | `manager@company.com` | CC manager |

All database ports default to **1433**. Connection pools are sized 5–10 connections per datasource.

---

## Running Locally

### 1. Build

```bash
cd BATCH/product-merchant-dw-etl
mvn clean package -DskipTests
```

### 2. Start with local profile

```bash
java -Dspring.profiles.active=local -jar target/product-merchant-dw-etl-1.0.0.jar
```

The local profile (`application-local.yml`) overrides DB hosts to point at local/test instances.

### 3. Trigger a manual run (HTTP)

The `LocalJobLauncherController` exposes a REST endpoint to fire the job on demand (bypasses the scheduler):

```bash
POST http://localhost:8080/api/batch/run
```

The job runs with `fromDate`/`toDate` set to the previous calendar day by default.

---

## Scheduling

The job runs automatically on **weekdays at 02:00 AM UTC** via the cron expression `0 0 2 * * MON-FRI`.

Each execution gets a unique `runAt` timestamp appended to its parameters so that Spring Batch creates a distinct `JobInstance` per run while still being safe to re-run.

---

## Monitoring

- **Actuator endpoints** exposed: `health`, `info`, `metrics`
  - Health: `GET /actuator/health`
  - Metrics: `GET /actuator/metrics`
- **Logging**: DEBUG for `com.company.etl`, INFO for `org.springframework.batch`
- **Email notifications**: sent at job completion with row counts and status (SUCCESS / WARNING / FAILURE)
- **Metrics**: Micrometer instrumentation for batch step durations and record counts

---

## Testing

```bash
mvn test
```

Tests use H2 in-memory database and Spring Batch's `JobLauncherTestUtils`. JaCoCo enforces an **80% line coverage minimum** — the build fails if coverage drops below this threshold.

```bash
# Run tests with coverage report
mvn verify
# Report at: target/site/jacoco/index.html
```

---

## Data Flow Summary

```
ProductDB.dbo.Product
  (date-windowed JDBC page read)
         │
         ▼
  productMerchantProcessor
  ├── Data quality checks
  ├── Merchant join (MerchantDB)
  ├── Enrichment & routing
  └── Aggregation
         │
         ▼
  dw.FACT_Product_Merchant_Summary
  (insert-only, idempotent)
```
