# Financial Rules

These rules protect the app from silent money errors.

## Money

- Do not persist money as `Float` or `Double`.
- Store CRC amounts as `Long`.
- Define `1L = 1 Costa Rican colon`.
- If future currencies need cents, use minor units with an explicit currency code.
- Format and parse money through shared utilities only.

## Balances

- Every balance needs one source of truth.
- Person balances should be derived from debt history.
- Account balances should either be derived from transaction history or stored with strict transactional updates and reconciliation.
- Imported or captured transactions must not affect balances before user confirmation.

## Atomicity

The following operations must run inside Room transactions:

- Add transaction with account balance impact.
- Edit transaction.
- Delete transaction.
- Classify captured transaction.
- Register debt movement.
- Edit debt movement.
- Delete debt movement.
- Import or restore backup.

## Editing

Editing a movement must:

1. Load the previous movement.
2. Reverse its previous financial effect.
3. Apply the new financial effect.
4. Save the updated movement.
5. Update linked records.

## Deleting

Deleting a movement must reverse its financial effect, preserve auditability where practical, and never leave related balances stale.

## Integrity Check

Add a manual action in settings:

```text
Verificar integridad financiera
```

It should compare expected balances from history against displayed/stored balances and report differences.
