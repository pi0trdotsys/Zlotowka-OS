package pl.nullpointerstudio.zlotowka.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import pl.nullpointerstudio.zlotowka.WarsawTimeZoneRule

class MoneyTest {
    @get:Rule val zone = WarsawTimeZoneRule()

    private fun String.plainSpaces() = replace(Regex("[\\u00A0\\u202F]"), " ")

    @Test fun `formats groszy as zloty`() {
        assertEquals("0,00 zł", 0L.toPln().plainSpaces())
        assertEquals("0,05 zł", 5L.toPln().plainSpaces())
        assertEquals("12 345,67 zł", 1_234_567L.toPln().plainSpaces())
        assertEquals("− 1,00 zł", (-100L).toPln(withSign = true).plainSpaces())
        assertEquals("+ 1,00 zł", 100L.toPln(withSign = true).plainSpaces())
    }

    @Test fun `short format switches to thousands`() {
        assertEquals("42,10", 4_210L.toPlnShort())
        assertEquals("999,99", 99_999L.toPlnShort())
        assertEquals("1,0 tys.", 100_000L.toPlnShort())
        assertEquals("8,1 tys.", 812_000L.toPlnShort())
    }

    @Test fun `typed amounts are understood the Polish way`() {
        val cases = mapOf(
            "34,90" to 3_490L, "34.90" to 3_490L, "6000" to 600_000L, "6 000" to 600_000L, "6\u00A0000,50" to 600_050L,
            "1.234,50" to 123_450L, "50 zł" to 5_000L, "0,1" to 10L, ",50" to 50L, "5," to 500L, "1,005" to 101L, " 7 " to 700L,
        )
        cases.forEach { (text, minor) -> assertEquals(text, minor, parsePlnToMinor(text)) }
    }

    @Test fun `text that is not an amount is rejected, not saved as something else`() {
        listOf("", " ", ",", "abc", "-50", "1e5", "NaN", "1,2,3", "9999999999999999").forEach { assertNull(it, parsePlnToMinor(it)) }
    }

    @Test fun `edit field round trips every amount`() {
        listOf(0L, 1L, 10L, 99L, 100L, 3_490L, 600_000L, 1_000_000_001L).forEach {
            assertEquals(it, parsePlnToMinor(minorToInput(it)))
            assertEquals(it, parsePlnToMinor(it.toPln()))
        }
        assertEquals("6000", minorToInput(600_000))
        assertEquals("34,90", minorToInput(-3_490))
    }

    @Test fun `dashboard sentence keeps the daily budget apart from the spending pace`() {
        val nbsp = '\u00a0'
        assertEquals("To 50,00${nbsp}zł na dzień.", dailyBudgetText(5_000, null))
        assertEquals(
            "To 50,00${nbsp}zł na dzień. Wydajesz średnio o 12,00${nbsp}zł dziennie mniej niż w poprzednim miesiącu.",
            dailyBudgetText(5_000, -1_200),
        )
    }
}
