package pl.nullpointerstudio.zlotowka.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import pl.nullpointerstudio.zlotowka.domain.mainGoalOf

/** Repozytorium na prawdziwej bazie Room w pamięci. */
@RunWith(RobolectricTestRunner::class)
class BudgetRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: BudgetRepository

    @Before fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repo = BudgetRepository(db, SettingsRepository(context))
    }

    @After fun close() = db.close()

    private suspend fun goal(id: String) = repo.goals.first().first { it.id == id }
    private suspend fun category(id: String) = repo.categories.first().first { it.id == id }
    private suspend fun newGoal(target: Long = 100_000, main: Boolean = true) = repo.addGoal("Cel", target, 0L, 10_000, main)

    @Test fun `parallel top-ups are all counted`() = runBlocking {
        val id = newGoal()
        List(40) { async(Dispatchers.Default) { repo.addContribution(id, 1_000, ContributionSource.MANUAL) } }.awaitAll()
        assertEquals(40_000L, goal(id).savedMinor)
        assertEquals(40_000L, repo.contributionsForGoal(id).first().sumOf { it.amountMinor })
    }

    @Test fun `milestones unlock once and are reported once`() = runBlocking {
        val id = newGoal()
        assertTrue(repo.addContribution(id, 24_900, ContributionSource.MANUAL).isEmpty())
        assertEquals(listOf(25, 50), repo.addContribution(id, 25_100, ContributionSource.MANUAL).map { it.pct })
        assertTrue(repo.addContribution(id, 100, ContributionSource.MANUAL).isEmpty())
    }

    @Test fun `history always adds up to the saved amount`() = runBlocking {
        val id = newGoal()
        repo.addContribution(id, 5_000, ContributionSource.MANUAL)
        repo.addContribution(id, -8_000, ContributionSource.MANUAL) // wypłata większa niż stan
        assertEquals(0L, goal(id).savedMinor)
        assertEquals(0L, repo.contributionsForGoal(id).first().sumOf { it.amountMinor })
    }

    @Test fun `removed default category does not come back after restart`() = runBlocking {
        repo.seedIfNeeded()
        repo.deleteCategory("gry")
        repo.seedIfNeeded()
        assertFalse(repo.categories.first().any { it.id == "gry" })
    }

    @Test fun `seeding keeps the user's own changes`() = runBlocking {
        repo.seedIfNeeded()
        repo.updateCategory(category("jedzenie").copy(label = "Żarcie", monthlyBudgetMinor = 1))
        repo.seedIfNeeded()
        assertEquals("Żarcie", category("jedzenie").label)
    }

    @Test fun `transactions of a removed category move to the matching bin`() = runBlocking {
        repo.seedIfNeeded()
        repo.addTransaction("gra", "gry", -100, PaymentMethod.CARD)
        repo.addTransaction("pensja", "wyplata", 100, PaymentMethod.TRANSFER)
        repo.deleteCategory("gry")
        repo.deleteCategory("wyplata")
        val byTitle = repo.transactions.first().associate { it.title to it.categoryId }
        assertEquals(mapOf("gra" to FALLBACK_CATEGORY_ID, "pensja" to INCOME_FALLBACK_CATEGORY_ID), byTitle)
    }

    @Test fun `applying an overspend cut keeps the limit instead of shrinking it`() = runBlocking {
        repo.seedIfNeeded()
        val id = newGoal()
        repo.addTransaction("koncert", "rozrywka", -70_000, PaymentMethod.CARD) // limit 500 zł, wydane 700 zł
        repo.applyCutSuggestion("rozrywka", 20_000, id)
        assertEquals(50_000L, category("rozrywka").monthlyBudgetMinor)
        assertEquals(30_000L, goal(id).monthlyContribMinor)
    }

    @Test fun `applying a cut within the limit lowers it but never removes it`() = runBlocking {
        repo.seedIfNeeded()
        val id = newGoal()
        repo.addTransaction("kino", "rozrywka", -40_000, PaymentMethod.CARD)
        repo.applyCutSuggestion("rozrywka", 6_000, id)
        assertEquals(44_000L, category("rozrywka").monthlyBudgetMinor)
        repo.applyCutSuggestion("rozrywka", 90_000, id)
        assertTrue(category("rozrywka").monthlyBudgetMinor > 0)
    }

    @Test fun `deleting a goal removes its history`() = runBlocking {
        val id = newGoal()
        repo.addContribution(id, 100, ContributionSource.MANUAL)
        repo.deleteGoal(id)
        assertTrue(repo.contributions.first().isEmpty())
        assertEquals(0, db.milestoneDao().count())
    }

    @Test fun `the first goal is the main goal`() = runBlocking {
        val first = newGoal(main = true)
        val second = newGoal(main = false)
        assertEquals(first, mainGoalOf(repo.goals.first())?.id)
        repo.setMainGoal(second)
        assertEquals(second, mainGoalOf(repo.goals.first())?.id)
    }

    @Test fun `quick expense from the widget always lands in an existing category`() = runBlocking {
        repo.seedIfNeeded()
        repo.deleteCategory("jedzenie")
        repo.addQuickExpense(1_000)
        val tx = repo.transactions.first().single()
        assertEquals(-1_000L, tx.amountMinor)
        assertEquals(FALLBACK_CATEGORY_ID, tx.categoryId)
    }

    @Test fun `setting the remainder aside twice does not count the same money twice`() = runBlocking {
        val id = newGoal(target = 10_000_000)
        repo.setEstimatedIncome(100_000)
        repo.addTransaction("czynsz", "mieszkanie", -30_000, PaymentMethod.CARD)
        List(3) { async(Dispatchers.Default) { repo.setAsideRemainder(id) } }.awaitAll()
        assertEquals(60_000L, goal(id).savedMinor) // 1000 − 100 planu celu − 300 wydane
        assertEquals(0L, repo.motivationSnapshot.first().monthLeftMinor)
    }
}
