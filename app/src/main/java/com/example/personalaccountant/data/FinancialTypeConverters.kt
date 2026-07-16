package com.example.personalaccountant.data

import androidx.room.TypeConverter

class FinancialTypeConverters {
    @TypeConverter
    fun transactionTypeToString(value: TransactionType?): String? = value?.name

    @TypeConverter
    fun stringToTransactionType(value: String?): TransactionType? = value?.let(TransactionType::fromStorage)

    @TypeConverter
    fun capturedStatusToString(value: CapturedTransactionStatus?): String? = value?.name

    @TypeConverter
    fun stringToCapturedStatus(value: String?): CapturedTransactionStatus? = value?.let(CapturedTransactionStatus::fromStorage)

    @TypeConverter
    fun debtTypeToString(value: DebtTransactionType?): String? = value?.name

    @TypeConverter
    fun stringToDebtType(value: String?): DebtTransactionType? = value?.let(DebtTransactionType::fromStorage)

    @TypeConverter
    fun fixedStatusToString(value: FixedPaymentStatus?): String? = value?.name

    @TypeConverter
    fun stringToFixedStatus(value: String?): FixedPaymentStatus? = value?.let(FixedPaymentStatus::fromStorage)

    @TypeConverter
    fun creditCardStatusToString(value: CreditCardChargeStatus?): String? = value?.name

    @TypeConverter
    fun stringToCreditCardStatus(value: String?): CreditCardChargeStatus? = value?.let(CreditCardChargeStatus::fromStorage)

    @TypeConverter
    fun accountTypeToString(value: AccountType?): String? = value?.name

    @TypeConverter
    fun stringToAccountType(value: String?): AccountType? = value?.let(AccountType::fromStorage)

    @TypeConverter
    fun transactionSourceTypeToString(value: TransactionSourceType?): String? = value?.name

    @TypeConverter
    fun stringToTransactionSourceType(value: String?): TransactionSourceType? = value?.let(TransactionSourceType::fromStorage)
}
