package pl.nullpointerstudio.zlotowka

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import pl.nullpointerstudio.zlotowka.data.AppDatabase
import pl.nullpointerstudio.zlotowka.data.BudgetRepository
import pl.nullpointerstudio.zlotowka.data.SettingsRepository
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.notifications.NotificationChannels
import pl.nullpointerstudio.zlotowka.notifications.NotificationScheduler
import pl.nullpointerstudio.zlotowka.update.AppUpdater
import pl.nullpointerstudio.zlotowka.widget.BudgetWidget

/** Kompozycyjny root aplikacji: baza, repozytoria, kanały powiadomień. Bez Hilt — lekki ręczny DI. */
class ZlotowkaApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var repository: BudgetRepository
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        AppLanguage.refresh(this)
        val db = AppDatabase.get(this)
        settingsRepository = SettingsRepository(this)
        repository = BudgetRepository(db, settingsRepository)

        NotificationChannels.ensureCreated(this)

        applicationScope.launch {
            repository.seedIfNeeded()
        }
        refreshWidgetOnChanges()
        followLanguage()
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

    /** Zmiana języka telefonu albo aplikacji od razu dotyczy też widgetu i nazw powiadomień. */
    private fun followLanguage() {
        applicationScope.launch {
            AppLanguage.polish.drop(1).collect {
                NotificationChannels.ensureCreated(this@ZlotowkaApp)
                runCatching { BudgetWidget().updateAll(this@ZlotowkaApp) }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLanguage.refresh(this)
    }

    companion object {
        fun from(context: Context): ZlotowkaApp = context.applicationContext as ZlotowkaApp
    }
}
