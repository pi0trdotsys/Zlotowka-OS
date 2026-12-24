package pl.nullpointerstudio.zlotowka.data

import pl.nullpointerstudio.zlotowka.domain.tr

/**
 * Domyślna lista kategorii pokazywana przy pierwszym uruchomieniu — czysto konfiguracyjna,
 * w pełni edytowalna i usuwalna z poziomu ekranu Kategorie. Aplikacja NIE zasiewa żadnych
 * transakcji ani celów: to użytkownik końcowy wpisuje własne dane od zera.
 */
object SeedData {

    class Seed(
        val id: String,
        val pl: String,
        val en: String,
        val emoji: String,
        val colorToken: String,
        val monthlyBudgetMinor: Long,
        val sortOrder: Int,
        val isImpulse: Boolean = false,
        val kind: CategoryKind = CategoryKind.EXPENSE,
    )

    /** Kategorie w bieżącym języku. */
    fun categories(): List<CategoryEntity> = CATEGORIES.map {
        CategoryEntity(it.id, tr(it.pl, it.en), it.emoji, it.colorToken, it.monthlyBudgetMinor, it.sortOrder, it.isImpulse, it.kind)
    }

    val CATEGORIES = listOf(
        Seed("jedzenie", "Jedzenie", "Food", "🥦", "lime", 120_000, 0, isImpulse = true),
        Seed("transport", "Transport", "Transport", "🚇", "cyan", 40_000, 1),
        Seed("mieszkanie", "Mieszkanie", "Housing", "🏠", "violet", 230_000, 2),
        Seed("rozrywka", "Rozrywka", "Entertainment", "🎧", "coral", 50_000, 3, isImpulse = true),
        Seed("zdrowie", "Zdrowie", "Health", "💊", "amber", 30_000, 4),
        Seed("subskrypcje", "Subskrypcje", "Subscriptions", "📺", "muted", 15_000, 5),
        Seed("elektronika", "Elektronika", "Electronics", "💻", "violet", 0, 7),
        Seed("gry", "Gry", "Games", "🎮", "cyan", 0, 8, isImpulse = true),
        Seed("gadzety", "Drobiazgi/Gadżety", "Bits/Gadgets", "🧩", "muted", 0, 9, isImpulse = true),
        Seed("alkohol", "Alkohol", "Alcohol", "🍺", "coral", 0, 10, isImpulse = true),
        Seed("zakupy_spozywcze", "Zakupy spożywcze", "Groceries", "🛒", "lime", 0, 11),
        Seed("slodycze", "Chipsy/słodycze", "Crisps/sweets", "🍬", "amber", 0, 12, isImpulse = true),
        Seed("jedzenie_na_miescie", "Jedzenie na mieście", "Eating out", "🍽️", "coral", 0, 13, isImpulse = true),
        Seed("uroda", "Uroda/Pielęgnacja", "Beauty/Care", "💅", "violet", 0, 14),
        Seed(FALLBACK_CATEGORY_ID, "Inne", "Other", "💰", "muted", 0, 6),

        // Dochody — osobna lista od wydatków, bo sposoby zarabiania są zupełnie inne.
        Seed("wyplata", "Wypłata/Pensja", "Salary/Wages", "💼", "lime", 0, 20, kind = CategoryKind.INCOME),
        Seed("freelance", "Freelance/Zlecenia", "Freelance/Gigs", "🧑‍💻", "cyan", 0, 21, kind = CategoryKind.INCOME),
        Seed("sprzedaz", "Sprzedaż rzeczy", "Things sold", "📦", "amber", 0, 22, kind = CategoryKind.INCOME),
        Seed("zwrot", "Zwrot/Refundacja", "Refund", "↩️", "violet", 0, 23, kind = CategoryKind.INCOME),
        Seed("prezent", "Prezent", "Gift", "🎁", "coral", 0, 24, kind = CategoryKind.INCOME),
        Seed("inwestycje", "Inwestycje/Dywidendy", "Investments/Dividends", "📈", "lime", 0, 25, kind = CategoryKind.INCOME),
        Seed("stypendium", "Stypendium/Świadczenia", "Scholarship/Benefits", "🎓", "cyan", 0, 26, kind = CategoryKind.INCOME),
        Seed(INCOME_FALLBACK_CATEGORY_ID, "Inne wpływy", "Other income", "💰", "muted", 0, 27, kind = CategoryKind.INCOME),
    )
}
