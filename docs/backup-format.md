# Backup Format

## Goal

Financify needs a complete backup format that can restore user financial data without exporting secrets.

## JSON Format

Use a versioned JSON envelope:

```json
{
  "formatVersion": 1,
  "application": "Financify",
  "developer": "IBI - Isaac Build Ideas",
  "appVersion": "1.0",
  "exportedAt": "2026-07-16T00:00:00Z",
  "accounts": [],
  "transactions": [],
  "persons": [],
  "debtTransactions": [],
  "fixedPayments": [],
  "categories": [],
  "capturedTransactions": [],
  "classificationRules": [],
  "settings": {}
}
```

## Do Not Export

- Gemini API key.
- Android Keystore material.
- Tokens.
- Logs.
- Cache files.
- Temporary OCR images.
- Notification raw text beyond what is explicitly needed for transaction history.

## Export Options

- Complete JSON backup.
- CSV export per account.
- Debt history export.
- Optional encrypted backup.

## Import Flow

1. Select a file through Storage Access Framework.
2. Validate format version.
3. Show a summary.
4. Let the user choose replace, merge, or cancel.
5. Detect likely duplicates.
6. Execute import inside a Room transaction.
7. Show results.

## Optional Encryption

Use standard cryptography only:

- AES-GCM.
- Password-derived key using PBKDF2 or an equivalent approved KDF.
- Random salt.
- Random IV.
- Versioned encrypted payload.

Do not invent custom encryption.
