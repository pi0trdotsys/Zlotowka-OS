package pl.nullpointerstudio.zlotowka.data

import pl.nullpointerstudio.zlotowka.domain.MILESTONE_REWARD_NAMES
import pl.nullpointerstudio.zlotowka.domain.tr

/**
 * Nazwy, które aplikacja sama wpisała do bazy: kategorie z pierwszego uruchomienia, opisy wydatków bez opisu
 * i nagrody za postęp. Pokazujemy je w bieżącym języku. Nazwa zmieniona przez użytkownika zostaje taka, jaką wpisał,
 * a w bazie nic się nie zmienia.
 */
object DefaultNames {
    private val categoryNames: Map<String, Pair<String, String>> by lazy {
        SeedData.CATEGORIES.associate { it.id to (it.pl to it.en) }
    }
    private val QUICK_EXPENSE = "Szybki wydatek" to "Quick expense"
    private val NO_CATEGORY = listOf("Wydatek" to "Expense", "Dochód" to "Income")

    val quickExpense: String get() = tr(QUICK_EXPENSE.first, QUICK_EXPENSE.second)

    fun category(category: CategoryEntity): CategoryEntity {
        val name = translated(category.label, listOfNotNull(categoryNames[category.id]))
        return if (name == category.label) category else category.copy(label = name)
    }

    fun transaction(transaction: TransactionEntity): TransactionEntity {
        val title = translated(
            transaction.title,
            listOfNotNull(categoryNames[transaction.categoryId], QUICK_EXPENSE) + NO_CATEGORY,
        )
        return if (title == transaction.title) transaction else transaction.copy(title = title)
    }

    fun reward(stored: String): String = translated(stored, MILESTONE_REWARD_NAMES.values)

    private fun translated(name: String, known: Collection<Pair<String, String>>): String {
        val pair = known.firstOrNull { it.first == name || it.second == name } ?: return name
        return tr(pair.first, pair.second)
    }
}
