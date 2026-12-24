package pl.nullpointerstudio.zlotowka.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import pl.nullpointerstudio.zlotowka.R
import pl.nullpointerstudio.zlotowka.ZlotowkaApp
import pl.nullpointerstudio.zlotowka.domain.days
import pl.nullpointerstudio.zlotowka.domain.toPln
import pl.nullpointerstudio.zlotowka.domain.tr
import pl.nullpointerstudio.zlotowka.ui.nav.Destinations

/**
 * Krótka, zachęcająca do oszczędzania wskazówka — uruchamiana raz dziennie (rano) przez
 * [NotificationScheduler]. Część wiadomości personalizujemy realnym streakiem/Pulsem,
 * żeby nie było to oderwane od tego, co użytkownik faktycznie robi.
 */
class MotivationalTipWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = ZlotowkaApp.from(applicationContext)
        val settings = app.settingsRepository.settings.first()
        if (!settings.motivationalTipsEnabled) return Result.success()

        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            return Result.success()
        }

        val snapshot = app.repository.motivationSnapshot.first()

        // Część rano personalizujemy realnymi danymi zamiast ogólnej ciekawostki.
        val personalized = buildList {
            if (snapshot.streakDays > 0) {
                add(tr("🔥 Jesteś w serii ${days(snapshot.streakDays)} bez wydatku impulsowego — nie przerywaj jej dziś!", "🔥 You are on a streak of ${days(snapshot.streakDays)} without an impulse buy. Don't break it today!"))
            }
            val badge = snapshot.nextBadge
            if (badge != null && badge.second <= 3) {
                add(tr("🏅 Jeszcze ${days(badge.second)} i odblokujesz odznakę „${badge.first.name}”.", "🏅 ${days(badge.second)} more to unlock the “${badge.first.name}” badge."))
            }
            if (snapshot.score >= 80) {
                add(tr("⚡ Twój Puls oszczędzania to ${snapshot.score}/100 — świetna forma, tak trzymaj!", "⚡ Your Savings Pulse is ${snapshot.score}/100. Great form, keep it up!"))
            }
            if (snapshot.hasIncomePlan && snapshot.dailyLeftMinor > 0) {
                add(tr("💸 Masz dziś do wydania ${snapshot.dailyLeftMinor.toPln()} zgodnie z planem. Rozsądnie to rozłóż!", "💸 Your plan leaves you ${snapshot.dailyLeftMinor.toPln()} to spend today. Spread it wisely!"))
            }
        }

        val pool = if (personalized.isNotEmpty() && Random.nextInt(100) < 50) personalized else GENERIC_TIPS
        val message = pool.random()

        val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.CHANNEL_MOTIVATION)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(tr("Motywacja na dziś", "Motivation for today"))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(
                NotificationChannels.buildContentIntent(
                    applicationContext,
                    Destinations.DASHBOARD,
                    NotificationChannels.motivationNotificationId(),
                ),
            )
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(NotificationChannels.motivationNotificationId(), notification)

        return Result.success()
    }

    private companion object {
        val GENERIC_TIPS: List<String>
            get() = listOf(
            tr("💡 Zasada 24 godzin: przy większym zakupie odczekaj dzień — impuls zwykle mija.", "💡 The 24-hour rule: wait a day before a bigger purchase. The impulse usually passes."),
            tr("🧾 Zapisuj wydatek od razu po zapłacie — łatwiej niż odtwarzać z pamięci wieczorem.", "🧾 Log an expense right after paying. It beats recalling it in the evening."),
            tr("☕ Domowa kawa zamiast tej na mieście to nawet kilkaset złotych oszczędności miesięcznie.", "☕ Coffee at home instead of a café can save a few hundred złoty a month."),
            tr("🛒 Idź na zakupy z listą — impulsowe dokładki w koszyku to najczęstszy wyciek budżetu.", "🛒 Shop with a list. Impulse extras in the basket are the most common budget leak."),
            tr("📉 Małe, regularne oszczędności biją jednorazowe wielkie postanowienia.", "📉 Small, regular savings beat one big resolution."),
            tr("🎯 Nazwij swój cel konkretnie — „Bieszczady we wrześniu” motywuje bardziej niż „oszczędności”.", "🎯 Give your goal a concrete name. “Mountains in September” motivates more than “savings”."),
            tr("🔁 Ustaw automatyczny przelew na cel zaraz po wypłacie — odkładaj, zanim wydasz.", "🔁 Set up an automatic transfer to your goal right after payday. Save before you spend."),
            tr("🧊 Zamroź impuls: dodaj coś do koszyka i wróć do niego jutro.", "🧊 Freeze the impulse: put it in the basket and come back tomorrow."),
            tr("📱 Sprawdź subskrypcje — czy na pewno korzystasz ze wszystkich, za które płacisz?", "📱 Check your subscriptions. Do you really use everything you pay for?"),
            tr("🍽️ Gotowanie w domu zamiast jedzenia na mieście to jedna z największych dźwigni budżetu.", "🍽️ Cooking at home instead of eating out is one of the strongest levers of a budget."),
            tr("🪙 Każda odłożona złotówka to głos na Twoją przyszłość, nie na dzisiejszy impuls.", "🪙 Every złoty you put aside is a vote for your future, not for today's impulse."),
            tr("📊 Raz w tygodniu zerknij na Porównania — świadomość wzorców to połowa sukcesu.", "📊 Look at Comparisons once a week. Knowing your patterns is half the battle."),
        )
    }
}
