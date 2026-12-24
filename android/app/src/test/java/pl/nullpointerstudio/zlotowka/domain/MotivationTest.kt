package pl.nullpointerstudio.zlotowka.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import pl.nullpointerstudio.zlotowka.WarsawTimeZoneRule
import pl.nullpointerstudio.zlotowka.at
import pl.nullpointerstudio.zlotowka.category
import pl.nullpointerstudio.zlotowka.goal
import pl.nullpointerstudio.zlotowka.tx

class MotivationTest {
    @get:Rule val zone = WarsawTimeZoneRule()

    private val impulse = listOf(category("gry", isImpulse = true), category("transport"))
    private val lastDay = at("2026-12-31T20:00")

    @Test fun `today's spending is subtracted once`() {
        // Ostatni dzień miesiąca, plan 100 zł, dziś wydane 50 zł → zostaje 50 zł, nie 0.
        val s = buildMotivationSnapshot(impulse, listOf(tx("2026-12-31T10:00", -5_000)), estimatedIncomeMinor = 10_000, now = lastDay)
        assertEquals(5_000L, s.dailyLeftMinor)
        assertEquals(5_000L, s.monthLeftMinor)
    }

    @Test fun `daily budget splits what was left this morning over the remaining days`() {
        val txs = listOf(tx("2026-12-10T10:00", -10_000), tx("2026-12-22T10:00", -1_000))
        val s = buildMotivationSnapshot(impulse, txs, estimatedIncomeMinor = 30_000, now = at("2026-12-22T12:00"))
        assertEquals(2_000L, s.dailyBudgetForRestOfMonthMinor) // (300 − 100) / 10 dni
        assertEquals(1_000L, s.dailyLeftMinor)
    }

    @Test fun `overspent month never goes below zero`() {
        val s = buildMotivationSnapshot(impulse, listOf(tx("2026-12-31T10:00", -50_000)), estimatedIncomeMinor = 10_000, now = lastDay)
        assertEquals(0L, s.monthLeftMinor)
        assertEquals(0L, s.dailyLeftMinor)
    }

    @Test fun `goals reduce the monthly budget`() {
        val s = buildMotivationSnapshot(impulse, emptyList(), listOf(goal(1, monthlyMinor = 4_000)), 10_000, lastDay)
        assertEquals(6_000L, s.monthBudgetMinor)
        assertFalse(buildMotivationSnapshot(impulse, emptyList(), now = lastDay).hasIncomePlan)
    }

    @Test fun `a new user has no streak and no badges`() {
        assertEquals(0, computeStreakDays(emptyList(), setOf("gry"), lastDay))
        assertEquals(1, computeStreakDays(listOf(tx("2026-12-31T10:00", -100)), setOf("gry"), lastDay))
    }

    @Test fun `streak counts days since the last impulse purchase`() {
        val txs = listOf(tx("2026-10-01T10:00", -100), tx("2026-12-28T23:59", -100, "gry"))
        assertEquals(3, computeStreakDays(txs, setOf("gry"), lastDay))
        assertEquals(0, computeStreakDays(txs + tx("2026-12-31T00:01", -1, "gry"), setOf("gry"), lastDay))
    }

    @Test fun `streak survives a clock change and is capped`() {
        val txs = listOf(tx("2026-01-01T10:00", -100), tx("2026-10-24T10:00", -100, "gry"))
        assertEquals(2, computeStreakDays(txs, setOf("gry"), at("2026-10-26T00:30")))
        assertEquals(90, computeStreakDays(listOf(tx("2026-01-01T10:00", -100)), setOf("gry"), lastDay))
    }

    @Test fun `score stays between 0 and 100`() {
        assertEquals(100, savingScore(SavingScoreInputs(1.0, 1.0, 1.0)))
        assertEquals(0, savingScore(SavingScoreInputs(0.0, 0.0, 0.0)))
        assertEquals(0.0, savingsRate(1_000, 5_000), 0.0)
        assertEquals(0.0, savingsRate(0, 100), 0.0)
        assertEquals(0.5, budgetAdherence(listOf(category("a", 100), category("b", 100), category("c")), mapOf("a" to 101L, "b" to 100L)), 0.0)
    }

    @Test fun `badges follow the streak`() {
        assertEquals("Pierwszy Grosz" to 1, nextBadge(2)?.let { it.first.name to it.second })
        assertEquals(4, nextBadge(3)?.second)
        assertNull(nextBadge(30))
        assertEquals(2, unlockedBadges(7).size)
    }
}
