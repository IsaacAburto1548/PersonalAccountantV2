# Manual Test Checklist

Use this checklist after installing a debug build on a real Android device.

## Fresh Install

- Install the app cleanly.
- Open Financify.
- Confirm the initial accounts are created only once.
- Confirm settings opens without crashes.
- Confirm IBI branding appears in settings/about.

## Notification Access

- Open Android settings.
- Grant notification access to Financify.
- Trigger a Banco Nacional debit/SMS notification.
- Confirm a pending captured transaction appears.
- Trigger a SINPE received notification.
- Confirm it is suggested as income.
- Trigger a Google Wallet purchase notification.
- Confirm it is suggested as expense.
- Trigger two similar notifications close together.
- Confirm the repeated one is only pending/possible duplicate and does not affect balance before classification.

## Classification

- Classify a pending transaction as expense.
- Confirm the selected account balance changes once.
- Press classify twice quickly if possible.
- Confirm no duplicate final transaction is created.
- Discard a pending transaction.
- Confirm account and person balances do not change.

## Debts

- Create a person.
- Register money lent.
- Register repayment from that person.
- Confirm the balance moves toward zero.
- Classify a pending notification as debt.
- Confirm it disappears from pending and appears in the person's history.

## Receipt Scanner

- Scan a receipt without Gemini API key.
- Confirm ML Kit fallback works.
- Add an invalid Gemini key.
- Confirm the app reports invalid key without crashing.
- Add a valid Gemini key.
- Scan a receipt and review extracted pending transaction.

## Bank Statement Import

- Import a statement image into a selected account.
- Confirm every movement is assigned to that account.
- Confirm balances update only for accepted/imported movements.

## Multi-Account

- Create a second account.
- Switch active account.
- Confirm dashboard, recent transactions, and history filter by selected account.
- Rename an account.
- Delete an account only after confirmation.

## Fixed Payments

- Create a fixed payment for day 31.
- Test in a short month.
- Confirm the due date clamps to the last valid day.

## Backup And Privacy

- Confirm API key is not visible in logs.
- Confirm notification full text is not printed in Logcat.
- Confirm OCR raw text is not printed in Logcat.

## Regression

- Run `assembleDebug`.
- Run `testDebugUnitTest`.
- Review warnings, but do not block release unless they affect behavior or data integrity.
