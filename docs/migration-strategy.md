# Room Migration Strategy

## Core Rule

Never use destructive migrations for financial data.

Remove any use of:

```kotlin
fallbackToDestructiveMigration()
```

## Schema Export

Enable Room schema export:

```kotlin
@Database(
    entities = [...],
    version = ...,
    exportSchema = true
)
```

Configure schema location:

```kotlin
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

`app/schemas/` should be committed once schema export is enabled.

## Migration Tests

Use `MigrationTestHelper` to test:

- Oldest supported version to latest version.
- Every version to the next version.
- Current version to future version.

Validate that these survive migration:

- Accounts
- Transactions
- Categories
- Fixed payments
- Captured transactions
- Persons
- Debt transactions
- Classification rules
- Import batches, once added

## Type Changes

SQLite column type changes should use controlled table rebuilds:

1. Create a new table.
2. Copy data with explicit conversion.
3. Drop old table.
4. Rename new table.
5. Recreate indices and foreign keys.

For money conversion from REAL to INTEGER, use controlled rounding:

```sql
CAST(ROUND(amount) AS INTEGER)
```

## Documentation

For each migration, document:

- Version number.
- Tables changed.
- Reason.
- Risk.
- Test coverage.
- Manual verification notes.
