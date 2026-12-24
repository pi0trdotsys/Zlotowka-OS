package pl.nullpointerstudio.zlotowka.domain

import pl.nullpointerstudio.zlotowka.data.CategoryEntity
import pl.nullpointerstudio.zlotowka.data.ContributionEntity
import pl.nullpointerstudio.zlotowka.data.GoalEntity
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** Szybkie dorzucenia do celu (grosze) — identyczne z quickTopUps w mock.ts. */
val QUICK_TOP_UPS_MINOR = listOf(1_000L, 2_000L, 5_000L)

data class Milestone(val pct: Int, val reward: String, val unlocked: Boolean, val unlockedAt: Long? = null)

data class CutSuggestion(
    val categoryId: String,
    val icon: String,
    val label: String,
    val cutMinor: Long,
    val weeksSaved: Int,
    val hint: String,
)

data class GoalForecast(val eta: String, val rateMinor: Long, val drift: Long)

/** Nagrody za postęp: po polsku i po angielsku. W bazie leży nazwa z chwili dodania celu. */
internal val MILESTONE_REWARD_NAMES = mapOf(
    25 to ("Pierwsza ćwiartka" to "First quarter"),
    50 to ("Półmetek" to "Halfway"),
    75 to ("Ostatnia prosta" to "Home stretch"),
    100 to ("Cel domknięty" to "Goal reached"),
)
val MILESTONE_THRESHOLDS = listOf(25, 50, 75, 100)

/** Cel główny = najniższy priorytet. Uwaga: „ustaw jako główny” schodzi do 0 i poniżej, więc nie filtrujemy po znaku. */
fun mainGoalOf(goals: List<GoalEntity>): GoalEntity? = goals.minByOrNull { it.priority }

/** Procent celu, zawsze w dół: 99,6% to jeszcze nie „Cel domknięty”. */
fun goalPct(goal: GoalEntity): Int {
    if (goal.targetMinor <= 0) return 0
    return (goal.savedMinor * 100 / goal.targetMinor).coerceIn(0L, 100L).toInt()
}

fun milestonesFor(goal: GoalEntity): List<Milestone> {
    val pct = goalPct(goal)
    return MILESTONE_THRESHOLDS.map { p ->
        val (pl, en) = MILESTONE_REWARD_NAMES.getValue(p)
        Milestone(pct = p, reward = tr(pl, en), unlocked = pct >= p)
    }
}

/** Ile miesięcy do celu przy obecnym (lub hipotetycznym) tempie odkładania. */
fun monthsToGoal(goal: GoalEntity, extraMonthlyMinor: Long = 0L): Double {
    val rate = goal.monthlyContribMinor + extraMonthlyMinor
    if (rate <= 0) return Double.POSITIVE_INFINITY
    return max(0.0, (goal.targetMinor - goal.savedMinor).toDouble() / rate)
}

/** Szacowana data osiągnięcia celu, np. "paź 2026". */
fun goalEta(goal: GoalEntity, extraMonthlyMinor: Long = 0L, from: Long = System.currentTimeMillis()): String {
    val months = monthsToGoal(goal, extraMonthlyMinor)
    if (!months.isFinite()) return "—"
    val cal = Calendar.getInstance()
    cal.timeInMillis = from
    cal.add(Calendar.MONTH, ceil(months).toInt())
    return formatMonthYear(cal.timeInMillis)
}

/**
 * Sugestie „co zmniejszyć": kategorie z największym przekroczeniem / udziałem.
 * Cięcie = 100% nadwyżki ponad limit, a gdy w limicie — 15% wydatku (zaokrąglone do pełnych złotych).
 */
fun suggestionsForGoal(
    goal: GoalEntity,
    categories: List<CategoryEntity>,
    spentByCategory: Map<String, Long>,
    limit: Int = 3,
): List<CutSuggestion> {
    if (goal.savedMinor >= goal.targetMinor) return emptyList()
    val baseMonths = monthsToGoal(goal)
    return categories
        .filter { it.monthlyBudgetMinor > 0 }
        .map { c ->
            val spent = spentByCategory[c.id] ?: 0L
            val over = max(0L, spent - c.monthlyBudgetMinor)
            val cutMinor = if (over > 0) roundToNearest100(over) else roundToNearest100((spent * 0.15).toLong())
            // baseMonths i/lub afterCutMonths mogą być Double.POSITIVE_INFINITY, gdy cel nie ma
            // jeszcze ustawionego tempa odkładania (monthlyContribMinor == 0) — Infinity - Infinity
            // daje NaN, a roundToInt() na NaN rzuca wyjątkiem, więc liczymy to bezpiecznie.
            val afterCutMonths = monthsToGoal(goal, cutMinor)
            val weeksSaved = when {
                baseMonths.isFinite() && afterCutMonths.isFinite() ->
                    max(1, ((baseMonths - afterCutMonths) * 4.345).roundToInt())
                !baseMonths.isFinite() && afterCutMonths.isFinite() ->
                    // Cel bez tempa nigdy by się nie domknął — to cięcie samo w sobie daje mu termin.
                    max(1, (afterCutMonths * 4.345).roundToInt())
                else -> 1
            }
            CutSuggestion(
                categoryId = c.id,
                icon = c.emoji,
                label = c.label,
                cutMinor = cutMinor,
                weeksSaved = weeksSaved,
                hint = if (over > 0) tr("przekroczone o ${over.toPln()}", "over by ${over.toPln()}") else tr("−15% miesięcznie", "−15% a month"),
            )
        }
        .filter { it.cutMinor > 0 }
        .sortedByDescending { it.cutMinor }
        .take(limit)
}

private fun roundToNearest100(value: Long): Long = ((value + 50) / 100) * 100

/** Średnie realne tempo z ostatnich `months` miesięcy (grosze/mies.). */
fun actualMonthlyRate(
    contributions: List<ContributionEntity>,
    months: Int = 2,
    now: Long = System.currentTimeMillis(),
): Long {
    val from = calendarAt(now).apply { add(Calendar.MONTH, -months) }.timeInMillis
    return contributions.filter { it.timestamp in (from + 1)..now }.sumOf { it.amountMinor } / months
}

/** Prognoza oparta na realnym tempie wpłat, a nie na deklarowanym. */
fun goalEtaFromHistory(
    goal: GoalEntity,
    contributions: List<ContributionEntity>,
    now: Long = System.currentTimeMillis(),
): GoalForecast {
    val rate = actualMonthlyRate(contributions, now = now)
    val declared = goal.monthlyContribMinor
    val eta = if (rate > 0) goalEta(goal.copy(monthlyContribMinor = rate), from = now) else "—"
    return GoalForecast(eta = eta, rateMinor = rate, drift = rate - declared)
}

data class MonthlyBucket(val label: String, val totalMinor: Long)

/** Miesięczne sumy wpłat — do mini-wykresu w szczegółach celu. */
fun monthlyContribSeries(contributions: List<ContributionEntity>): List<MonthlyBucket> {
    val buckets = linkedMapOf<String, Long>()
    val sorted = contributions.sortedBy { it.timestamp }
    val keyFmt = java.text.SimpleDateFormat("yyyy-MM")
    for (c in sorted) {
        val key = keyFmt.format(java.util.Date(c.timestamp))
        buckets[key] = (buckets[key] ?: 0L) + c.amountMinor
    }
    return buckets.entries.sortedBy { it.key }.map { (key, total) ->
        val date = keyFmt.parse(key) ?: java.util.Date()
        MonthlyBucket(label = formatMonthYear(date.time).substringBefore(" "), totalMinor = total)
    }
}
