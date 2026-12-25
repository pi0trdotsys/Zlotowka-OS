package pl.nullpointerstudio.zlotowka.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import pl.nullpointerstudio.zlotowka.ui.nav.Destinations

/**
 * „+” na widgecie i powiadomienia proszą aplikację o konkretny ekran. Gdy aplikacja dopiero startuje, Android podaje prośbę
 * w onCreate, a gdy jest otwarta albo czeka na liście ostatnich, w onNewIntent. Każda ma być wykonana dokładnie raz.
 */
@RunWith(RobolectricTestRunner::class)
class RequestedScreenTest {
    private val icon = Intent(ApplicationProvider.getApplicationContext<Context>(), MainActivity::class.java)
    private val plus = Intent(icon).putExtra(Destinations.EXTRA_ROUTE, Destinations.ADD_EXPENSE)

    /** Aplikacja bez okna: niczego nie rysuje, tylko przyjmuje prośby. */
    private fun app(intent: Intent, saved: Bundle? = null): ActivityController<MainActivity> =
        Robolectric.buildActivity(MainActivity::class.java, intent).create(saved)

    /** Android zapisuje stan i uruchamia ekran jeszcze raz z tym samym Intentem: po obrocie, zmianie języka, zwolnieniu pamięci. */
    private fun ActivityController<MainActivity>.startedAgain(intent: Intent) = app(intent, Bundle().also { saveInstanceState(it) })

    private val ActivityController<MainActivity>.requested get() = get().requestedRoute

    @Test fun `plus works when the app is closed`() = assertEquals(Destinations.ADD_EXPENSE, app(plus).requested)

    @Test fun `plus works when the app is already open`() =
        assertEquals(Destinations.ADD_EXPENSE, app(icon).newIntent(plus).requested)

    @Test fun `icon asks for no screen`() = assertNull(app(icon).newIntent(icon).requested)

    @Test fun `opened screen does not open again when Android restarts the app`() {
        val app = app(plus)
        app.get().requestedRoute = null
        assertNull(app.startedAgain(plus).requested)
    }

    @Test fun `phone turned during the start screen does not lose the request`() =
        assertEquals(Destinations.ADD_EXPENSE, app(plus).startedAgain(plus).requested)

    @Test fun `opening from the recent apps is not a new request`() =
        assertNull(app(Intent(plus).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)).requested)
}
