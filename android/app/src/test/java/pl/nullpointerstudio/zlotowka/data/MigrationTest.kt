package pl.nullpointerstudio.zlotowka.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Baza z wersji 1 (przed podziałem kategorii na wydatki i dochody) otwarta obecną aplikacją. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    @Test fun `version 1 data survives the upgrade`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.getDatabasePath("zlotowka.db").apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            V1_TABLES.forEach(db::execSQL)
            db.execSQL("INSERT INTO categories VALUES ('jedzenie', 'Jedzenie', '🥦', 'lime', 120000, 0, 1)")
            db.execSQL("INSERT INTO transactions VALUES ('t1', 'Żabka', 'jedzenie', -1490, 1, 'BLIK', NULL)")
            db.version = 1
        }

        val upgraded = AppDatabase.get(context) // Room sprawdza przy otwarciu zgodność wszystkich tabel
        val category = upgraded.categoryDao().observeAll().first().single()
        assertEquals(CategoryKind.EXPENSE, category.kind)
        assertEquals(120_000L, category.monthlyBudgetMinor)
        assertEquals(PaymentMethod.BLIK, upgraded.transactionDao().observeAll().first().single().method)
        upgraded.close()
    }

    private companion object {
        val V1_TABLES = listOf(
            "CREATE TABLE transactions (id TEXT NOT NULL, title TEXT NOT NULL, categoryId TEXT NOT NULL, amountMinor INTEGER NOT NULL, timestamp INTEGER NOT NULL, method TEXT NOT NULL, note TEXT, PRIMARY KEY(id))",
            "CREATE TABLE categories (id TEXT NOT NULL, label TEXT NOT NULL, emoji TEXT NOT NULL, colorToken TEXT NOT NULL, monthlyBudgetMinor INTEGER NOT NULL, sortOrder INTEGER NOT NULL, isImpulse INTEGER NOT NULL, PRIMARY KEY(id))",
            "CREATE TABLE goals (id TEXT NOT NULL, label TEXT NOT NULL, targetMinor INTEGER NOT NULL, savedMinor INTEGER NOT NULL, deadline INTEGER NOT NULL, monthlyContribMinor INTEGER NOT NULL, priority INTEGER NOT NULL, PRIMARY KEY(id))",
            "CREATE TABLE goal_milestones (goalId TEXT NOT NULL, pct INTEGER NOT NULL, reward TEXT NOT NULL, unlockedAt INTEGER, PRIMARY KEY(goalId, pct))",
            "CREATE TABLE goal_contributions (id TEXT NOT NULL, goalId TEXT NOT NULL, amountMinor INTEGER NOT NULL, timestamp INTEGER NOT NULL, source TEXT NOT NULL, note TEXT, PRIMARY KEY(id))",
        )
    }
}
