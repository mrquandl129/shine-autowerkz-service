# Selective staging integration — review round 1

Branch: `integration/staging-production-20261009`.
Base: feature `8d2f4b8b0fd305b4ca4b7129c61678553d719865`.
Source reviewed: staging `658b12fe4312b31f41cc93a3704fd11ceee7e190`.

This branch extends the tested feature implementation. It does not merge staging's complete history, replace configuration or deploy database changes. Merge into feature remains pending user review.

## Included behavior

- Order creation/update accepts `serviceItemId` and retained `SI_<UUID>` codes alongside the existing legacy service catalog request. Existing Java request constructors remain compatible.
- UUID service lines retain their agreed sale prices and identities in invoice reads, updates, revenue, dashboard statistics and vehicle service history.
- Missing, malformed, hidden or deleted new service references and duplicate UUID services within one vehicle are rejected. A previously sold service may remain on its own invoice after its definition is hidden or soft deleted.
- New model creation generates its missing code, preserving explicit codes and existing XL sizes.
- PostgreSQL retains referential integrity through generated legacy/UUID reference columns and a native FK for each parent table.
- A pre-existing feature bug discovered during actual API tests is fixed: cancelled invoices no longer cause the next invoice to reuse their code. Order/detail number allocation is atomic using the existing `daily_sequence` table, considers all prior matching codes, and keeps the visible formats unchanged.

Feature cancellation, stock guards, partial purchase-order receipts, quote code handling, binary CSV export, appointments, blog, CRM and authentication remain on the feature implementation. No staging seed data, credentials, dependencies or deployment configuration are imported.

## Executed verification

- Java 17: `gradlew test bootJar --no-daemon`: **34 tests passed**, zero failures.
- Actual HTTP API against a disposable PostgreSQL 17 database: **10 compatibility tests passed**. These cover legacy/UUID invoice round trips, agreed price, unpaid status, cross-order detail rejection, invalid service rejection, stock guards, single cancellation restock, next/concurrent invoice creation, partial/invalid PO receipts, quote-code non-reuse, binary CSV, unpaid exclusion and paid SI revenue, AI token/idempotency, blog/segments availability, historical hidden service edits and XL model creation.
- PostgreSQL regression: **15 reporting/history assertions passed**, plus integrity checks for invalid legacy/UUID references, malformed UUIDs, parent deletion, historical orphan retention, migration reruns and exact SI prefix recognition. Fixtures execute in an isolated transaction and roll back.
- Fresh integrated database initialization succeeded; both generated-reference FKs are validated on the fresh schema.
- `git diff --check` passed.

Tests used newly created local containers/databases. Production data and services were not contacted. Frontend browser verification is tracked separately in the frontend review document.

## Database rollout after approval

1. Back up the intended database and inspect `database/audit/foreign-key-orphans.sql`. Repair malformed existing SI UUIDs before adding the generated UUID column. A custom-named catalog-only FK also needs reviewed replacement; the migration replaces `fk_order_service_dtl_catalog`.
2. Apply `database/migrations/20261009_service_item_order_reporting.sql` before enabling new SI invoice writes.
3. Apply the updated `database/init-db/02-function.sql` (identical to `src/main/resources/function.sql`). Changing a resource file alone does not replace functions in an existing database.
4. Audit existing orphan references, repair them deliberately, then validate `fk_order_service_dtl_legacy_catalog` and `fk_order_service_dtl_service_item`. `NOT VALID` preserves existing valid-format orphans during upgrade while enforcing new writes and parent deletion immediately.
5. Deploy the reviewed server/frontend pair and run business smoke tests.

SI reports use the stored sale price times quantity, including historical inactive/deleted definitions. Legacy report calculations are preserved. SI gross/net currently share the recorded sale amount because original SI list prices were not stored with historical invoices. Do not narrow the public code column back to 20 characters while SI lines exist.

## Reproduce the database regression

Generate SQL from the actual repository queries/functions with:

```text
python scripts/verification/verify_service_item_reporting.py <temporary-output.sql>
```

Run the output with PostgreSQL `psql -v ON_ERROR_STOP=1` against a disposable database. Do not use production for the regression fixture. API compatibility tests live in the paired frontend branch at `e2e/integration/api-compatibility.spec.ts` and require an explicit local `INTEGRATION_API_URL`.
