package pl.nullpointerstudio.zlotowka.ui.nav

import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Zakładkę otwiera dolny pasek, widget albo powiadomienie. Po każdym z nich mają działać wszystkie pozostałe. */
@RunWith(RobolectricTestRunner::class)
class OpenTabTest {
    private val nav = NavHostController(ApplicationProvider.getApplicationContext()).apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = Destinations.DASHBOARD) {
            with(Destinations) { listOf(DASHBOARD, ADD_EXPENSE, CATEGORIES, BUDGET, GOALS, GOAL_DETAIL_PATTERN, SETTINGS) }
                .forEach { composable(it) {} }
        }
    }

    private fun expect(route: String) = assertEquals(route, nav.currentDestination?.route)

    @Test fun `every tab opens after plus`() {
        for (tab in BOTTOM_NAV_ITEMS.map { it.route }) {
            nav.openTab(Destinations.ADD_EXPENSE)
            expect(Destinations.ADD_EXPENSE)
            nav.openTab(tab)
            expect(tab)
        }
    }

    @Test fun `back from a tab leads home`() {
        nav.openTab(Destinations.GOALS)
        nav.openTab(Destinations.ADD_EXPENSE)
        nav.popBackStack()
        expect(Destinations.DASHBOARD)
    }

    @Test fun `tab left with plus comes back where it was`() {
        nav.openTab(Destinations.GOALS)
        nav.navigate(Destinations.goalDetail("g"))
        nav.openTab(Destinations.ADD_EXPENSE)
        nav.openTab(Destinations.GOALS)
        expect(Destinations.GOAL_DETAIL_PATTERN)
    }

    @Test fun `notification opens home over the settings and home still works later`() {
        nav.navigate(Destinations.SETTINGS)
        nav.openTab(Destinations.DASHBOARD)
        expect(Destinations.DASHBOARD)
        nav.openTab(Destinations.GOALS)
        nav.openTab(Destinations.DASHBOARD)
        expect(Destinations.DASHBOARD)
    }
}
