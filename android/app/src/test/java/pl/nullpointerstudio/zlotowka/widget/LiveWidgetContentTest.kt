package pl.nullpointerstudio.zlotowka.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.emptyPreferences
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasTextEqualTo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import pl.nullpointerstudio.zlotowka.category
import pl.nullpointerstudio.zlotowka.data.PaymentMethod
import pl.nullpointerstudio.zlotowka.data.TransactionEntity
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.domain.buildMotivationSnapshot
import pl.nullpointerstudio.zlotowka.domain.toPln

/**
 * Przez ok. 50 s po narysowaniu Glance nie czyta danych od nowa, więc treść widgetu musi sama nadążać za zmianami.
 * Inaczej drugi wydatek dodany w tym czasie nie zmienia kwoty aż do następnego odświeżenia, nawet pół godziny.
 */
@RunWith(RobolectricTestRunner::class)
class LiveWidgetContentTest {
    private val entries = MutableStateFlow(listOf(expense()))
    private val snapshots = entries.map(::snapshot)

    @After fun backToPolish() = AppLanguage.setForTest(polish = true)

    private fun expense() =
        TransactionEntity(title = "t", categoryId = "transport", amountMinor = -1_000, timestamp = System.currentTimeMillis(), method = PaymentMethod.CARD)

    private fun snapshot(all: List<TransactionEntity>) =
        buildMotivationSnapshot(listOf(category("transport")), all, estimatedIncomeMinor = 3_100_000)

    /** Rysuje widget danej wielkości, robi [change] i szuka tekstu [expected] na tym samym, już narysowanym widgecie. */
    private fun drawnBefore(change: () -> Unit, size: DpSize, expected: () -> String) = runGlanceAppWidgetUnitTest {
        val first = entries.value
        val firstSnapshot = snapshot(first)
        setContext(ApplicationProvider.getApplicationContext())
        setState(emptyPreferences())
        setAppWidgetSize(size)
        provideComposable { LiveWidgetContent(snapshots, firstSnapshot, entries, first) }
        awaitIdle()
        change()
        awaitIdle()
        // Tylko jedno sprawdzenie, na końcu: biblioteka zapamiętuje treść widgetu przy pierwszym.
        onNode(hasTextEqualTo(expected())).assertExists()
    }

    private fun balance() = entries.value.sumOf { it.amountMinor }.toPln(withSign = true)

    @Test fun `first expense is on the widget`() = drawnBefore({}, SMALL, ::balance)

    @Test fun `second expense changes the balance of the day`() = drawnBefore({ entries.value += expense() }, SMALL, ::balance)

    @Test fun `second expense changes what is left for today`() =
        drawnBefore({ entries.value += expense() }, WIDE) { snapshot(entries.value).dailyLeftMinor.toPln() }

    @Test fun `new language changes the texts`() = drawnBefore({ AppLanguage.setForTest(polish = false) }, SMALL) { "DAY BALANCE" }

    private companion object {
        val SMALL = DpSize(110.dp, 40.dp)
        val WIDE = DpSize(250.dp, 40.dp)
    }
}
