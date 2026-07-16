package com.example.personalaccountant.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
    version = 8,
    exportSchema = true
)
@TypeConverters(FinancialTypeConverters::class)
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
        val MIGRATION_3_4 = object : Migration(3, 4) {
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
        val MIGRATION_4_5 = object : Migration(4, 5) {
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

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                ensureVersion6AuxiliaryTables(database)
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("PRAGMA foreign_keys=OFF")
                ensureVersion6AuxiliaryTables(database)

                database.execSQL("""
                    CREATE TABLE `accounts_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `currentBalance` INTEGER NOT NULL,
                        `type` TEXT NOT NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `accounts_new` (`id`, `name`, `currentBalance`, `type`)
                    SELECT `id`, `name`, CAST(ROUND(`currentBalance`) AS INTEGER), `type`
                    FROM `accounts`
                """.trimIndent())
                database.execSQL("DROP TABLE `accounts`")
                database.execSQL("ALTER TABLE `accounts_new` RENAME TO `accounts`")

                database.execSQL("""
                    CREATE TABLE `transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `date` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `creditCardPaymentAmount` INTEGER,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `transactions_new` (`id`, `type`, `amount`, `date`, `description`, `category`, `accountId`, `creditCardPaymentAmount`)
                    SELECT `id`, `type`, CAST(ROUND(`amount`) AS INTEGER), `date`, `description`, `category`, `accountId`,
                        CASE WHEN `creditCardPaymentAmount` IS NULL THEN NULL ELSE CAST(ROUND(`creditCardPaymentAmount`) AS INTEGER) END
                    FROM `transactions`
                """.trimIndent())
                database.execSQL("DROP TABLE `transactions`")
                database.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")

                database.execSQL("""
                    CREATE TABLE `fixed_transaction_rules_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `baseAmount` INTEGER NOT NULL,
                        `dayOfMonth` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `lastPaidDate` INTEGER,
                        `isCreditCardCharge` INTEGER NOT NULL,
                        `durationMonths` INTEGER,
                        `startDate` INTEGER NOT NULL,
                        `timesGenerated` INTEGER NOT NULL,
                        `frequencyType` TEXT NOT NULL,
                        `intervalDays` INTEGER,
                        `lastGeneratedDate` INTEGER,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `fixed_transaction_rules_new`
                    SELECT `id`, `type`, CAST(ROUND(`baseAmount`) AS INTEGER), `dayOfMonth`, `description`, `accountId`, `category`,
                        `lastPaidDate`, `isCreditCardCharge`, `durationMonths`, `startDate`, `timesGenerated`, `frequencyType`,
                        `intervalDays`, `lastGeneratedDate`
                    FROM `fixed_transaction_rules`
                """.trimIndent())
                database.execSQL("DROP TABLE `fixed_transaction_rules`")
                database.execSQL("ALTER TABLE `fixed_transaction_rules_new` RENAME TO `fixed_transaction_rules`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_fixed_transaction_rules_accountId` ON `fixed_transaction_rules` (`accountId`)")

                database.execSQL("""
                    CREATE TABLE `monthly_payment_instances_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ruleId` INTEGER NOT NULL,
                        `dueDate` INTEGER NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `transactionId` INTEGER,
                        FOREIGN KEY(`ruleId`) REFERENCES `fixed_transaction_rules`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `monthly_payment_instances_new` (`id`, `ruleId`, `dueDate`, `amount`, `status`, `transactionId`)
                    SELECT `id`, `ruleId`, `dueDate`, CAST(ROUND(`amount`) AS INTEGER), `status`, `transactionId`
                    FROM `monthly_payment_instances`
                """.trimIndent())
                database.execSQL("DROP TABLE `monthly_payment_instances`")
                database.execSQL("ALTER TABLE `monthly_payment_instances_new` RENAME TO `monthly_payment_instances`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_monthly_payment_instances_ruleId` ON `monthly_payment_instances` (`ruleId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_monthly_payment_instances_transactionId` ON `monthly_payment_instances` (`transactionId`)")

                database.execSQL("""
                    CREATE TABLE `credit_card_charges_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `purchaseDate` INTEGER NOT NULL,
                        `billingCycleStart` INTEGER NOT NULL,
                        `billingCycleEnd` INTEGER NOT NULL,
                        `paymentDueDate` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `paidAmount` INTEGER NOT NULL,
                        `createdFromFixedRuleId` INTEGER
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `credit_card_charges_new`
                    SELECT `id`, CAST(ROUND(`amount`) AS INTEGER), `description`, `purchaseDate`, `billingCycleStart`, `billingCycleEnd`,
                        `paymentDueDate`, `status`, CAST(ROUND(`paidAmount`) AS INTEGER), `createdFromFixedRuleId`
                    FROM `credit_card_charges`
                """.trimIndent())
                database.execSQL("DROP TABLE `credit_card_charges`")
                database.execSQL("ALTER TABLE `credit_card_charges_new` RENAME TO `credit_card_charges`")

                database.execSQL("""
                    CREATE TABLE `captured_transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `originalText` TEXT NOT NULL,
                        `extractedAmount` INTEGER,
                        `extractedMerchant` TEXT,
                        `extractedCategory` TEXT,
                        `extractedType` TEXT,
                        `date` INTEGER NOT NULL,
                        `sourcePackage` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `captureFingerprint` TEXT,
                        `isPossibleDuplicate` INTEGER NOT NULL,
                        `classifiedTransactionId` INTEGER,
                        `classifiedDebtTransactionId` INTEGER
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `captured_transactions_new` (`id`, `originalText`, `extractedAmount`, `extractedMerchant`, `extractedCategory`, `extractedType`, `date`, `sourcePackage`, `status`, `captureFingerprint`, `isPossibleDuplicate`, `classifiedTransactionId`, `classifiedDebtTransactionId`)
                    SELECT `id`, `originalText`,
                        CASE WHEN `extractedAmount` IS NULL THEN NULL ELSE CAST(ROUND(`extractedAmount`) AS INTEGER) END,
                        `extractedMerchant`, `extractedCategory`, `extractedType`, `date`, `sourcePackage`, `status`, NULL, 0, NULL, NULL
                    FROM `captured_transactions`
                """.trimIndent())
                database.execSQL("DROP TABLE `captured_transactions`")
                database.execSQL("ALTER TABLE `captured_transactions_new` RENAME TO `captured_transactions`")

                database.execSQL("""
                    CREATE TABLE `persons_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `balance` INTEGER NOT NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `persons_new` (`id`, `name`, `balance`)
                    SELECT `id`, `name`, CAST(ROUND(`balance`) AS INTEGER)
                    FROM `persons`
                """.trimIndent())
                database.execSQL("DROP TABLE `persons`")
                database.execSQL("ALTER TABLE `persons_new` RENAME TO `persons`")

                database.execSQL("""
                    CREATE TABLE `debt_transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `personId` INTEGER NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        FOREIGN KEY(`personId`) REFERENCES `persons`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `debt_transactions_new` (`id`, `personId`, `amount`, `type`, `date`, `description`)
                    SELECT `id`, `personId`, CAST(ROUND(`amount`) AS INTEGER), `type`, `date`, `description`
                    FROM `debt_transactions`
                """.trimIndent())
                database.execSQL("DROP TABLE `debt_transactions`")
                database.execSQL("ALTER TABLE `debt_transactions_new` RENAME TO `debt_transactions`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_transactions_personId` ON `debt_transactions` (`personId`)")

                database.execSQL("PRAGMA foreign_keys=ON")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `transactions` ADD COLUMN `sourceType` TEXT NOT NULL DEFAULT 'MANUAL'")
                database.execSQL("ALTER TABLE `transactions` ADD COLUMN `sourceCapturedTransactionId` INTEGER")
                database.execSQL("ALTER TABLE `transactions` ADD COLUMN `sourceReceiptId` INTEGER")
                database.execSQL("ALTER TABLE `transactions` ADD COLUMN `sourceImportBatchId` INTEGER")
                database.execSQL("ALTER TABLE `transactions` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `transactions` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_sourceCapturedTransactionId` ON `transactions` (`sourceCapturedTransactionId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_sourceImportBatchId` ON `transactions` (`sourceImportBatchId`)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_accountant_database"
                )
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .build()
                INSTANCE = instance
                instance
            }
        }

        private fun ensureVersion6AuxiliaryTables(database: SupportSQLiteDatabase) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `captured_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `originalText` TEXT NOT NULL, `extractedAmount` REAL, `extractedMerchant` TEXT, `date` INTEGER NOT NULL, `sourcePackage` TEXT NOT NULL, `status` TEXT NOT NULL DEFAULT 'PENDING')"
            )
            if (!columnExists(database, "captured_transactions", "extractedCategory")) {
                database.execSQL("ALTER TABLE `captured_transactions` ADD COLUMN `extractedCategory` TEXT")
            }
            if (!columnExists(database, "captured_transactions", "extractedType")) {
                database.execSQL("ALTER TABLE `captured_transactions` ADD COLUMN `extractedType` TEXT")
            }

            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `persons` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `balance` REAL NOT NULL DEFAULT 0)"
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

        private fun columnExists(database: SupportSQLiteDatabase, tableName: String, columnName: String): Boolean {
            database.query("PRAGMA table_info(`$tableName`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex) == columnName) return true
                }
            }
            return false
        }
    }
}
