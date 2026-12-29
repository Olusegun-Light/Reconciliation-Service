# reconciliation-service

Checks that the money a bank says moved is the money the ledger says moved, and tracks every difference
until someone explains it. Java 25, Spring Boot 4.2, PostgreSQL, Kafka, MongoDB, Spring Batch.

Every payments company does this daily. The bank sends a statement of what really happened in the
settlement account. The ledger has its own record. If the two disagree, money is missing, duplicated or
stuck, and someone has to find out why before customers or auditors do. This service reads bank
statements (CSV or ISO 20022 camt.053), receives every posting from
[ledger-service](https://github.com/Olusegun-Light/Ledger-service) over Kafka, matches the two, and turns
each mismatch into a **break** that operators investigate and resolve.
Project 3 of 4 in a mini fintech backend.

## Architecture

```mermaid
flowchart LR
    Ops[Operations team] -->|upload statement| Upload
    Ops -->|work breaks, reports, CSV| API
    Ledger[ledger-service] -->|outbox relay| Kafka[(Kafka topic ledger.entry-posted)]
    subgraph reconciliation-service
        Upload["Statement import: quick (in memory) or bulk (Spring Batch, chunks of 500)"]
        Parsers["Parsers: CSV, camt.053"]
        Listener["Ledger listener: idempotent, dead-letter topic"]
        Engine["Matching engine: exact reference, batch, amount and date"]
        API[REST API /api/v1]
        Jobs["Scheduled jobs: break ageing, monthly partitions"]
        Upload --> Parsers
        API --> Engine
    end
    Kafka --> Listener
    Upload --> PG[(PostgreSQL: statements, ledger lines partitioned by month, runs, breaks)]
    Upload -->|original file| Mongo[(MongoDB: raw statement archive)]
    Listener --> PG
    Engine --> PG
    Jobs --> PG
```

The matching domain (`domain/`) is plain Java with no Spring imports: `Money`, `StatementLine`,
`LedgerLine`, a sealed `MatchResult` and three `MatchRule` strategies. It is tested without a database.

## How a reconciliation works

```mermaid
sequenceDiagram
    actor O as Operator
    participant R as reconciliation-service
    participant K as Kafka
    participant L as ledger-service

    L->>K: ledger.entry-posted (deposit, reference FLW-123)
    K->>R: event, stored once as a ledger line (by entry id)
    O->>R: POST /statements (bank file)
    R->>R: hash, parse every line, store all or nothing, archive original in Mongo
    O->>R: POST /statements/{id}/reconciliation
    R->>R: match bank lines against unclaimed ledger lines (+/- 2 days)
    R-->>O: run summary: matched, breaks by kind
    O->>R: POST /breaks/{id}/investigation (If-Match: version)
    O->>R: POST /breaks/{id}/notes
    O->>R: POST /breaks/{id}/resolution (reason, operator)
    Note over R: Unresolved breaks age in Lagos calendar days and alert once when overdue
```

## Run it

Requires Docker, and [ledger-service](https://github.com/Olusegun-Light/Ledger-service) running first,
because this service reads the ledger's Kafka (`docker compose --profile app up -d` in its folder).

Everything in containers:

```bash
docker compose --profile app up -d --build
open http://localhost:8082/swagger-ui.html
```

The app container joins the ledger's Docker network (`ledger-service_default`) to reach `kafka:29092`.

Development: `docker compose up -d` (Postgres on 5436, Mongo on 27018), then `./gradlew bootRun`.
Tests: `./gradlew test` (needs Docker: integration tests use Testcontainers for Postgres, Kafka and Mongo).

Try it: make a deposit in the ledger's Swagger with `"reference": "FLW-1"`, upload a CSV with a line
for the same reference and amount, then reconcile it.
Sample files are in samples/.

```csv
id,value_date,amount,direction,reference,narration
S1,2026-12-29,1500.00,CR,FLW-1,TRF FROM ADA
S2,2026-12-29,75.00,DR,,SMS ALERT FEE
```

## API (highlights)

| Area | Method | Path | |
|---|---|---|---|
| Statements | POST | `/api/v1/statements` | upload CSV or camt.053 (201; 409 duplicate file; 422 with every bad line) |
| | POST | `/api/v1/statements/bulk` | large CSV: 202 straight away, imported in chunks in the background |
| | GET | `/api/v1/statements/{id}/progress` | bulk import status and lines so far |
| | POST | `/api/v1/statements/{id}/import/restart` | resume a failed bulk import from the last commit |
| | POST | `/api/v1/statements/{id}/import/abandon` | give up on a failed import and remove its lines |
| | GET | `/api/v1/statements/{id}/lines` | parsed lines in file order |
| | GET | `/api/v1/statements/{id}/totals` | in, out and net per currency (SQL aggregate) |
| | GET | `/api/v1/statements/{id}/raw` | the original file, byte for byte, from the archive |
| Ledger | GET | `/api/v1/ledger-lines?from=&to=` | ledger lines received from Kafka |
| Runs | POST | `/api/v1/statements/{id}/reconciliation` | run the matching engine (201) |
| | GET | `/api/v1/runs/{runId}/breaks?kind=` | breaks found by a run |
| Breaks | GET | `/api/v1/breaks?status=&assignedTo=` | the work queue |
| | POST | `/api/v1/breaks/{id}/investigation` | pick up (needs `If-Match` and `X-Operator`) |
| | POST | `/api/v1/breaks/{id}/notes` | add a note |
| | POST | `/api/v1/breaks/{id}/resolution` | resolve with a reason |
| | POST | `/api/v1/breaks/{id}/release` | hand it back |
| Reports | GET | `/api/v1/breaks/report` and `/report.csv` | unresolved breaks with age; spreadsheet-safe CSV |
| Ops | GET | `/api/v1/dashboard` | key figures, gathered in parallel |
| | GET | `/api/v1/admin/ledger-partitions` | monthly partitions; detach a past month to archive it |

Errors are RFC 9457 `application/problem+json`.

## When things go wrong

Each row is covered by an automated test unless it says otherwise.

| What happens | What the service does | Proven by |
|---|---|---|
| The same statement is uploaded twice, even under another name | SHA-256 of the bytes is unique in the database; second upload gets 409 with the first statement's id | `StatementControllerTest.uploadingTheSameBytesAgainIsRejectedEvenUnderAnotherName`, `StatementRepositoryTest.theDatabaseRefusesASecondRowWithTheSameHash` |
| One bad line in a 300-line file | Nothing is saved; 422 lists every bad line with its line number | `StatementControllerTest.aFileWithBadLinesIsRejectedWholeWithTheLineNumbers`, `CsvStatementParserTest.reportsEveryBadLineWithItsLineNumber` |
| A camt.053 file carries an XXE payload | External entities are never resolved; the file is rejected | `Camt053StatementParserTest.refusesToResolveExternalEntities` |
| The bank includes pending entries | Only booked entries are imported | `Camt053StatementParserTest.readsBookedEntriesAndSkipsPendingOnes` |
| An amount has three decimal places | Rejected, never rounded | `MoneyTest.refusesMoreThanTwoDecimalPlaces` |
| Kafka delivers the same ledger event twice | Stored once, keyed by entry id (still unique after partitioning) | `LedgerEntryListenerTest.theSameEventTwiceIsRecordedOnce`, `LedgerPartitioningTest.theSameLedgerEntryIsStillRecordedOnlyOnce` |
| A broken ledger event arrives | Sent to the dead-letter topic; the next events still arrive | `LedgerEntryListenerTest.aBrokenMessageEndsUpOnTheDeadLetterTopic`, `LedgerEntryListenerTest.aBrokenMessageIsSkippedAndTheNextOneStillArrives` |
| This service is down while the ledger keeps posting | Kafka keeps the events; the consumer group resumes from its committed offset | Kafka consumer-group behaviour; not covered by a dedicated test |
| A posting late in the evening UTC | Dated by the Lagos calendar day, as the bank dates it | `SettlementMovementTest.lateEveningUtcIsAlreadyTomorrowInLagos` |
| Two ledger lines fit one bank line equally well | No guess: both stay unmatched for a human | `MatchingRulesTest.twoEqualCandidatesAreNeverGuessed` |
| A batch payout's lines don't add up to the bank debit | Not matched as a batch | `MatchingRulesTest.aBatchWhoseTotalIsWrongIsNotMatched` |
| A later statement could match an already used ledger line | Ledger lines are claimed by the run that used them | `ReconciliationRunControllerTest.aClaimedLedgerLineIsNotMatchedAgainByALaterStatement` |
| A statement is reconciled twice | 409 | `ReconciliationRunControllerTest.aStatementCanOnlyBeReconciledOnce` |
| Two operators edit the same break | ETag/If-Match: the stale request gets 412; a request without If-Match gets 428 | `BreakControllerTest.actingOnAnOldVersionIsRefused`, `BreakControllerTest.aChangeWithoutIfMatchIsRefused` |
| Someone resolves a break nobody investigated | Lifecycle refuses the move; resolved is final | `BreakControllerTest.anOpenBreakCannotBeResolvedWithoutAnInvestigation`, `BreakStatusTest.resolvedIsFinal` |
| A break is forgotten | Overdue breaks are flagged by a weekday job, once | `BreakReportControllerTest.anAgedBreakIsFlaggedOnlyOnce` |
| An operator name like `=HYPERLINK(...)` reaches the CSV report | Formula-like cells are neutralised before Excel sees them | `BreakReportControllerTest.formulaLikeTextIsNeutralisedForSpreadsheets` |
| A bad line deep in a bulk file, after earlier chunks were committed | The import is rejected and its committed lines are removed | `BulkImportTest.oneBadLineRejectsTheWholeFileEvenAfterEarlierChunksWereSaved` |
| The database fails halfway through a bulk import | Marked FAILED; restart resumes from the last committed chunk, every line exactly once | `ImportRestartTest.aFailedImportRestartsFromTheLastCommitAndEndsWithEveryLineOnce` |
| Someone reconciles a statement that is still importing | Refused until the import completes | `BulkImportTest.aStatementStillImportingCannotBeReconciled` |
| A posting arrives for a month with no partition | Lands in the default partition; a monthly job creates partitions two months ahead | `LedgerPartitioningTest.eachLineIsStoredInItsMonthsPartition`, `LedgerPartitioningTest.upcomingPartitionsAreCreatedAheadAndAskingAgainIsHarmless` |
| The partitioning migration runs on a database with data | Existing rows move into their months | `PartitionMigrationTest.existingLedgerLinesSurviveTheMoveIntoMonthlyPartitions` |

## Design decisions

- **The matching rules never guess.** Rules run in order of certainty (exact reference, batch total,
  amount within two days) and a pairing must be unique both ways. A wrong match hides a real problem;
  an unmatched line costs a human a minute.
- **Results are deterministic.** Input is sorted before matching, so the same data always gives the
  same breaks in the same order.
- **Two import paths.** Normal files are parsed in memory and saved in one transaction. Large files
  stream to disk, return 202, and import in committed chunks with Spring Batch, so a crash restarts
  from the last chunk instead of line 1.
- **Optimistic locking over the API.** Breaks carry their version as an ETag; changes need `If-Match`.
  `@Version` alone can't catch an edit based on a page loaded minutes earlier.
- **`ledger_lines` is partitioned by month, `statement_lines` is not.** Nothing references ledger
  lines by foreign key, so they can be partitioned and old months detached instantly.
  `breaks` references statement lines, which would make partitioning them a much larger change.
- **MongoDB only for the raw archive.** Postgres holds everything that is reconciled and constrained.
  Mongo keeps the exact file each bank sent, keyed by the same SHA-256, for audit.
- **Virtual threads, not reactive code.** Blocking JDBC code on virtual threads scales for I/O; the
  dashboard fans out its queries with `CompletableFuture`. The connection pool, not threads, is the limit.
- **Unique container names in compose.** The app joins two Docker networks and both have a service
  called `postgres`, so it connects by container name (`recon-postgres`).

## What I'd improve next

- Authentication and roles. Today `X-Operator` is trusted as sent; it should come from a verified token.
- Fetch statements from banks automatically (SFTP or API) instead of manual upload.
- Alert to Slack or email instead of only logging overdue breaks.
- Use the camt.053 statement and balance totals to check a file is complete before matching it.
- Bulk import for camt.053 as well as CSV.
- An outbox for this service's own events, if other services start depending on break changes.

## Testing

116 tests across 26 classes: domain unit tests, parser tests, and integration tests on real PostgreSQL,
Kafka and MongoDB through Testcontainers, including migration tests on existing data, Spring Batch
restart after a simulated database outage, and concurrency tests on virtual threads.

## Tech

Java 25 · Spring Boot 4.2 · Gradle (Kotlin DSL, version catalog) · Spring Data JPA / Hibernate ·
PostgreSQL 18 (range partitioning) · Flyway · Spring Kafka · Spring Batch · Spring Data MongoDB ·
Jackson CSV and XML · springdoc-openapi · JUnit 5 · AssertJ · Testcontainers · Docker
