package pl.nullpointerstudio.zlotowka.data

import androidx.room.withTransaction
import java.util.UUID
import kotlin.math.max
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.domain.Milestone
import pl.nullpointerstudio.zlotowka.domain.MotivationSnapshot
import pl.nullpointerstudio.zlotowka.domain.buildMotivationSnapshot
import pl.nullpointerstudio.zlotowka.domain.currentMonthExpenseByCategory
import pl.nullpointerstudio.zlotowka.domain.goalPct
import pl.nullpointerstudio.zlotowka.domain.milestonesFor

/** Kategorie "kosza" — wybrane kategorie usuwa się bezpiecznie, przypisując ich transakcje tutaj. */
const val FALLBACK_CATEGORY_ID = "inne"
const val INCOME_FALLBACK_CATEGORY_ID = "inne_wplywy"
private const val QUICK_CATEGORY_ID = "jedzenie"

/** Kategoria kosza właściwa dla danego rodzaju (wydatek → "Inne", dochód → "Inne wpływy"). */
fun fallbackCategoryFor(kind: CategoryKind): String = when (kind) {
    CategoryKind.EXPENSE -> FALLBACK_CATEGORY_ID
    CategoryKind.INCOME -> INCOME_FALLBACK_CATEGORY_ID
}

/** Jedyne wejście do danych aplikacji — Compose, widget Glance i workery powiadomień korzystają z tego samego repo. */
class BudgetRepository(private val db: AppDatabase, private val settingsRepository: SettingsRepository) {

    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
        .combine(AppLanguage.polish) { all, _ -> all.map(DefaultNames::transaction) }
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
        .combine(AppLanguage.polish) { all, _ -> all.map(DefaultNames::category) }
    val goals: Flow<List<GoalEntity>> = db.goalDao().observeAll()
    val contributions: Flow<List<ContributionEntity>> = db.contributionDao().observeAll()

    val motivationSnapshot: Flow<MotivationSnapshot> =
        combine(categories, transactions, goals, settingsRepository.budgetPlan, contributions) { cats, txs, gls, plan, contribs ->
            buildMotivationSnapshot(cats, txs, gls, plan.estimatedIncomeMinor, contributions = contribs)
        }

    /** Zapisuje szacowane miesięczne zarobki użyte do liczenia dziennego budżetu (patrz ekran Budżet). */
    suspend fun setEstimatedIncome(estimatedIncomeMinor: Long) {
        settingsRepository.setEstimatedIncome(estimatedIncomeMinor)
    }

    fun contributionsForGoal(goalId: String): Flow<List<ContributionEntity>> =
        db.contributionDao().observeForGoal(goalId)

    fun milestonesForGoal(goalId: String): Flow<List<MilestoneEntity>> =
        db.milestoneDao().observeForGoal(goalId)

    /**
     * Aplikacja jest do wpisywania WŁASNYCH danych — zasiewamy wyłącznie domyślną listę kategorii
     * (żeby ekran dodawania wydatku miał z czego wybierać), bez żadnych fikcyjnych transakcji/celów.
     * Uruchamiane przy KAŻDYM starcie: domyślne kategorie dodane w nowszej wersji aplikacji są
     * uzupełniane po id, istniejące — w tym zmienione przez użytkownika — nigdy nie są nadpisywane,
     * a usunięte przez użytkownika nie wracają (pamiętamy, co już raz zasialiśmy).
     */
    suspend fun seedIfNeeded() {
        val existingIds = db.categoryDao().observeAll().first().map { it.id }.toHashSet()
        // Pusta baza to nowa instalacja albo przywrócenie samych ustawień z kopii — zasiewamy wszystko od nowa.
        val seededBefore = if (existingIds.isEmpty()) emptySet() else settingsRepository.seededCategoryIds.first()
        val defaults = SeedData.categories()
        val missing = defaults.filter { it.id !in existingIds && it.id !in seededBefore }
        if (missing.isNotEmpty()) {
            db.categoryDao().insertAll(missing)
        }
        settingsRepository.rememberSeededCategories(defaults.map { it.id }.toSet())
    }

    // ---------- Transakcje (wydatki i dochody) ----------

    suspend fun addTransaction(
        title: String,
        categoryId: String,
        amountMinor: Long,
        method: PaymentMethod,
        note: String? = null,
        timestamp: Long = System.currentTimeMillis(),
    ) {
        db.transactionDao().insert(
            TransactionEntity(
                title = title,
                categoryId = categoryId,
                amountMinor = amountMinor,
                timestamp = timestamp,
                method = method,
                note = note,
            ),
        )
    }

    /**
     * Szybki wydatek z widgetu: domyślnie „Jedzenie”, a gdy użytkownik usunął tę kategorię — „Inne”
     * albo pierwsza istniejąca kategoria wydatków, żeby wpis nie zawisł bez kategorii.
     */
    suspend fun addQuickExpense(amountMinor: Long) {
        val expense = categories.first().filter { it.kind == CategoryKind.EXPENSE }
        val category = expense.firstOrNull { it.id == QUICK_CATEGORY_ID }
            ?: expense.firstOrNull { it.id == FALLBACK_CATEGORY_ID }
            ?: expense.firstOrNull()
        addTransaction(DefaultNames.quickExpense, category?.id ?: FALLBACK_CATEGORY_ID, -amountMinor, PaymentMethod.CARD)
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        db.transactionDao().update(transaction)
    }

    suspend fun deleteTransaction(id: String) {
        db.transactionDao().delete(id)
    }

    // ---------- Kategorie ----------

    /** Dodaje nową kategorię zdefiniowaną przez użytkownika; zwraca jej id. */
    suspend fun addCategory(
        label: String,
        emoji: String,
        colorToken: String,
        monthlyBudgetMinor: Long,
        isImpulse: Boolean,
        kind: CategoryKind = CategoryKind.EXPENSE,
    ): String {
        val nextSort = db.categoryDao().maxSortOrder() + 1
        val id = UUID.randomUUID().toString()
        db.categoryDao().insert(
            CategoryEntity(
                id = id,
                label = label,
                emoji = emoji,
                colorToken = colorToken,
                monthlyBudgetMinor = monthlyBudgetMinor,
                sortOrder = nextSort,
                isImpulse = isImpulse,
                kind = kind,
            ),
        )
        return id
    }

    suspend fun updateCategory(category: CategoryEntity) {
        db.categoryDao().update(category)
    }

    /** Usuwa kategorię; jej dotychczasowe transakcje trafiają do kategorii kosza tego samego rodzaju. */
    suspend fun deleteCategory(id: String) = db.withTransaction {
        if (db.categoryDao().count() <= 1) return@withTransaction // zawsze zostaw co najmniej jedną kategorię
        val all = db.categoryDao().observeAll().first()
        val deleted = all.firstOrNull { it.id == id } ?: return@withTransaction
        val fallbackId = fallbackCategoryFor(deleted.kind)
        if (id != fallbackId && all.any { it.id == fallbackId }) {
            db.transactionDao().reassignCategory(id, fallbackId)
        }
        db.categoryDao().delete(id)
    }

    // ---------- Cele ----------

    /** Dodaje nowy cel oszczędnościowy (z zerowym stanem odłożonych środków) i jego kamienie milowe; zwraca id. */
    suspend fun addGoal(
        label: String,
        targetMinor: Long,
        deadline: Long,
        monthlyContribMinor: Long,
        makeMain: Boolean,
    ): String {
        val id = UUID.randomUUID().toString()
        val priority = if (makeMain) {
            db.goalDao().minPriority() - 1
        } else {
            db.goalDao().maxPriority() + 1
        }
        val goal = GoalEntity(
            id = id,
            label = label,
            targetMinor = targetMinor,
            savedMinor = 0L,
            deadline = deadline,
            monthlyContribMinor = monthlyContribMinor,
            priority = priority,
        )
        db.goalDao().insert(goal)
        db.milestoneDao().insertAll(
            milestonesFor(goal).map { m ->
                MilestoneEntity(goalId = id, pct = m.pct, reward = m.reward, unlockedAt = null)
            },
        )
        return id
    }

    /** Aktualizuje dane celu (etykieta/kwota/termin/tempo) — nie rusza odłożonej kwoty ani priorytetu. */
    suspend fun updateGoal(
        goalId: String,
        label: String,
        targetMinor: Long,
        deadline: Long,
        monthlyContribMinor: Long,
    ) {
        val goal = db.goalDao().observeAll().first().firstOrNull { it.id == goalId } ?: return
        db.goalDao().update(
            goal.copy(
                label = label,
                targetMinor = targetMinor,
                deadline = deadline,
                monthlyContribMinor = monthlyContribMinor,
            ),
        )
    }

    suspend fun setMainGoal(goalId: String) {
        val goal = db.goalDao().observeAll().first().firstOrNull { it.id == goalId } ?: return
        val newPriority = db.goalDao().minPriority() - 1
        db.goalDao().update(goal.copy(priority = newPriority))
    }

    suspend fun deleteGoal(id: String) = db.withTransaction {
        db.contributionDao().deleteForGoal(id)
        db.milestoneDao().deleteForGoal(id)
        db.goalDao().delete(id)
    }

    /**
     * Dodaje wpłatę/wypłatę do celu i odblokowuje ewentualne nowe kamienie milowe. W jednej
     * transakcji, bo szybkie stuknięcia w „+10 zł” nadpisywały sobie nawzajem stan celu.
     * Wypłata jest przycinana do tego, co odłożono — historia zawsze sumuje się do stanu.
     */
    suspend fun addContribution(
        goalId: String,
        amountMinor: Long,
        source: ContributionSource,
        note: String? = null,
    ): List<Milestone> = db.withTransaction {
        val goal = db.goalDao().observeAll().first().firstOrNull { it.id == goalId } ?: return@withTransaction emptyList()
        val applied = max(amountMinor, -goal.savedMinor)
        if (applied == 0L) return@withTransaction emptyList()
        db.contributionDao().insert(
            ContributionEntity(goalId = goalId, amountMinor = applied, timestamp = System.currentTimeMillis(), source = source, note = note),
        )
        val updated = goal.copy(savedMinor = goal.savedMinor + applied)
        db.goalDao().update(updated)
        unlockMilestones(updated)
    }

    private val remainderLock = Mutex()

    /**
     * „Odłóż resztę”: przelewa na cel cały wolny budżet miesiąca. Kwotę liczymy tutaj, a nie na
     * ekranie, żeby podwójne stuknięcie nie odłożyło tych samych pieniędzy drugi raz.
     */
    suspend fun setAsideRemainder(goalId: String): List<Milestone> = remainderLock.withLock {
        addContribution(goalId, motivationSnapshot.first().monthLeftMinor, ContributionSource.REMAINDER)
    }

    private suspend fun unlockMilestones(goal: GoalEntity): List<Milestone> {
        val pct = goalPct(goal)
        val existing = db.milestoneDao().observeForGoal(goal.id).first()
        val newlyUnlocked = mutableListOf<Milestone>()
        val now = System.currentTimeMillis()
        for (e in existing) {
            if (e.unlockedAt == null && pct >= e.pct) {
                db.milestoneDao().update(e.copy(unlockedAt = now))
                newlyUnlocked += Milestone(e.pct, DefaultNames.reward(e.reward), unlocked = true, unlockedAt = now)
            }
        }
        return newlyUnlocked
    }

    /**
     * Akcja "Zastosuj" z sugestii cięć: podnosi tempo odkładania celu o kwotę cięcia, a limit kategorii
     * obniża tylko wtedy, gdy mieścisz się w limicie. Przy przekroczeniu cięcie to powrót do limitu —
     * obniżanie go o tyle samo powiększało przekroczenie i każda następna sugestia była dwa razy większa.
     * Limit nigdy nie spada do zera, bo 0 oznacza „bez limitu” i kategoria znikałaby z budżetu.
     */
    suspend fun applyCutSuggestion(categoryId: String, cutMinor: Long, goalId: String) = db.withTransaction {
        val category = db.categoryDao().observeAll().first().firstOrNull { it.id == categoryId } ?: return@withTransaction
        val goal = db.goalDao().observeAll().first().firstOrNull { it.id == goalId } ?: return@withTransaction
        val spent = currentMonthExpenseByCategory(db.transactionDao().observeAll().first())[categoryId] ?: 0L
        if (spent <= category.monthlyBudgetMinor) {
            val limit = max(MIN_LIMIT_MINOR, category.monthlyBudgetMinor - cutMinor)
            db.categoryDao().update(category.copy(monthlyBudgetMinor = limit))
        }
        db.goalDao().update(goal.copy(monthlyContribMinor = goal.monthlyContribMinor + cutMinor))
    }

    private companion object {
        /** Najniższy limit po cięciu: 1 zł. */
        const val MIN_LIMIT_MINOR = 100L
    }
}
