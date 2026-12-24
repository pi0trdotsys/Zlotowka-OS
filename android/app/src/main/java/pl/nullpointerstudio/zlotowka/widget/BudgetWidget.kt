package pl.nullpointerstudio.zlotowka.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import pl.nullpointerstudio.zlotowka.ZlotowkaApp
import pl.nullpointerstudio.zlotowka.data.TransactionEntity
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.domain.MotivationSnapshot
import pl.nullpointerstudio.zlotowka.domain.weeklyFlowSeries

/**
 * Widget na ekran główny — skaluje się do 4 rozmiarów (2x1, 2x2, 4x1, 4x2), z osobnym,
 * maksymalnie funkcjonalnym layoutem dla każdego z nich (patrz [WidgetContent]). Ten sam
 * [pl.nullpointerstudio.zlotowka.domain.MotivationSnapshot] co Pulpit, żeby liczby się nigdy
 * nie rozjechały między powierzchniami.
 */
class BudgetWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 40.dp), // 2x1 — minimalny pasek
            DpSize(110.dp, 110.dp), // 2x2 — Puls
            DpSize(250.dp, 40.dp), // 4x1 — skondensowany pasek dnia
            DpSize(250.dp, 110.dp), // 4x2 — pełny pasek dnia
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = ZlotowkaApp.from(context).repository
        val snapshot = repo.motivationSnapshot.first()
        val transactions = repo.transactions.first()

        provideContent { LiveWidgetContent(repo.motivationSnapshot, snapshot, repo.transactions, transactions) }
    }
}

/**
 * Treść widgetu, która sama nadąża za danymi i językiem. Przez ok. 50 s po narysowaniu Glance nie woła provideGlance
 * ponownie, więc kwoty odczytane tylko tam zostałyby stare, np. po drugim szybkim wydatku.
 */
@Composable
internal fun LiveWidgetContent(
    snapshots: Flow<MotivationSnapshot>,
    firstSnapshot: MotivationSnapshot,
    transactions: Flow<List<TransactionEntity>>,
    firstTransactions: List<TransactionEntity>,
) {
    val snapshot by snapshots.collectAsState(firstSnapshot)
    val entries by transactions.collectAsState(firstTransactions)
    val polish by AppLanguage.polish.collectAsState()
    val style2x1 = currentState<Preferences>()[WIDGET_2X1_STYLE_KEY] ?: 0
    val weeklyFlow = remember(entries) { weeklyFlowSeries(entries) }
    key(polish) { WidgetContent(snapshot, weeklyFlow, style2x1) }
}
