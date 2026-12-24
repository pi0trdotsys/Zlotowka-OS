package pl.nullpointerstudio.zlotowka.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import pl.nullpointerstudio.zlotowka.R
import pl.nullpointerstudio.zlotowka.ZlotowkaApp
import pl.nullpointerstudio.zlotowka.domain.currentMonthExpenseByCategory
import pl.nullpointerstudio.zlotowka.domain.lastSevenDaysComparison
import pl.nullpointerstudio.zlotowka.domain.mainGoalOf
import pl.nullpointerstudio.zlotowka.domain.suggestionsForGoal
import pl.nullpointerstudio.zlotowka.domain.toPln
import pl.nullpointerstudio.zlotowka.domain.tr
import pl.nullpointerstudio.zlotowka.domain.weeks
import pl.nullpointerstudio.zlotowka.ui.nav.Destinations

/** Cotygodniowy raport wydatków z sugestią cięcia — uruchamiany cyklicznie przez [NotificationScheduler]. */
class WeeklyReportWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = ZlotowkaApp.from(applicationContext)
        val settings = app.settingsRepository.settings.first()
        if (!settings.weeklyReportEnabled) return Result.success()

        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            return Result.success()
        }

        val categories = app.repository.categories.first()
        val transactions = app.repository.transactions.first()
        val goals = app.repository.goals.first()

        val comparison = lastSevenDaysComparison(transactions)
        val deltaText = abs(comparison.deltaExpenseMinor).toPln()
        val weekLine = when {
            comparison.deltaExpenseMinor < 0 -> tr("− wydałeś o $deltaText mniej niż tydzień wcześniej 🎉", "− you spent $deltaText less than the week before 🎉")
            comparison.deltaExpenseMinor > 0 -> tr("+ o $deltaText więcej niż tydzień wcześniej", "+ $deltaText more than the week before")
            else -> tr("Wydatki takie same jak tydzień wcześniej: ${comparison.currentExpenseMinor.toPln()}", "Spending is the same as the week before: ${comparison.currentExpenseMinor.toPln()}")
        }

        val topGoal = mainGoalOf(goals)
        val suggestion = topGoal?.let { goal ->
            suggestionsForGoal(goal, categories, currentMonthExpenseByCategory(transactions), limit = 1).firstOrNull()
        }

        val snapshot = app.repository.motivationSnapshot.first()

        val bodyBuilder = StringBuilder(weekLine)
        if (snapshot.hasIncomePlan) {
            bodyBuilder.append('\n')
            bodyBuilder.append(
                tr(
                    "Twój plan: ${snapshot.dailyBudgetForRestOfMonthMinor.toPln()}/dzień do wydania po odłożeniu " +
                        "${snapshot.totalGoalContribMinor.toPln()}/mies. na cele.",
                    "Your plan: ${snapshot.dailyBudgetForRestOfMonthMinor.toPln()}/day to spend after putting " +
                        "${snapshot.totalGoalContribMinor.toPln()}/month towards your goals.",
                ),
            )
        }
        if (suggestion != null) {
            bodyBuilder.append('\n')
            bodyBuilder.append(
                tr(
                    "Sugestia: ogranicz ${suggestion.label} o ${suggestion.cutMinor.toPln()} — " +
                        "przyspieszysz cel o ${suggestion.weeksSaved} tyg.",
                    "Tip: cut ${suggestion.label} by ${suggestion.cutMinor.toPln()} " +
                        "and reach your goal ${weeks(suggestion.weeksSaved)} sooner.",
                ),
            )
        }
        val body = bodyBuilder.toString()

        val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.CHANNEL_WEEKLY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(tr("Raport tygodnia", "Weekly report"))
            .setContentText(weekLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(
                NotificationChannels.buildContentIntent(
                    applicationContext,
                    Destinations.BUDGET,
                    NotificationChannels.weeklyNotificationId(),
                ),
            )
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(NotificationChannels.weeklyNotificationId(), notification)

        return Result.success()
    }
}
