package pl.nullpointerstudio.zlotowka.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import pl.nullpointerstudio.zlotowka.R
import pl.nullpointerstudio.zlotowka.data.SettingsRepository

/** Przełącznik „Dźwięk powiadomień” zapisywał się, ale żadne powiadomienie go nie czytało. */
@RunWith(RobolectricTestRunner::class)
class NotificationSoundTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Android wycisza powiadomienie, gdy alarmować ma tylko nagłówek grupy, a ono samo nim nie jest. */
    private fun isSilent(): Boolean {
        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_DAILY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Test")
        runBlocking { NotificationChannels.post(context, 1, builder) }
        val shown = shadowOf(context.getSystemService(NotificationManager::class.java)).getNotification(1)
        return shown.groupAlertBehavior == Notification.GROUP_ALERT_SUMMARY
    }

    @Test
    fun `the switch turns the sound of a notification off and on`() = runBlocking {
        val settings = SettingsRepository(context)
        assertEquals("domyślnie z dźwiękiem", false, isSilent())
        settings.setSoundEnabled(false)
        assertEquals(true, isSilent())
        settings.setSoundEnabled(true)
        assertEquals(false, isSilent())
    }
}
