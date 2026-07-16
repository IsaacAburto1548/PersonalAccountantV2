# Baseline Audit

Date: 2026-07-16
Branch: `refactor/financial-core-and-ibi-branding`

## Verification

Baseline commands executed:

```bash
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest
```

Result:

- `assembleDebug`: passed.
- `testDebugUnitTest`: passed.

Gradle reported several deprecation warnings related to Android Gradle Plugin options and Jetifier. These are not blocking the financial refactor, but should be handled during the quality phase.

## Current Database

Room database file:

```text
app/src/main/java/com/example/personalaccountant/data/AppDatabase.kt
```

Current version:

```text
6
```

Entities currently registered:

- `Account`
- `Transaction`
- `FixedTransactionRule`
- `MonthlyPaymentInstance`
- `CreditCardCharge`
- `CapturedTransaction`
- `Person`
- `DebtTransaction`
- `ClassificationRule`

Current migrations:

- `MIGRATION_3_4`
- `MIGRATION_4_5`
- `MIGRATION_5_6`

Current risks:

- `exportSchema = false`
- `fallbackToDestructiveMigration()` is enabled.
- Several persisted money fields use `REAL`/`Double`.

## High-Risk Money Fields

Persisted financial fields currently using `Double`:

- `Account.currentBalance`
- `Transaction.amount`
- `Transaction.creditCardPaymentAmount`
- `FixedTransactionRule.baseAmount`
- `MonthlyPaymentInstance.amount`
- `CreditCardCharge.amount`
- `CreditCardCharge.paidAmount`
- `CapturedTransaction.extractedAmount`
- `Person.balance`
- `DebtTransaction.amount`

Other app layers also use `Double` heavily in ViewModels, UI state, formatters, scanner output, charts, and the amortization simulator.

## Balance Risks

Person balances are stored in `Person.balance` while debt history is also stored in `DebtTransaction`. This creates two sources of truth.

Account balances appear to be stored and manually updated through repository operations. If this remains the design, every mutation must be transactional and reversible. Otherwise, account balances should be derived from transaction history.

## Notification Capture Risks

Current service:

```text
app/src/main/java/com/example/personalaccountant/notifications/TransactionNotificationListenerService.kt
```

Observed risks:

- Service owns notification listening, package filtering, parsing, repository construction, and persistence.
- Parser returns `Pair<Double?, String?>` instead of a typed result.
- Notification text, titles, amount, and merchant are logged.
- Package filtering appears broad and should move to exact configurable package allow-listing.

## Date Risks

Fixed payment generation includes rough millisecond math:

```text
rule.dayOfMonth * 86400000L
```

This should move to `java.time` with clear `LocalDate` rules.

## Repository Risks

The central repository is:

```text
app/src/main/java/com/example/personalaccountant/data/repository/FinanceRepository.kt
```

It currently spans accounts, transactions, fixed payments, credit card logic, captured transactions, people, debts, and rules. It should be split by domain before large feature work continues.

## Hidden Or Isolated Modules

Credit card code still exists in entities, DAOs, ViewModels, repository methods, and UI screens, even if removed from the main navigation. It should be preserved behind a feature flag or isolated into its own domain.

## Next Recommended Block

Proceed with Block 1:

1. Add characterization tests around existing financial behavior.
2. Prepare Room schema export and migration testing.
3. Plan the money migration from `Double` to `Long`.
4. Remove destructive migration only after migration coverage exists.
