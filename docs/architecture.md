# Architecture Notes

## Target Shape

Financify should move toward a layered Android architecture:

```text
UI (Compose)
  -> ViewModel
  -> Use Case
  -> Repository Interface
  -> Room Repository Implementation
  -> DAO / Database
```

## Principles

- Composables render state and emit user events.
- ViewModels coordinate UI state and call use cases.
- Use cases own business rules and transactional operations.
- Repositories hide persistence details.
- DAOs should expose focused queries and atomic updates.
- Hilt should build dependencies consistently.

## Repository Split

The current financial repository should be split into focused domains:

- `AccountRepository`
- `TransactionRepository`
- `DebtRepository`
- `PersonRepository`
- `CapturedTransactionRepository`
- `FixedPaymentRepository`
- `ClassificationRuleRepository`
- `ReceiptRepository`
- `StatementImportRepository`
- `SettingsRepository`

## Use Cases

Core use cases should include:

- `AddTransactionUseCase`
- `UpdateTransactionUseCase`
- `DeleteTransactionUseCase`
- `ClassifyCapturedTransactionUseCase`
- `DiscardCapturedTransactionUseCase`
- `RegisterDebtTransactionUseCase`
- `DeleteDebtTransactionUseCase`
- `ImportStatementUseCase`
- `AnalyzeReceiptUseCase`
- `ExportBackupUseCase`
- `ImportBackupUseCase`
- `ValidateFinancialIntegrityUseCase`

## Dependency Injection

Prefer Hilt modules for:

- Database
- DAOs
- Repository implementations
- Use cases
- Parsers
- Money formatter/parser
- Date provider
- Backup services

Avoid manual construction of repositories or databases inside Android services.
