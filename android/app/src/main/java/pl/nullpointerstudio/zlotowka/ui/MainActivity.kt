package pl.nullpointerstudio.zlotowka.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.ui.nav.AppNavHost
import pl.nullpointerstudio.zlotowka.ui.nav.Destinations
import pl.nullpointerstudio.zlotowka.ui.splash.SYSTEM_SPLASH_FADE_MS
import pl.nullpointerstudio.zlotowka.ui.splash.SplashScreen
import pl.nullpointerstudio.zlotowka.ui.theme.ZlotowkaTheme
import pl.nullpointerstudio.zlotowka.update.UpdateHost
import pl.nullpointerstudio.zlotowka.update.UpdateTexts

/** Punkt wejścia: instaluje splash systemowy, potem pokazuje własny SplashScreen (mascot), a na końcu graf nawigacji. */
class MainActivity : ComponentActivity() {

    /** Ekran, o który prosi widget albo powiadomienie. Po otwarciu znika, więc np. obrót telefonu nie otwiera go drugi raz. */
    internal var requestedRoute by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // installSplashScreen() MUSI być wywołane przed super.onCreate()/setContent, zgodnie z dokumentacją core-splashscreen.
        // Własny SplashScreen zaczyna z maskotką i logo w tych samych miejscach, więc systemowy tylko łagodnie znika.
        installSplashScreen().setOnExitAnimationListener { splash ->
            splash.view.animate().alpha(0f).setDuration(SYSTEM_SPLASH_FADE_MS).withEndAction { splash.remove() }.start()
        }
        AppLanguage.refresh(this)
        super.onCreate(savedInstanceState)
        requestedRoute = if (savedInstanceState == null) routeFrom(intent) else savedInstanceState.getString(Destinations.EXTRA_ROUTE)

        setContent {
            ZlotowkaTheme {
                var showSplash by remember { mutableStateOf(true) }
                if (showSplash) {
                    SplashScreen(onFinished = { showSplash = false })
                } else {
                    val navController = rememberNavController()
                    AppNavHost(
                        navController = navController,
                        requestedRoute = requestedRoute,
                        onRouteOpened = { requestedRoute = null },
                    )
                    // Nowa wersja z listą zmian; pojawia się dopiero po splashu.
                    UpdateHost(remember { UpdateTexts(AppLanguage.polish.value) })
                }
            }
        }
    }

    /** Gdy aplikacja jest już otwarta albo czeka na liście ostatnich, prośba przychodzi tutaj, a nie do [onCreate]. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        routeFrom(intent)?.let { requestedRoute = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(Destinations.EXTRA_ROUTE, requestedRoute)
    }

    /** Otwarcie z listy ostatnich niesie jeszcze raz stary Intent, więc nie jest nową prośbą. */
    private fun routeFrom(intent: Intent): String? =
        intent.getStringExtra(Destinations.EXTRA_ROUTE).takeIf { intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0 }
}
