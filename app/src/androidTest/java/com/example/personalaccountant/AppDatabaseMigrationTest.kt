package com.example.personalaccountant

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.personalaccountant.data.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    private val testDatabase = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate7To8_preservesTransactionsAndAddsSourceColumns() {
        helper.createDatabase(testDatabase, 7).apply {
            execSQL(
                """
                INSERT INTO accounts (id, name, currentBalance, type)
                VALUES (1, 'Cuenta prueba', 10000, 'BANK')
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO transactions (id, type, amount, date, description, category, accountId, creditCardPaymentAmount)
                VALUES (1, 'EXPENSE', 2500, 123456789, 'Compra prueba', 'General', 1, NULL)
                """.trimIndent()
            )
            close()
        }

        helper.runMigrationsAndValidate(
            testDatabase,
            8,
            true,
            AppDatabase.MIGRATION_7_8
        ).apply {
            query(
                """
                SELECT amount, sourceType, sourceCapturedTransactionId, sourceReceiptId, sourceImportBatchId, createdAt, updatedAt
                FROM transactions
                WHERE id = 1
                """.trimIndent()
            ).use { cursor ->
                cursor.moveToFirst()
                assertEquals(2500L, cursor.getLong(0))
                assertEquals("MANUAL", cursor.getString(1))
                assertEquals(true, cursor.isNull(2))
                assertEquals(true, cursor.isNull(3))
                assertEquals(true, cursor.isNull(4))
                assertEquals(0L, cursor.getLong(5))
                assertEquals(0L, cursor.getLong(6))
            }
            close()
        }
    }
}
