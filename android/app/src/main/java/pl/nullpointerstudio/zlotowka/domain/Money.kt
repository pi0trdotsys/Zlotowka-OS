package pl.nullpointerstudio.zlotowka.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/** Formatowanie PLN: „1 234,56 zł”, a po angielsku „1,234.56 zł” — grosze jako Long, minus typograficzny. */
fun Long.toPln(withSign: Boolean = false): String {
    val amount = abs(this) / 100.0
    val text = if (AppLanguage.polish.value) {
        NumberFormat.getCurrencyInstance(AppLanguage.locale).withGrosze().apply { currency = Currency.getInstance("PLN") }.format(amount)
    } else {
        NumberFormat.getNumberInstance(AppLanguage.locale).withGrosze().format(amount) + "\u00A0zł"
    }
    if (!withSign) return text
    return (if (this < 0) "− " else "+ ") + text
}

private fun NumberFormat.withGrosze(): NumberFormat = apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

/** Krótki format kwoty do widgetów i histogramu: „1,2 tys.” / „42,10” (po angielsku „1.2k” / „42.10”) — identyczny z plnShort w mock.ts. */
fun Long.toPlnShort(): String {
    val v = abs(this) / 100.0
    if (v >= 1000) {
        val thousands = "%.1f".format(AppLanguage.locale, v / 1000)
        return tr("$thousands tys.", "${thousands}k")
    }
    return "%.2f".format(AppLanguage.locale, v)
}

/** Skrócona nazwa miesiąca w języku aplikacji, np. „lip 2026”. */
fun formatMonthYear(epochMillis: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = epochMillis
    val fmt = java.text.SimpleDateFormat("LLL yyyy", AppLanguage.locale)
    return fmt.format(cal.time)
}

private val ENGLISH_THOUSANDS = Regex("""\d{1,3}(,\d{3})+""")
private val AMOUNT_PATTERN = Regex("""\d{1,12}(\.\d*)?|\.\d+""")

/**
 * Kwota wpisana ręcznie → grosze; null, gdy to nie jest kwota. Przyjmuje „34,90”, „34.90”, „6 000”,
 * „1.234,50”, „1,234.50” i „50 zł” — także ze spacją nierozdzielającą, którą wstawia [toPln].
 */
fun parsePlnToMinor(input: String): Long? {
    var text = input.filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' }.removeSuffix("zł")
    val comma = text.lastIndexOf(',')
    text = when {
        comma < 0 -> text
        // Oba znaki naraz: grosze stoją za ostatnim z nich.
        text.lastIndexOf('.') > comma -> text.replace(",", "")
        // Po angielsku „6,000” to sześć tysięcy, a nie sześć złotych.
        !AppLanguage.polish.value && ENGLISH_THOUSANDS.matches(text) -> text.replace(",", "")
        else -> text.replace(".", "").replace(',', '.')
    }
    if (!AMOUNT_PATTERN.matches(text)) return null
    return BigDecimal(text).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}

/** Grosze → tekst do pola edycji: „6000” albo „34,90” (po angielsku „34.90”). Odwrotność [parsePlnToMinor]. */
fun minorToInput(minor: Long): String {
    val abs = abs(minor)
    return if (abs % 100 == 0L) "${abs / 100}" else "${abs / 100}${tr(",", ".")}${"%02d".format(Locale.US, abs % 100)}"
}

/**
 * Zdanie pod kwotą na pulpicie. Budżet na dzień i tempo wydawania to dwie różne liczby: wcześniej jedno
 * zdanie sugerowało, że to budżet jest o tyle mniejszy lub większy niż miesiąc temu.
 */
fun dailyBudgetText(dailyBudgetMinor: Long, spendingDeltaMinor: Long?): String {
    val budget = tr("To ${dailyBudgetMinor.toPln()} na dzień.", "That is ${dailyBudgetMinor.toPln()} a day.")
    return when {
        spendingDeltaMinor == null -> budget
        spendingDeltaMinor == 0L -> "$budget " + tr("Wydajesz tyle samo co w poprzednim miesiącu.", "You are spending the same as last month.")
        else -> {
            val direction = if (spendingDeltaMinor > 0) tr("więcej", "more") else tr("mniej", "less")
            val delta = abs(spendingDeltaMinor).toPln()
            "$budget " + tr(
                "Wydajesz średnio o $delta dziennie $direction niż w poprzednim miesiącu.",
                "You are spending $delta a day $direction than last month on average.",
            )
        }
    }
}
