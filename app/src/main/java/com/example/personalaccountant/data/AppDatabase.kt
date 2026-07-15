package com.example.personalaccountant.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Account::class, 
        Transaction::class, 
        FixedTransactionRule::class, 
        MonthlyPaymentInstance::class,
        CreditCardCharge::class,
        CapturedTransaction::class,
        Person::class,
        DebtTransaction::class,
        ClassificationRule::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun fixedTransactionDao(): FixedTransactionDao
    abstract fun creditCardChargeDao(): CreditCardChargeDao
    abstract fun capturedTransactionDao(): CapturedTransactionDao
    abstract fun personDao(): PersonDao
    abstract fun debtTransactionDao(): DebtTransactionDao
    abstract fun classificationRuleDao(): ClassificationRuleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        // Migration from version 3 to 4: Add frequency fields
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add new columns to fixed_transaction_rules table
                database.execSQL(
                    "ALTER TABLE fixed_transaction_rules ADD COLUMN frequencyType TEXT NOT NULL DEFAULT 'MONTHLY'"
                )
                database.execSQL(
                    "ALTER TABLE fixed_transaction_rules ADD COLUMN intervalDays INTEGER"
                )
                database.execSQL(
                    "ALTER TABLE fixed_transaction_rules ADD COLUMN lastGeneratedDate INTEGER"
                )
            }
        }

        // Migration from version 4 to 5: Add CapturedTransaction, Person, DebtTransaction, ClassificationRule
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `captured_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `originalText` TEXT NOT NULL, `extractedAmount` REAL, `extractedMerchant` TEXT, `date` INTEGER NOT NULL, `sourcePackage` TEXT NOT NULL, `status` TEXT NOT NULL)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `persons` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `balance` REAL NOT NULL)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `debt_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `personId` INTEGER NOT NULL, `amount` REAL NOT NULL, `type` TEXT NOT NULL, `date` INTEGER NOT NULL, `description` TEXT NOT NULL, FOREIGN KEY(`personId`) REFERENCES `persons`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_debt_transactions_personId` ON `debt_transactions` (`personId`)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `classification_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `keyword` TEXT NOT NULL, `suggestedPersonId` INTEGER, `suggestedCategory` TEXT, `suggestedTransactionType` TEXT)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE captured_transactions ADD COLUMN extractedCategory TEXT"
                )
                database.execSQL(
                    "ALTER TABLE captured_transactions ADD COLUMN extractedType TEXT"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_accountant_database"
                )
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .fallbackToDestructiveMigration() // Only if migration fails
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
