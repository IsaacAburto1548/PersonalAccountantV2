# AGENTS.md

## Project

This repository contains Financify, an Android personal finance application developed under the IBI - Isaac Build Ideas identity.

## Primary Goals

- Preserve financial data integrity.
- Never silently delete user data.
- Prefer explicit, testable financial calculations.
- Keep the application offline-first.
- Maintain backward-compatible Room migrations.
- Do not update README.md until the implementation plan is fully completed and verified.

## Files And Directories To Avoid Scanning Unless Required

Do not inspect or repeatedly analyze generated or irrelevant content:

- .git/
- .gradle/
- .idea/
- **/build/
- captures/
- .externalNativeBuild/
- .cxx/
- *.apk
- *.aab
- *.iml
- *.log
- local.properties
- backups/
- exports/
- tmp/
- temp/
- generated source directories
- binary assets unless the task explicitly concerns them
- README.md during implementation, because it is currently outdated

Do not read large generated XML, JSON, schema, cache, report, dependency, or build files unless needed for a specific migration or build failure.

## Repository Rules

- Work in small, reviewable phases.
- Do not modify unrelated features.
- Before each phase, inspect only the files relevant to that phase.
- After each phase, run compilation and relevant tests.
- Do not use fallbackToDestructiveMigration.
- Never expose API keys, notification contents, account numbers, or personal financial information in logs.
- Do not add production dependencies without explaining why.
- Prefer existing project libraries where possible.
- Preserve offline-first behavior.
- Keep UI text in Spanish unless it is an internal technical identifier.
- Use Costa Rican colones as the primary currency, while allowing future multi-currency support.

## Required Verification

After code changes, run:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

When Room migrations change, also run migration tests. When Compose UI changes, verify previews or instrumentation tests where practical.

## Financial Integrity Rules

- Do not represent money with Float or Double.
- Use integer minor units or whole colones for persisted money.
- A balance must have a single source of truth.
- Financial writes involving multiple tables must use Room transactions.
- Editing or deleting a financial movement must correctly reverse its previous effect.
- Classification of a captured transaction must be atomic and idempotent.
- Imported or captured transactions must never modify balances before user confirmation.

## Architecture Rules

Prefer:

- Repository interfaces.
- Focused repositories by domain.
- Use cases for business operations.
- Hilt dependency injection.
- Room DAO queries for atomic balance adjustments.
- java.time for date calculations.
- Enums with Room TypeConverters instead of unrestricted strings.
- Pure Kotlin parsers that can be unit tested without Android.

## Branding

Use the product name:

- Financify

Use the studio signature:

- IBI
- Isaac Build Ideas

Do not overuse IBI branding. It should appear subtly in:

- About screen.
- Settings footer.
- Splash or startup screen.
- Exported reports.
- Application metadata.
- README after all implementation phases are complete.

Suggested signature:

```text
Financify - Built by IBI / Isaac Build Ideas
```

## README

Do not edit README.md until every implementation phase has been completed, compiled, tested, and reviewed.
