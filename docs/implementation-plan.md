# Financify Implementation Plan

This plan is the working roadmap for hardening Financify. It should be applied in small, verified phases. Do not attempt the full refactor in one uncontrolled change.

## Objective

Refactor and strengthen Financify so that:

- Money calculations are exact.
- Balances cannot silently desynchronize.
- Room migrations never destroy user data.
- Notification capture is safe, private, and testable.
- The app has reliable backup and restore.
- IBI - Isaac Build Ideas branding is added subtly.
- README.md is updated only after the implementation is verified.

## Execution Rules

- Work on branch `refactor/financial-core-and-ibi-branding`.
- Keep README.md untouched until the final phase.
- Run `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` after each meaningful implementation phase.
- Create focused commits by phase.
- Do not keep going if a phase breaks compilation or data integrity.

## Phase 0 - Repository Preparation

- Create or update `.gitignore`.
- Create `AGENTS.md`.
- Create planning docs under `docs/`.
- Establish baseline build and test status.

## Phase 1 - Baseline Audit

- Record current Room version, entities, DAOs, repositories, ViewModels, services, and screens.
- Identify hidden or unused modules, especially credit card code.
- Add characterization tests for the current behavior before changing financial logic.

## Phase 2 - Safe Money Model

- Replace persisted monetary `Double` and `Float` values with `Long`.
- Define `1L = 1 CRC`.
- Add central money formatting and parsing utilities.
- Add Room migrations that convert old REAL values into INTEGER values using controlled table rebuilds.
- Add tests for CRC parsing, formatting, rounding, and migration preservation.

## Phase 3 - Single Source Of Truth For Balances

- Decide whether account balances are derived from history or stored with strict reconciliation.
- Calculate person balances from `DebtTransaction` history instead of manually mutating `Person.balance`.
- Add validation/recalculation use cases.
- Ensure edit and delete operations keep balances correct.

## Phase 4 - Safe Room Migrations

- Remove `fallbackToDestructiveMigration()`.
- Enable `exportSchema = true`.
- Configure Room schema export under `app/schemas`.
- Version schema JSON files.
- Add migration tests for every supported path.

## Phase 5 - Type Safety

- Replace free-form status/type strings with enums and Room TypeConverters.
- Cover transaction type, captured transaction status, debt transaction type, fixed payment status, account type, and source type.
- Add converter tests.

## Phase 6 - Architecture Refactor

- Split `FinanceRepository` into focused repositories.
- Add use cases for financial operations.
- Use Hilt for repositories, parsers, formatters, and services.
- Keep Composables focused on UI state and events.

## Phase 7 - Notification Capture Refactor

- Move parsing out of `NotificationListenerService`.
- Create `RawNotification`, `ParsedNotificationTransaction`, parser interfaces, and parser registry.
- Add parsers for Banco Nacional SMS, SINPE received, SINPE sent, Google Wallet, and a guarded generic bank parser.
- Filter monitored apps through exact configurable package names.
- Remove sensitive Logcat output.
- Add moderate duplicate detection and idempotent classification.

## Phase 8 - Dates And Fixed Payments

- Replace millisecond day math with `java.time`.
- Add a `DateProvider`.
- Correctly handle day 29, 30, and 31 across short months and leap years.
- Add date tests.

## Phase 9 - Transaction Integrity

- Make add, edit, delete, classify, and import operations transactional.
- Ensure editing reverses the old effect before applying the new effect.
- Add movement source fields for traceability.
- Add `createdAt` and `updatedAt` where useful.

## Phase 10 - Import, Reconciliation, And Audit Trail

- Add `ImportBatch`.
- Link imported transactions to their source batch.
- Build reconciliation logic for manual entries, notifications, receipts, and statement imports.
- Never merge or discard financial records without user confirmation.

## Phase 11 - Backup And Restore

- Add complete versioned JSON backup.
- Add CSV export by account and debt history.
- Support Storage Access Framework.
- Exclude Gemini keys, tokens, logs, caches, and temporary images.
- Add optional encrypted backup with standard cryptography.

## Phase 12 - Gemini And Scan Security

- Keep Android Keystore for personal use.
- Replace silent key failures with explicit API key states.
- Keep Gemini-to-ML Kit fallback.
- Document that public distribution should use an IBI backend proxy.

## Phase 13 - Smart Classification Rules

- Complete `ClassificationRule`.
- Suggest, do not impose, classifications.
- Let the user save rules after confirming a classification.
- Add a rules management screen.

## Phase 14 - Credit Card Module

- Keep the existing module behind a feature flag unless the user explicitly decides to remove it.
- If retained, isolate it into separate data/domain/ui areas.
- If removed, export existing data first and remove it through a controlled migration.

## Phase 15 - IBI Branding

- Add subtle IBI identity in settings/about, splash/startup, exports, backups, and app metadata.
- Use `Financify - Built by IBI / Isaac Build Ideas`.
- Do not rename `applicationId` without explicit user confirmation.

## Phase 16 - Full Testing

- Add unit tests for money, notifications, debts, dates, classification, and converters.
- Add Room migration tests.
- Add manual QA checklist under `docs/manual-test-checklist.md`.

## Phase 17 - Quality Pass

- Run lint, unit tests, and debug build.
- Review Room indices, recompositions, main-thread work, image memory, coroutine cancellation, and swallowed exceptions.

## Phase 18 - README Refresh

- Update README.md only after all implementation phases are verified.
- Document current verified features, privacy model, setup, Gemini key usage, notification permission, backup flow, architecture, testing, roadmap, and IBI authorship.

## Recommended Blocks

- Block 1: phases 0-4.
- Block 2: phases 5-7.
- Block 3: phases 8-10.
- Block 4: phases 11-15.
- Block 5: phases 16-18.
