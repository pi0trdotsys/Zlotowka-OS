package pl.nullpointerstudio.zlotowka.domain

import java.util.Calendar
import kotlin.math.roundToInt
import pl.nullpointerstudio.zlotowka.data.CategoryEntity
import pl.nullpointerstudio.zlotowka.data.TransactionEntity

/**
 * Rozbudowany system porównań: tydzień/tydzień, miesiąc/miesiąc, kategoria/kategoria
 * i analiza "najdroższego dnia tygodnia". Wszystko liczone z realnych transakcji,
 * bez trzymania zdenormalizowanych sum.
 */

internal fun calendarAt(epochMillis: Long): Calendar =
    Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        timeInMillis = epochMillis
    }

internal fun startOfDay(cal: Calendar): Calendar = (cal.clone() as Calendar).apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}

internal fun startOfWeek(epochMillis: Long): Long {
    val cal = startOfDay(calendarAt(epochMillis))
    // cofnij do poniedziałku
    val dow = cal.get(Calendar.DAY_OF_WEEK) // SUNDAY=1..SATURDAY=7
    val daysSinceMonday = ((dow - Calendar.MONDAY) + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
    return cal.timeInMillis
}

/**
 * Początek dnia oddalonego o [days] dni kalendarzowych. Nie dodajemy 24 h, bo w dniu zmiany czasu
 * doba ma 23 albo 25 godzin i wpisy z końca niedzieli wypadałyby z tygodnia.
 */
internal fun plusDays(dayStartMillis: Long, days: Int): Long =
    calendarAt(dayStartMillis).apply { add(Calendar.DAY_OF_YEAR, days) }.timeInMillis

internal fun startOfMonth(epochMillis: Long): Long {
    val cal = startOfDay(calendarAt(epochMillis))
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return cal.timeInMillis
}

data class PeriodComparison(
    val currentLabel: String,
    val previousLabel: String,
    val currentExpenseMinor: Long,
    val previousExpenseMinor: Long,
    val currentIncomeMinor: Long,
    val previousIncomeMinor: Long,
) {
    val deltaExpenseMinor: Long get() = currentExpenseMinor - previousExpenseMinor
    val deltaExpensePct: Int? get() = if (previousExpenseMinor == 0L) null else
        ((deltaExpenseMinor.toDouble() / previousExpenseMinor) * 100).roundToInt()
    val improved: Boolean get() = deltaExpenseMinor <= 0
}

internal fun sumExpense(txs: List<TransactionEntity>, from: Long, to: Long): Long =
    txs.filter { it.timestamp in from until to && it.amountMinor < 0 }.sumOf { -it.amountMinor }

internal fun sumIncome(txs: List<TransactionEntity>, from: Long, to: Long): Long =
    txs.filter { it.timestamp in from until to && it.amountMinor > 0 }.sumOf { it.amountMinor }

fun weekOverWeek(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): PeriodComparison {
    val curStart = startOfWeek(now)
    val prevStart = plusDays(curStart, -7)
    val curEnd = plusDays(curStart, 7)
    return PeriodComparison(
        currentLabel = tr("Ten tydzień", "This week"),
        previousLabel = tr("Poprzedni tydzień", "Last week"),
        currentExpenseMinor = sumExpense(transactions, curStart, curEnd),
        previousExpenseMinor = sumExpense(transactions, prevStart, curStart),
        currentIncomeMinor = sumIncome(transactions, curStart, curEnd),
        previousIncomeMinor = sumIncome(transactions, prevStart, curStart),
    )
}

/**
 * Ostatnie 7 pełnych dni (bez dzisiejszego) kontra 7 dni przed nimi — do raportu tygodnia. Raport
 * przychodzi domyślnie w poniedziałek rano, więc [weekOverWeek] porównywałby kilka godzin z całym tygodniem.
 */
fun lastSevenDaysComparison(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): PeriodComparison {
    val end = startOfDay(calendarAt(now)).timeInMillis
    val start = plusDays(end, -7)
    val prevStart = plusDays(end, -14)
    return PeriodComparison(
        currentLabel = tr("Ostatnie 7 dni", "Last 7 days"),
        previousLabel = tr("Poprzednie 7 dni", "Previous 7 days"),
        currentExpenseMinor = sumExpense(transactions, start, end),
        previousExpenseMinor = sumExpense(transactions, prevStart, start),
        currentIncomeMinor = sumIncome(transactions, start, end),
        previousIncomeMinor = sumIncome(transactions, prevStart, start),
    )
}

fun monthOverMonth(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): PeriodComparison {
    val curStart = startOfMonth(now)
    val curCal = calendarAt(curStart)
    val prevCal = (curCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
    val nextCal = (curCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
    val prevStart = prevCal.timeInMillis
    val curEnd = nextCal.timeInMillis
    val monthFmt = java.text.SimpleDateFormat("LLLL", AppLanguage.locale)
    return PeriodComparison(
        currentLabel = monthFmt.format(curCal.time).replaceFirstChar { it.uppercase() },
        previousLabel = monthFmt.format(prevCal.time).replaceFirstChar { it.uppercase() },
        currentExpenseMinor = sumExpense(transactions, curStart, curEnd),
        previousExpenseMinor = sumExpense(transactions, prevStart, curStart),
        currentIncomeMinor = sumIncome(transactions, curStart, curEnd),
        previousIncomeMinor = sumIncome(transactions, prevStart, curStart),
    )
}

data class CategoryComparison(
    val categoryId: String,
    val label: String,
    val icon: String,
    val currentMinor: Long,
    val previousMinor: Long,
) {
    val deltaMinor: Long get() = currentMinor - previousMinor
    val deltaPct: Int? get() = if (previousMinor == 0L) null else
        ((deltaMinor.toDouble() / previousMinor) * 100).roundToInt()
}

/** Wydatki wg kategorii: bieżący miesiąc vs poprzedni, posortowane po wielkości zmiany. */
fun categoryMonthOverMonth(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    now: Long = System.currentTimeMillis(),
): List<CategoryComparison> {
    val curStart = startOfMonth(now)
    val curCal = calendarAt(curStart)
    val prevStart = (curCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }.timeInMillis
    val curEnd = (curCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis

    fun expenseByCategory(from: Long, to: Long): Map<String, Long> =
        transactions.asSequence()
            .filter { it.timestamp in from until to && it.amountMinor < 0 }
            .groupBy { it.categoryId }
            .mapValues { (_, v) -> v.sumOf { -it.amountMinor } }

    val current = expenseByCategory(curStart, curEnd)
    val previous = expenseByCategory(prevStart, curStart)

    return categories
        .filter { it.monthlyBudgetMinor > 0 }
        .map { c ->
            CategoryComparison(
                categoryId = c.id,
                label = c.label,
                icon = c.emoji,
                currentMinor = current[c.id] ?: 0L,
                previousMinor = previous[c.id] ?: 0L,
            )
        }
        .sortedByDescending { kotlin.math.abs(it.deltaMinor) }
}

data class DaySpend(val dayLabel: String, val totalMinor: Long, val isToday: Boolean)

private val DAY_LABELS: List<String>
    get() = tr("Pn Wt Śr Cz Pt So Nd", "Mon Tue Wed Thu Fri Sat Sun").split(' ')

/** Wydatki dzień po dniu za ostatnie 7 dni (Pn..Nd wg kalendarza, jak wykres w Pulpicie). */
fun weeklySpendSeries(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): List<DaySpend> {
    val weekStart = startOfWeek(now)
    val todayKey = startOfDay(calendarAt(now)).timeInMillis
    return (0 until 7).map { i ->
        val dayStart = plusDays(weekStart, i)
        val dayEnd = plusDays(weekStart, i + 1)
        DaySpend(
            dayLabel = DAY_LABELS[i],
            totalMinor = sumExpense(transactions, dayStart, dayEnd),
            isToday = dayStart == todayKey,
        )
    }
}

/** Czy dziś zapisano już jakikolwiek wpis (wydatek lub dochód) — do przypomnienia o logowaniu. */
fun hasLoggedToday(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): Boolean {
    val todayStart = startOfDay(calendarAt(now)).timeInMillis
    val todayEnd = plusDays(todayStart, 1)
    return transactions.any { it.timestamp in todayStart until todayEnd }
}

/** Filtr widoku Pulpitu: wszystko / tylko wydatki / tylko dochody. */
enum class TransactionFilter { ALL, EXPENSE, INCOME }

fun TransactionFilter.matches(amountMinor: Long): Boolean = when (this) {
    TransactionFilter.ALL -> true
    TransactionFilter.EXPENSE -> amountMinor < 0
    TransactionFilter.INCOME -> amountMinor > 0
}

data class DayFlow(val dayLabel: String, val expenseMinor: Long, val incomeMinor: Long, val isToday: Boolean)

/** Wydatki I dochody dzień po dniu za ostatnie 7 dni — dwa słupki obok siebie na Pulpicie. */
fun weeklyFlowSeries(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): List<DayFlow> {
    val weekStart = startOfWeek(now)
    val todayKey = startOfDay(calendarAt(now)).timeInMillis
    return (0 until 7).map { i ->
        val dayStart = plusDays(weekStart, i)
        val dayEnd = plusDays(weekStart, i + 1)
        DayFlow(
            dayLabel = DAY_LABELS[i],
            expenseMinor = sumExpense(transactions, dayStart, dayEnd),
            incomeMinor = sumIncome(transactions, dayStart, dayEnd),
            isToday = dayStart == todayKey,
        )
    }
}

data class FlowScales(val incomeMax: Long, val expenseMax: Long)

/**
 * Osobne skale dla wpływów i wydatków — identyczne z flowScales w mock.ts.
 * Jedna wypłata spłaszczyłaby wszystkie wydatki do niewidocznych kresek,
 * dlatego każda połowa osi histogramu ma własne maksimum.
 */
fun flowScales(days: List<DayFlow>): FlowScales = FlowScales(
    incomeMax = (days.maxOfOrNull { it.incomeMinor } ?: 0L).coerceAtLeast(1L),
    expenseMax = (days.maxOfOrNull { it.expenseMinor } ?: 0L).coerceAtLeast(1L),
)

data class WeekFlowTotals(val incomeMinor: Long, val expenseMinor: Long) {
    val balanceMinor: Long get() = incomeMinor - expenseMinor
}

/** Sumy tygodnia — identyczne z weekTotals w mock.ts. */
fun weekFlowTotals(days: List<DayFlow>): WeekFlowTotals = WeekFlowTotals(
    incomeMinor = days.sumOf { it.incomeMinor },
    expenseMinor = days.sumOf { it.expenseMinor },
)

data class WeekdayAverage(val dayLabel: String, val averageMinor: Long)

/**
 * Ile średnio wydajesz w dany dzień tygodnia — który dzień jest "najdroższy". Dzielimy przez liczbę
 * dni z wydatkami, a nie przez liczbę transakcji: dwa zakupy po 100 zł w poniedziałek to dzień za 200 zł.
 */
fun averageSpendByWeekday(transactions: List<TransactionEntity>): List<WeekdayAverage> {
    val totals = LongArray(7)
    val days = Array(7) { HashSet<Long>() }
    for (t in transactions) {
        if (t.amountMinor >= 0) continue
        val cal = calendarAt(t.timestamp)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val idx = ((dow - Calendar.MONDAY) + 7) % 7
        totals[idx] += -t.amountMinor
        days[idx] += startOfDay(cal).timeInMillis
    }
    return (0 until 7).map { i ->
        val avg = if (days[i].isEmpty()) 0L else totals[i] / days[i].size
        WeekdayAverage(DAY_LABELS[i], avg)
    }
}

fun priciestWeekday(transactions: List<TransactionEntity>): WeekdayAverage? =
    averageSpendByWeekday(transactions).filter { it.averageMinor > 0 }.maxByOrNull { it.averageMinor }

/** Wydatki wg kategorii w bieżącym miesiącu kalendarzowym (do puli oszczędzania i sugestii cięć). */
fun currentMonthExpenseByCategory(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): Map<String, Long> {
    val curStart = startOfMonth(now)
    val curEnd = (calendarAt(curStart).clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
    return transactions.asSequence()
        .filter { it.timestamp in curStart until curEnd && it.amountMinor < 0 }
        .groupBy { it.categoryId }
        .mapValues { (_, v) -> v.sumOf { -it.amountMinor } }
}

/** Dochody wg kategorii w bieżącym miesiącu kalendarzowym — do ekranu Kategorie w widoku Dochody. */
fun currentMonthIncomeByCategory(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): Map<String, Long> {
    val curStart = startOfMonth(now)
    val curEnd = (calendarAt(curStart).clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
    return transactions.asSequence()
        .filter { it.timestamp in curStart until curEnd && it.amountMinor > 0 }
        .groupBy { it.categoryId }
        .mapValues { (_, v) -> v.sumOf { it.amountMinor } }
}

data class MonthTotals(val incomeMinor: Long, val expenseMinor: Long, val daysInMonth: Int, val dayOfMonth: Int)

fun currentMonthTotals(transactions: List<TransactionEntity>, now: Long = System.currentTimeMillis()): MonthTotals {
    val curStart = startOfMonth(now)
    val cal = calendarAt(curStart)
    val curEnd = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
    val dayOfMonth = calendarAt(now).get(Calendar.DAY_OF_MONTH)
    val daysInMonth = (cal.clone() as Calendar).getActualMaximum(Calendar.DAY_OF_MONTH)
    return MonthTotals(
        incomeMinor = sumIncome(transactions, curStart, curEnd),
        expenseMinor = sumExpense(transactions, curStart, curEnd),
        daysInMonth = daysInMonth,
        dayOfMonth = dayOfMonth,
    )
}
