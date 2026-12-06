package io.github.cabinguard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.demo.DemoFlight
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.twin.TwinRenderer
import io.github.cabinguard.platform.DeviceSensors
import io.github.cabinguard.ui.BelongingsPage
import io.github.cabinguard.ui.BlanketsPage
import io.github.cabinguard.ui.CG
import io.github.cabinguard.ui.CabinGuardTheme
import io.github.cabinguard.ui.ClimatePage
import io.github.cabinguard.ui.CrewAlertsPage
import io.github.cabinguard.ui.CrewScreen
import io.github.cabinguard.ui.DoorsPage
import io.github.cabinguard.ui.FapPage
import io.github.cabinguard.ui.Header
import io.github.cabinguard.ui.HygienePage
import io.github.cabinguard.ui.LavatoriesPage
import io.github.cabinguard.ui.MapLayer
import io.github.cabinguard.ui.MealsPage
import io.github.cabinguard.ui.OverviewPage
import io.github.cabinguard.ui.PassengerScreen
import io.github.cabinguard.ui.ReportScreen
import io.github.cabinguard.ui.Sidebar
import io.github.cabinguard.ui.TopTabs
import io.github.cabinguard.ui.TurbulencePage

/** Holds the running demo flight and publishes a fresh snapshot for the screens about ten times a second. */
class DemoState(val flight: DemoFlight = DemoFlight()) {
    var snapshot: DemoSnapshot by mutableStateOf(flight.snapshot())
        private set
    var playing by mutableStateOf(true)

    /** The seat open in the seat panel and focused on the twin. */
    var selected by mutableStateOf<SeatId?>(null)

    /** Colouring of the twin and the seat map. */
    var layer by mutableStateOf(MapLayer.PHONES)

    /** The page on screen. */
    var page by mutableStateOf(Page.OVERVIEW)

    /** The overview's introduction, hidden by its own link or when another page sends the user to the twin. */
    var introHidden by mutableStateOf(false)

    /** "Show on the twin" from another page: the overview, scrolled to the twin, with that colouring. */
    fun showOnTwin(l: MapLayer) {
        layer = l
        introHidden = true
        page = Page.OVERVIEW
    }

    /** The twin's camera and motion, kept while the user moves between pages. */
    val twin = TwinRenderer()

    /** One sample a second of each zone's turbulence, for the two-minute chart. */
    val turbHistory = ArrayDeque<Pair<Long, Map<io.github.cabinguard.core.cabin.CabinZone, Double>>>()

    /** Altitude once a second for the last five minutes of demo time, for the aircraft systems chart. */
    val altHistory = ArrayDeque<Pair<Long, Int>>()

    /** Lavatory → when the current occupant went in (demo ms), for the "occupied for" timers. */
    val lavSince = HashMap<Char, Long>()

    fun refresh() {
        snapshot = flight.snapshot()
        val s = snapshot
        if (turbHistory.isNotEmpty() && s.nowMs < turbHistory.last().first) { turbHistory.clear(); lavSince.clear(); altHistory.clear() }
        for (l in s.lavatories) if (l.occupied) lavSince.getOrPut(l.id) { s.nowMs } else lavSince.remove(l.id)
        if (turbHistory.isEmpty() || s.nowMs - turbHistory.last().first >= 1000) {
            turbHistory.addLast(s.nowMs to s.turbulence.zonePeakG)
            while (turbHistory.size > 125) turbHistory.removeFirst()
        }
        if (altHistory.isEmpty() || s.nowMs - altHistory.last().first >= 1000) {
            altHistory.addLast(s.nowMs to s.altitudeFt)
            while (altHistory.size > 305) altHistory.removeFirst()
        }
    }

    /** Runs a user action on the flight and shows its effect at once. */
    fun act(action: DemoFlight.() -> Unit) {
        flight.action()
        refresh()
    }
}

/** The fourteen pages of the console, grouped as in the side bar. */
enum class Page(val group: NavGroup) {
    OVERVIEW(NavGroup.MONITOR), ALERTS(NavGroup.MONITOR), TURBULENCE(NavGroup.MONITOR), REPORT(NavGroup.MONITOR),
    LAVATORIES(NavGroup.CABIN), DOORS(NavGroup.CABIN), CLIMATE(NavGroup.CABIN), HYGIENE(NavGroup.CABIN), BELONGINGS(NavGroup.CABIN),
    MEALS(NavGroup.SERVICE), BLANKETS(NavGroup.SERVICE), PASSENGER(NavGroup.SERVICE),
    FAP(NavGroup.CREW_DEVICES), CREW_PHONE(NavGroup.CREW_DEVICES),
}

enum class NavGroup { MONITOR, CABIN, SERVICE, CREW_DEVICES }

@Composable
/** [onLanguage] switches the UI language (the web build passes it; other platforms follow the system). */
fun App(deviceSensors: DeviceSensors? = null, onLanguage: ((String) -> Unit)? = null) {
    val state = remember { DemoState() }
    var page by state::page

    LaunchedEffect(state) {
        var last = 0L
        var lastSnapshot = 0L
        while (true) {
            val now = withFrameMillis { it }
            if (last != 0L && state.playing) state.flight.advance((now - last).coerceIn(0L, 250L))
            last = now
            if (now - lastSnapshot >= 100) {
                state.refresh()
                lastSnapshot = now
            }
        }
    }

    CabinGuardTheme {
        BoxWithConstraints(Modifier.fillMaxSize().background(CG.bg).safeDrawingPadding()) {
            val wide = maxWidth >= 1000.dp
            val content: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    Header(state, page, compact = !wide, onLanguage = onLanguage)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (page) {
                            Page.OVERVIEW -> OverviewPage(state) { page = it }
                            Page.ALERTS -> CrewAlertsPage(state)
                            Page.TURBULENCE -> TurbulencePage(state)
                            Page.REPORT -> ReportScreen(state)
                            Page.LAVATORIES -> LavatoriesPage(state)
                            Page.DOORS -> DoorsPage(state)
                            Page.CLIMATE -> ClimatePage(state)
                            Page.HYGIENE -> HygienePage(state)
                            Page.BELONGINGS -> BelongingsPage(state)
                            Page.MEALS -> MealsPage(state)
                            Page.BLANKETS -> BlanketsPage(state)
                            Page.PASSENGER -> PassengerScreen(state, deviceSensors)
                            Page.FAP -> FapPage(state)
                            Page.CREW_PHONE -> CrewScreen(state)
                        }
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Sidebar(state, page) { page = it }
                    content(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    TopTabs(state, page) { page = it }
                    content(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}
