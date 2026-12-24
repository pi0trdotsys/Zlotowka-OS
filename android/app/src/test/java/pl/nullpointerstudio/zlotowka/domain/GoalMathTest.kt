package pl.nullpointerstudio.zlotowka.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.nullpointerstudio.zlotowka.WarsawTimeZoneRule
import pl.nullpointerstudio.zlotowka.at
import pl.nullpointerstudio.zlotowka.category
import pl.nullpointerstudio.zlotowka.contribution
import pl.nullpointerstudio.zlotowka.goal

class GoalMathTest {
    @get:Rule val zone = WarsawTimeZoneRule()

    @Test fun `goal is complete only when the whole amount is saved`() {
        assertEquals(99, goalPct(goal(100_000, 99_600)))
        assertFalse(milestonesFor(goal(100_000, 99_600)).last().unlocked)
        assertEquals(100, goalPct(goal(100_000, 100_000)))
        assertTrue(milestonesFor(goal(100_000, 100_000)).last().unlocked)
    }

    @Test fun `milestone does not unlock before its threshold`() {
        assertFalse(milestonesFor(goal(100_000, 24_600)).first().unlocked)
        assertTrue(milestonesFor(goal(100_000, 25_000)).first().unlocked)
    }

    @Test fun `percentage is safe at the edges`() {
        assertEquals(0, goalPct(goal(0, 500)))
        assertEquals(100, goalPct(goal(1_000, 5_000)))
        assertEquals(29, goalPct(goal(100, 29))) // 0.29 * 100 = 28.999… na Double
    }

    @Test fun `eta rounds up to a full month`() {
        val from = at("2026-12-24T12:00")
        assertEquals("sty 2027", goalEta(goal(1_000, 0, 1_000), from = from))
        assertEquals("lut 2027", goalEta(goal(1_001, 0, 1_000), from = from))
        assertEquals("gru 2026", goalEta(goal(1_000, 1_000, 1_000), from = from))
        assertEquals("—", goalEta(goal(1_000, 0, 0), from = from))
    }

    @Test fun `real pace looks only at recent months`() {
        // Rok regularnych wpłat po 100 zł to tempo 100 zł/mies., a nie 600.
        val year = (1..12).map { contribution("2026-%02d-10T10:00".format(it), 10_000) }
        assertEquals(10_000L, actualMonthlyRate(year, now = at("2026-12-24T12:00")))
        assertEquals(10_000L, actualMonthlyRate(year, now = at("2026-12-10T10:00")))
        assertEquals(0L, actualMonthlyRate(year, now = at("2027-06-01T12:00")))
    }

    @Test fun `no contributions give no pace`() {
        assertEquals(0L, actualMonthlyRate(emptyList()))
        assertEquals("—", goalEtaFromHistory(goal(1_000, 0, 500), emptyList()).eta)
        assertEquals(-500L, goalEtaFromHistory(goal(1_000, 0, 500), emptyList()).drift)
    }

    @Test fun `suggestion cuts the overspend, or 15 percent within the limit`() {
        val s = suggestionsForGoal(
            goal(500_000, 0, 10_000),
            listOf(category("ponad", 50_000), category("w_limicie", 100_000)),
            mapOf("ponad" to 61_200L, "w_limicie" to 80_000L),
        )
        assertEquals(listOf("w_limicie" to 12_000L, "ponad" to 11_200L), s.map { it.categoryId to it.cutMinor })
    }

    @Test fun `category without spending is not suggested`() {
        assertTrue(suggestionsForGoal(goal(1_000, 0, 10), listOf(category("a", 5_000)), emptyMap()).isEmpty())
    }

    @Test fun `finished goal needs no cuts`() {
        val s = suggestionsForGoal(goal(1_000, 1_000, 10), listOf(category("a", 5_000)), mapOf("a" to 4_000L))
        assertTrue(s.isEmpty())
    }

    @Test fun `contributions are grouped by month across the year`() {
        val s = monthlyContribSeries(
            listOf(contribution("2027-01-02T10:00", 300), contribution("2026-12-30T10:00", 100), contribution("2026-12-01T10:00", -50)),
        )
        assertEquals(listOf("gru" to 50L, "sty" to 300L), s.map { it.label to it.totalMinor })
    }
}
