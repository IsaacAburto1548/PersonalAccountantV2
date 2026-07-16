package com.example.personalaccountant.data

enum class TransactionType {
    INCOME,
    EXPENSE,
    CREDIT_PAYMENT;

    companion object {
        fun fromStorage(value: String?): TransactionType {
            return entries.firstOrNull { it.name == value } ?: EXPENSE
        }
    }
}

enum class CapturedTransactionStatus {
    PENDING,
    CLASSIFIED,
    DISCARDED;

    companion object {
        fun fromStorage(value: String?): CapturedTransactionStatus {
            return entries.firstOrNull { it.name == value } ?: PENDING
        }
    }
}

enum class DebtTransactionType {
    LENT,
    BORROWED,
    REPAYMENT_FROM,
    REPAYMENT_TO;

    companion object {
        fun fromStorage(value: String?): DebtTransactionType {
            return entries.firstOrNull { it.name == value } ?: LENT
        }
    }
}

enum class FixedPaymentStatus {
    PENDING,
    PAID,
    OVERDUE,
    SKIPPED;

    companion object {
        fun fromStorage(value: String?): FixedPaymentStatus {
            return entries.firstOrNull { it.name == value } ?: PENDING
        }
    }
}

enum class CreditCardChargeStatus {
    PENDING,
    PAID;

    companion object {
        fun fromStorage(value: String?): CreditCardChargeStatus {
            return entries.firstOrNull { it.name == value } ?: PENDING
        }
    }
}

enum class AccountType {
    CASH,
    BANK,
    CARD,
    SAVINGS,
    OTHER;

    companion object {
        fun fromStorage(value: String?): AccountType {
            return entries.firstOrNull { it.name == value } ?: OTHER
        }
    }
}

enum class TransactionSourceType {
    MANUAL,
    NOTIFICATION,
    RECEIPT,
    STATEMENT_IMPORT,
    FIXED_PAYMENT,
    CREDIT_CARD_PAYMENT;

    companion object {
        fun fromStorage(value: String?): TransactionSourceType {
            return entries.firstOrNull { it.name == value } ?: MANUAL
        }
    }
}
