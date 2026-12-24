package pl.nullpointerstudio.zlotowka

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.glance.appwidget.updateAll
import pl.nullpointerstudio.zlotowka.widget.BudgetWidget
import pl.nullpointerstudio.zlotowka.data.AppDatabase
import pl.nullpointerstudio.zlotowka.data.BudgetRepository
import pl.nullpointerstudio.zlotowka.data.SettingsRepository
import pl.nullpointerstudio.zlotowka.notifications.NotificationChannels
import pl.nullpointerstudio.zlotowka.notifications.NotificationScheduler
import pl.nullpointerstudio.zlotowka.update.AppUpdater

/** Kompozycyjny root aplikacji: baza, repozytoria, kanały powiadomień. Bez Hilt — lekki ręczny DI. */
class ZlotowkaApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var repository: BudgetRepository
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.get(this)
        settingsRepository = SettingsRepository(this)
        repository = BudgetRepository(db, settingsRepository)

        NotificationChannels.ensureCreated(this)

        applicationScope.launch {
            repository.seedIfNeeded()
        }
        refreshWidgetOnChanges()
        NotificationScheduler.scheduleAll(this)
        AppUpdater.start(this)
    }

    /** Każdy zapis w aplikacji od razu widać na widgecie; samo cykliczne odświeżanie spóźnia się do 30 minut. */
    @OptIn(FlowPreview::class)
    private fun refreshWidgetOnChanges() {
        applicationScope.launch {
            combine(repository.motivationSnapshot, repository.transactions) { snapshot, txs -> snapshot to txs }
                .distinctUntilChanged()
                .debounce(500)
                .collect { runCatching { BudgetWidget().updateAll(this@ZlotowkaApp) } }
        }
    }

    companion object {
        fun from(context: Context): ZlotowkaApp = context.applicationContext as ZlotowkaApp
    }
}
