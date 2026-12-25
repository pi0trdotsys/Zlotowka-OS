package pl.nullpointerstudio.zlotowka.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pl.nullpointerstudio.zlotowka.R
import pl.nullpointerstudio.zlotowka.ZlotowkaApp
import pl.nullpointerstudio.zlotowka.data.SettingsRepository
import pl.nullpointerstudio.zlotowka.domain.Milestone
import pl.nullpointerstudio.zlotowka.domain.tr
import pl.nullpointerstudio.zlotowka.ui.MainActivity
import pl.nullpointerstudio.zlotowka.ui.nav.Destinations

/**
 * Rejestracja kanałów powiadomień (API 26+) oraz proste akcje wysyłki — dzielone
 * przez workery podsumowania dnia/tygodnia i odblokowania kamieni milowych.
 */
object NotificationChannels {

    const val CHANNEL_DAILY = "daily_summary"
    const val CHANNEL_WEEKLY = "weekly_report"
    const val CHANNEL_MILESTONE = "milestones"
    const val CHANNEL_MOTIVATION = "motivational_tips"

    private const val NOTIF_ID_DAILY = 1001
    private const val NOTIF_ID_WEEKLY = 1002
    private const val NOTIF_ID_MILESTONE_BASE = 2000
    private const val NOTIF_ID_TEST = 999
    private const val NOTIF_ID_MOTIVATION = 1003
    private const val NOTIF_ID_LOGGING_REMINDER = 1004

    private fun coinSoundUri(context: Context): Uri =
        Uri.parse("android.resource://${context.packageName}/${R.raw.notif_coin}")

    private fun audioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .build()

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val soundUri = coinSoundUri(context)
        val attrs = audioAttributes()

        val daily = NotificationChannel(
            CHANNEL_DAILY,
            tr("Podsumowanie dnia", "Daily summary"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = tr("Krótkie podsumowanie wydatków na koniec dnia", "A short summary of the day's spending in the evening")
            setSound(soundUri, attrs)
        }

        val weekly = NotificationChannel(
            CHANNEL_WEEKLY,
            tr("Raport tygodniowy", "Weekly report"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = tr("Cotygodniowy raport wydatków z sugestiami", "A weekly spending report with suggestions")
            setSound(soundUri, attrs)
        }

        val milestone = NotificationChannel(
            CHANNEL_MILESTONE,
            tr("Kamienie milowe i odznaki", "Milestones and badges"),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = tr("Odblokowania nagród i odznak motywacyjnych", "Unlocked rewards and badges")
            setSound(soundUri, attrs)
        }

        val motivation = NotificationChannel(
            CHANNEL_MOTIVATION,
            tr("Motywacyjne wskazówki", "Motivational tips"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = tr("Krótkie zachęty do oszczędzania w ciągu dnia", "Short nudges to save during the day")
            setSound(soundUri, attrs)
        }

        manager.createNotificationChannels(listOf(daily, weekly, milestone, motivation))
    }

    private fun contentIntent(context: Context, route: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(Destinations.EXTRA_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Jedyne miejsce, które wysyła te powiadomienia, bo każde ma słuchać przełącznika „Dźwięk powiadomień”. */
    suspend fun post(context: Context, id: Int, notification: NotificationCompat.Builder) {
        val sound = SettingsRepository(context).settings.first().soundEnabled
        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) manager.notify(id, notification.setSilent(!sound).build())
    }

    fun sendTestNotification(context: Context) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(tr("Testowe powiadomienie", "Test notification"))
            .setContentText(tr("Tak będą wyglądać Twoje powiadomienia 🔔", "This is how your notifications will look 🔔"))
            .setAutoCancel(true)
            .setContentIntent(contentIntent(context, Destinations.DASHBOARD, NOTIF_ID_TEST))

        ZlotowkaApp.from(context).applicationScope.launch { post(context, NOTIF_ID_TEST, notification) }
    }

    fun notifyMilestoneUnlocked(context: Context, goalLabel: String, milestone: Milestone) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val notification = NotificationCompat.Builder(context, CHANNEL_MILESTONE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(tr("Odznaka odblokowana! 🏅", "Badge unlocked! 🏅"))
            .setContentText("${milestone.reward} — $goalLabel")
            .setAutoCancel(true)
            .setContentIntent(
                contentIntent(context, Destinations.GOALS, NOTIF_ID_MILESTONE_BASE + milestone.pct),
            )

        ZlotowkaApp.from(context).applicationScope.launch { post(context, NOTIF_ID_MILESTONE_BASE + milestone.pct, notification) }
    }

    internal fun dailyNotificationId(): Int = NOTIF_ID_DAILY
    internal fun weeklyNotificationId(): Int = NOTIF_ID_WEEKLY
    internal fun motivationNotificationId(): Int = NOTIF_ID_MOTIVATION
    internal fun loggingReminderNotificationId(): Int = NOTIF_ID_LOGGING_REMINDER

    internal fun buildContentIntent(context: Context, route: String, requestCode: Int): PendingIntent =
        contentIntent(context, route, requestCode)
}
