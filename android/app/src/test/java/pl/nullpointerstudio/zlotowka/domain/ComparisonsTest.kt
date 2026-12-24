package pl.nullpointerstudio.zlotowka.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.nullpointerstudio.zlotowka.WarsawTimeZoneRule
import pl.nullpointerstudio.zlotowka.at
import pl.nullpointerstudio.zlotowka.category
import pl.nullpointerstudio.zlotowka.tx

class ComparisonsTest {
    @get:Rule val zone = WarsawTimeZoneRule()

    @Test fun `week runs from Monday to Sunday`() {
        val now = at("2026-12-23T12:00") // środa
        val txs = listOf(
            tx("2026-12-20T23:59", -100), // niedziela, poprzedni tydzień
            tx("2026-12-21T00:00", -200),
            tx("2026-12-27T23:59", -400),
            tx("2026-12-28T00:00", -800), // następny tydzień
        )
        val c = weekOverWeek(txs, now)
        assertEquals(600L, c.currentExpenseMinor)
        assertEquals(100L, c.previousExpenseMinor)
        assertEquals(500, c.deltaExpensePct)
    }

    // 25.10.2026 cofamy zegarki: niedziela ma 25 godzin.
    @Test fun `late Sunday expense counts on the day clocks go back`() {
        val txs = listOf(tx("2026-10-25T23:30", -5_000))
        val now = at("2026-10-25T23:45")
        assertEquals(5_000L, weeklySpendSeries(txs, now)[6].totalMinor)
        assertEquals(5_000L, weeklyFlowSeries(txs, now)[6].expenseMinor)
        assertEquals(5_000L, weekOverWeek(txs, now).currentExpenseMinor)
        assertTrue(hasLoggedToday(txs, now))
    }

    @Test fun `after clocks go back the previous week still includes late Sunday`() {
        val txs = listOf(tx("2026-10-19T00:10", -300), tx("2026-10-18T23:30", -7_000))
        val c = weekOverWeek(txs, at("2026-10-27T12:00"))
        assertEquals(300L, c.previousExpenseMinor)
    }

    // 29.03.2026 przesuwamy zegarki do przodu: niedziela ma 23 godziny.
    @Test fun `Monday just after midnight is not counted in the short week`() {
        val txs = listOf(tx("2026-03-30T00:20", -900))
        val now = at("2026-03-29T12:00")
        assertEquals(0L, weekOverWeek(txs, now).currentExpenseMinor)
        assertEquals(0L, weeklySpendSeries(txs, now)[6].totalMinor)
        assertFalse(hasLoggedToday(txs, now))
        assertNull(repeatedExpenseAlert(List(3) { tx("2026-03-30T00:20", -900) }, "transport", now))
    }

    @Test fun `days after a clock change are marked and counted correctly`() {
        val now = at("2026-10-26T09:00")
        val series = weeklySpendSeries(listOf(tx("2026-10-26T00:05", -100)), now)
        assertTrue(series[0].isToday)
        assertEquals(1, series.count { it.isToday })
        assertEquals(100L, series[0].totalMinor)
    }

    @Test fun `month over month crosses the new year`() {
        val txs = listOf(tx("2026-12-31T23:59", -100), tx("2027-01-01T00:00", -300), tx("2027-01-10T10:00", 1_000))
        val c = monthOverMonth(txs, at("2027-01-15T12:00"))
        assertEquals("Styczeń", c.currentLabel)
        assertEquals("Grudzień", c.previousLabel)
        assertEquals(300L, c.currentExpenseMinor)
        assertEquals(100L, c.previousExpenseMinor)
        assertEquals(1_000L, c.currentIncomeMinor)
    }

    @Test fun `no previous spending gives no percentage`() {
        assertNull(monthOverMonth(listOf(tx("2026-12-10T10:00", -100)), at("2026-12-15T12:00")).deltaExpensePct)
    }

    @Test fun `category comparison sorts by size of change and skips categories without a limit`() {
        val txs = listOf(
            tx("2026-11-10T10:00", -1_000, "a"), tx("2026-12-10T10:00", -1_100, "a"),
            tx("2026-11-10T10:00", -9_000, "b"), tx("2026-12-10T10:00", -1_000, "b"),
            tx("2026-12-10T10:00", -50_000, "bez_limitu"),
        )
        val result = categoryMonthOverMonth(
            txs, listOf(category("a", 1), category("b", 1), category("bez_limitu")), at("2026-12-15T12:00"),
        )
        assertEquals(listOf("b", "a"), result.map { it.categoryId })
        assertEquals(-8_000L, result[0].deltaMinor)
    }

    @Test fun `month totals count days of a leap February`() {
        val t = currentMonthTotals(emptyList(), at("2028-02-10T12:00"))
        assertEquals(29, t.daysInMonth)
        assertEquals(10, t.dayOfMonth)
    }

    // Poniedziałki: 100 + 100 jednego dnia. Wtorek: jeden wydatek 150. Droższy jest poniedziałek.
    @Test fun `priciest weekday compares whole days, not single purchases`() {
        val txs = listOf(
            tx("2026-12-21T09:00", -10_000), tx("2026-12-21T18:00", -10_000), tx("2026-12-22T12:00", -15_000),
        )
        val priciest = priciestWeekday(txs)
        assertEquals("Pn", priciest?.dayLabel)
        assertEquals(20_000L, priciest?.averageMinor)
    }

    @Test fun `Monday morning report covers the whole past week`() {
        val txs = listOf(
            tx("2026-12-07T10:00", -10_000), tx("2026-12-13T23:59", -5_000),
            tx("2026-12-14T00:00", -20_000), tx("2026-12-20T23:59", -4_000),
            tx("2026-12-21T08:00", -99_900), // dziś — nie należy jeszcze do raportu
        )
        val c = lastSevenDaysComparison(txs, at("2026-12-21T09:00"))
        assertEquals(24_000L, c.currentExpenseMinor)
        assertEquals(15_000L, c.previousExpenseMinor)
        assertFalse(c.improved)
    }
}
