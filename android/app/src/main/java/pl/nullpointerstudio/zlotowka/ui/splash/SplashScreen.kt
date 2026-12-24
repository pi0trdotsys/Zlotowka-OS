package pl.nullpointerstudio.zlotowka.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.nullpointerstudio.zlotowka.R
import pl.nullpointerstudio.zlotowka.domain.MascotMood
import pl.nullpointerstudio.zlotowka.domain.tr
import pl.nullpointerstudio.zlotowka.ui.mascot.Mascot
import pl.nullpointerstudio.zlotowka.ui.theme.Background
import pl.nullpointerstudio.zlotowka.ui.theme.Lime
import pl.nullpointerstudio.zlotowka.ui.theme.TextMuted
import pl.nullpointerstudio.zlotowka.ui.theme.TextPrimary
import pl.nullpointerstudio.zlotowka.ui.theme.ZlotowkaTheme

/** Losowo (deterministycznie na bieżącą sekundę) dobrana ciekawostka o złotówce pod maskotką. */
private val PLN_FACTS: List<String>
    get() = listOf(
    tr("Grosz to 1/100 złotego — stąd ksywka Grosik.", "A grosz is 1/100 of a złoty, hence the nickname Grosik."),
    tr("Sejm wybrał nazwę „złoty” w 1919 roku, ale do obiegu złoty wszedł dopiero w 1924.", "Parliament chose the name “złoty” in 1919, but the currency only came into use in 1924."),
    tr("W 1995 roku denominacja wymieniła 10 000 starych złotych na 1 nowy.", "In 1995 a redenomination swapped 10,000 old złoty for 1 new one."),
    tr("Na monetach 5 zł od 1995 roku widnieje orzeł w koronie.", "5 zł coins have shown a crowned eagle since 1995."),
    tr("Nazwa „złoty” pochodzi od złotych dukatów używanych w dawnej Polsce.", "The name “złoty” means “golden” and comes from the gold ducats of old Poland."),
    tr("Pierwsze polskie pieniądze papierowe wydano w 1794 roku, podczas powstania kościuszkowskiego.", "The first Polish paper money was issued in 1794, during the Kościuszko Uprising."),
    tr("Przed złotym w obiegu były marki polskie — zdewaluowane przez hiperinflację lat 20.", "Before the złoty came the Polish mark, ruined by the hyperinflation of the 1920s."),
    tr("Na banknocie 20 zł jest Bolesław I Chrobry, pierwszy koronowany król Polski.", "The 20 zł banknote shows Bolesław I the Brave, the first crowned king of Poland."),
    tr("Skrót „PLN” to międzynarodowy kod ISO 4217 dla złotego po denominacji 1995 roku.", "“PLN” is the international ISO 4217 code of the złoty since the 1995 redenomination."),
    tr("Stary kod złotego (sprzed 1995) to „PLZ” — dziś już nieużywany.", "The old code of the złoty (before 1995) was “PLZ”, no longer in use."),
    tr("Wiele monet nowego złotego ma rok 1990, choć weszły do obiegu dopiero 1 stycznia 1995.", "Many coins of the new złoty bear the year 1990, though they only came into use on 1 January 1995."),
    tr("Grosz jako nazwa pochodzi od łacińskiego „grossus” — „gruby” (dawniej grubsza moneta).", "The word grosz comes from the Latin “grossus”, “thick”: it was once a thicker coin."),
    tr("Polska nie należy do strefy euro — złoty pozostaje walutą narodową od ponad 100 lat.", "Poland is not in the euro area: the złoty has been the national currency for over 100 years."),
    tr("Zasada 50/30/20: 50% budżetu na potrzeby, 30% na chcenia, 20% na oszczędności.", "The 50/30/20 rule: 50% of the budget for needs, 30% for wants, 20% for savings."),
    tr("Metoda koperty: fizyczny (lub cyfrowy) podział budżetu na kategorie ogranicza przepłacanie.", "The envelope method: splitting the budget into categories, on paper or on screen, curbs overspending."),
    tr("Automatyczne odkładanie „zaraz po wypłacie” działa lepiej niż odkładanie „tego, co zostanie”.", "Saving automatically right after payday works better than saving “whatever is left”."),
)

/** Tyle systemowy ekran startowy przenika w ten; maskotka rusza dopiero potem, żeby nie było widać dwóch naraz. */
const val SYSTEM_SPLASH_FADE_MS = 160L

private val MASCOT_SIZE = 120.dp

// Maskotka z ic_splash_mascot, którą system rysuje na środku ekranu (cała ikona ma 288 dp), w miarach [Mascot]:
// tyle razy większa niż na tym ekranie i o tyle nad środkiem.
private const val SYSTEM_MASCOT_SCALE = 1.65f
private val SYSTEM_MASCOT_RAISE = 15.5.dp

/**
 * Ekran powitalny — maskotka przeskakuje ze środka ekranu (tam zostawia ją systemowy ekran startowy) na swoje miejsce,
 * a pod nią pojawia się wordmark "ZŁOTÓWKA OS" i ciekawostka o PLN. Logo studia stoi tam, gdzie na ekranie systemowym.
 * Sam znika po ~1.8s wywołując [onFinished]. Zakłada, że [ZlotowkaTheme] jest już zaaplikowany
 * przez wywołującego (np. MainActivity) — tutaj się w niego NIE opakowuje.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val factIndex = remember { (System.currentTimeMillis() / 1000 % PLN_FACTS.size).toInt() }

    val landing = remember { Animatable(0f) }
    val entranceAlpha = remember { Animatable(0f) }
    var fromCenter by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        launch {
            delay(SYSTEM_SPLASH_FADE_MS)
            landing.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch {
            entranceAlpha.animateTo(targetValue = 1f, animationSpec = tween(600, delayMillis = 350))
        }
        delay(1800)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Mascot(
                mood = MascotMood.HAPPY,
                size = MASCOT_SIZE,
                modifier = Modifier
                    .onPlaced { fromCenter = it.findRootCoordinates().size.height / 2f - it.boundsInRoot().center.y }
                    .graphicsLayer {
                        translationY = lerp(fromCenter - SYSTEM_MASCOT_RAISE.toPx(), 0f, landing.value)
                        scaleX = lerp(SYSTEM_MASCOT_SCALE, 1f, landing.value)
                        scaleY = scaleX
                    },
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextPrimary)) { append("ZŁOTÓWKA ") }
                    withStyle(SpanStyle(color = Lime)) { append("OS") }
                },
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.alpha(entranceAlpha.value),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = PLN_FACTS[factIndex],
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(entranceAlpha.value),
            )
        }

        Image(
            painter = painterResource(R.drawable.splash_branding),
            contentDescription = "NullPointer Studio",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp)
                .size(width = 200.dp, height = 80.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashScreenPreview() {
    ZlotowkaTheme {
        SplashScreen(onFinished = {})
    }
}
