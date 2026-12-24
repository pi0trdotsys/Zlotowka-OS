package pl.nullpointerstudio.zlotowka

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import pl.nullpointerstudio.zlotowka.data.DefaultNames
import pl.nullpointerstudio.zlotowka.data.SeedData
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.domain.days
import pl.nullpointerstudio.zlotowka.domain.goalEta
import pl.nullpointerstudio.zlotowka.domain.minorToInput
import pl.nullpointerstudio.zlotowka.domain.parsePlnToMinor
import pl.nullpointerstudio.zlotowka.domain.toPln
import pl.nullpointerstudio.zlotowka.domain.toPlnShort
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Aplikacja mówi po polsku i po angielsku, a zmiana języka nie rusza zapisanych danych. */
class LanguageTest {

    @After
    fun backToPolish() = AppLanguage.setForTest(polish = true)

    @Test
    fun `kwoty po angielsku`() {
        AppLanguage.setForTest(polish = false)
        assertEquals("1,234.50\u00A0zł", 123_450L.toPln())
        assertEquals("− 0.05\u00A0zł", (-5L).toPln(withSign = true))
        assertEquals("1.2k", 123_450L.toPlnShort())
        assertEquals("34.90", minorToInput(3_490))
    }

    @Test
    fun `kwota wpisana po polsku i po angielsku znaczy to samo`() {
        for (polish in listOf(true, false)) {
            AppLanguage.setForTest(polish)
            assertEquals(123_450L, parsePlnToMinor("1.234,50"))
            assertEquals(123_450L, parsePlnToMinor("1,234.50 zł"))
            assertEquals(3_490L, parsePlnToMinor("34,90"))
            assertEquals(3_490L, parsePlnToMinor("34.90"))
            assertEquals(123_450L, parsePlnToMinor(123_450L.toPln()))
            assertNull(parsePlnToMinor("1,2,3"))
        }
        assertEquals("tysiące po angielsku", 600_000L, parsePlnToMinor("6,000"))
    }

    @Test
    fun `odmiana dni`() {
        assertEquals(listOf("1 dzień", "2 dni", "5 dni"), listOf(1, 2, 5).map(::days))
        AppLanguage.setForTest(polish = false)
        assertEquals(listOf("0 days", "1 day", "2 days"), listOf(0, 1, 2).map(::days))
    }

    @Test
    fun `domyslne nazwy ida za jezykiem a wlasne zostaja`() {
        val stored = SeedData.categories().first { it.id == "jedzenie" }
        assertEquals("Jedzenie", stored.label)
        val own = stored.copy(label = "Obiady")

        AppLanguage.setForTest(polish = false)
        assertEquals("Food", DefaultNames.category(stored).label)
        assertEquals("Obiady", DefaultNames.category(own).label)
        assertEquals("Halfway", DefaultNames.reward("Półmetek"))
        val savedInEnglish = DefaultNames.category(stored)

        AppLanguage.setForTest(polish = true)
        assertEquals("Jedzenie", DefaultNames.category(savedInEnglish).label)
        assertEquals("Półmetek", DefaultNames.reward("Halfway"))
    }

    @Test
    fun `kazda domyslna kategoria ma dwie rozne nazwy w obrebie rodzaju`() {
        for (names in listOf(SeedData.CATEGORIES.map { it.pl }, SeedData.CATEGORIES.map { it.en })) {
            assertTrue(names.none { it.isBlank() })
            assertEquals(names.size, names.toSet().size)
        }
    }

    @Test
    fun `daty po angielsku`() {
        AppLanguage.setForTest(polish = false)
        val goal = pl.nullpointerstudio.zlotowka.data.GoalEntity("g", "Trip", 1_000, 0, 0, 1_000, 1)
        assertTrue(goalEta(goal, from = 1_797_000_000_000L).matches(Regex("[A-Z][a-z]{2,3} 20\\d\\d")))
    }

    /** Bez tego sygnału widget zostaje w starym języku do następnego odświeżenia, gdy aplikacja akurat nie działa. */
    @Test
    fun `zmiana jezyka telefonu dociera do widgetu`() {
        val receivers = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/AndroidManifest.xml")).getElementsByTagName("receiver")
        val widget = (0 until receivers.length).map { receivers.item(it) as Element }
            .single { it.getAttribute("android:name") == ".widget.BudgetWidgetReceiver" }
        val nodes = widget.getElementsByTagName("action")
        val actions = (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("android:name") }
        assertTrue("$actions", "android.intent.action.LOCALE_CHANGED" in actions)
    }

    /** `tr()` wymaga obu języków; ten test pilnuje, żeby nikt nie wpisał polskiego napisu z jej pominięciem. */
    @Test
    fun `polskie napisy stoja tylko obok angielskich`() {
        val allowed = setOf("zł", "ZŁOTÓWKA ", "ZŁOTÓWKA OS", "\\u00A0zł")
        val skipped = setOf("SeedData.kt", "DefaultNames.kt", "AppLanguage.kt")
        val missing = File("src/main/java").walk().filter { it.extension == "kt" && it.name !in skipped }.flatMap { file ->
            val code = file.readText()
                .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
                .replace(Regex("(?m)^\\s*//.*$|\\s// .*$"), "")
                .replace(Regex("\"[^\"]*\" to \"[^\"]*\""), "")
                .replace(Regex("requireNotNull\\(.*"), "")
            Regex("\"[^\"\\n]*[ąćęłńóśźżĄĆĘŁŃÓŚŹŻ][^\"\\n]*\"").findAll(withoutPairs(code))
                .map { it.value.trim('"') }.filter { it !in allowed }.map { "${file.name}: $it" }
        }.toList()
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun `zasoby maja te same napisy w obu jezykach`() {
        fun names(dir: String) = Regex("<string name=\"(\\w+)\"(?! translatable=\"false\")")
            .findAll(File("src/main/res/$dir/strings.xml").readText()).map { it.groupValues[1] }.toSet()
        assertEquals(names("values"), names("values-pl"))
    }

    /** Kod bez wywołań `tr(…)` razem z ich zawartością. */
    private fun withoutPairs(code: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < code.length) {
            val call = code.startsWith("tr(", i) && (i == 0 || !code[i - 1].isLetterOrDigit())
            if (!call) {
                out.append(code[i++])
                continue
            }
            var depth = 0
            i += 2
            do {
                if (code[i] == '(') depth++
                if (code[i] == ')') depth--
                i++
            } while (depth > 0 && i < code.length)
        }
        return out.toString()
    }
}
