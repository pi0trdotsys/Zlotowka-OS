package pl.nullpointerstudio.zlotowka.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

@Suppress("DEPRECATION")
private val plLocale = Locale("pl", "PL")

/** Formatowanie PLN: „1 234,56 zł" — grosze jako Long, minus typograficzny. */
fun Long.toPln(withSign: Boolean = false): String {
    val nf = NumberFormat.getCurrencyInstance(plLocale).apply {
        currency = Currency.getInstance("PLN")
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val text = nf.format(abs(this) / 100.0)
    if (!withSign) return text
    return (if (this < 0) "− " else "+ ") + text
}

/** Krótki format kwoty do widgetów i histogramu: „1,2 tys." / „42,10" — identyczny z plnShort w mock.ts. */
fun Long.toPlnShort(): String {
    val v = abs(this) / 100.0
    if (v >= 1000) {
        val tys = v / 1000
        return "${"%.1f".format(plLocale, tys).replace('.', ',')} tys."
    }
    return "%.2f".format(plLocale, v).replace('.', ',')
}

/** Skrócona nazwa miesiąca po polsku, np. "lip 2026". */
fun formatMonthYear(epochMillis: Long): String {
    val cal = java.util.Calendar.getInstance(plLocale)
    cal.timeInMillis = epochMillis
    val fmt = java.text.SimpleDateFormat("LLL yyyy", plLocale)
    return fmt.format(cal.time)
}

private val AMOUNT_PATTERN = Regex("""\d{1,12}(\.\d*)?|\.\d+""")

/**
 * Kwota wpisana ręcznie → grosze; null, gdy to nie jest kwota. Przyjmuje „34,90”, „34.90”, „6 000”,
 * „1.234,50” i „50 zł” — także ze spacją nierozdzielającą, którą wstawia [toPln].
 */
fun parsePlnToMinor(input: String): Long? {
    var text = input.filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' }.removeSuffix("zł")
    if (',' in text) text = text.replace(".", "").replace(',', '.')
    if (!AMOUNT_PATTERN.matches(text)) return null
    return BigDecimal(text).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}

/** Grosze → tekst do pola edycji: „6000” albo „34,90”. Odwrotność [parsePlnToMinor]. */
fun minorToInput(minor: Long): String {
    val abs = abs(minor)
    return if (abs % 100 == 0L) "${abs / 100}" else "${abs / 100},${"%02d".format(Locale.US, abs % 100)}"
}

/**
 * Zdanie pod kwotą na pulpicie. Budżet na dzień i tempo wydawania to dwie różne liczby: wcześniej jedno
 * zdanie sugerowało, że to budżet jest o tyle mniejszy lub większy niż miesiąc temu.
 */
fun dailyBudgetText(dailyBudgetMinor: Long, spendingDeltaMinor: Long?): String {
    val budget = "To ${dailyBudgetMinor.toPln()} na dzień."
    return when {
        spendingDeltaMinor == null -> budget
        spendingDeltaMinor == 0L -> "$budget Wydajesz tyle samo co w poprzednim miesiącu."
        else -> {
            val direction = if (spendingDeltaMinor > 0) "więcej" else "mniej"
            "$budget Wydajesz średnio o ${abs(spendingDeltaMinor).toPln()} dziennie $direction niż w poprzednim miesiącu."
        }
    }
}
