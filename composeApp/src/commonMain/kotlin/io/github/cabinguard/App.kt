package io.github.cabinguard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.core.demo.DemoFlight
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.platform.DeviceSensors
import io.github.cabinguard.resources.*
import io.github.cabinguard.ui.CG
import io.github.cabinguard.ui.CabinGuardTheme
import io.github.cabinguard.ui.CabinScreen
import io.github.cabinguard.ui.CrewScreen
import io.github.cabinguard.ui.EvacuationScreen
import io.github.cabinguard.ui.PassengerScreen
import io.github.cabinguard.ui.ReportScreen
import io.github.cabinguard.ui.s

/** Holds the running demo flight and publishes a fresh snapshot for the screens about ten times a second. */
class DemoState(val flight: DemoFlight = DemoFlight()) {
    var snapshot: DemoSnapshot by mutableStateOf(flight.snapshot())
        private set
    var playing by mutableStateOf(true)

    fun refresh() {
        snapshot = flight.snapshot()
    }

    /** Runs a user action on the flight and shows its effect at once. */
    fun act(action: DemoFlight.() -> Unit) {
        flight.action()
        refresh()
    }
}

enum class Screen { CABIN, CREW, PASSENGER, EVACUATION, REPORT }

@Composable
fun App(deviceSensors: DeviceSensors? = null) {
    val state = remember { DemoState() }
    var screen by remember { mutableStateOf(Screen.CABIN) }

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
            val wide = maxWidth >= 900.dp
            val content: @Composable (Modifier) -> Unit = { m ->
                Box(m) {
                    when (screen) {
                        Screen.CABIN -> CabinScreen(state)
                        Screen.CREW -> CrewScreen(state)
                        Screen.PASSENGER -> PassengerScreen(state, deviceSensors)
                        Screen.EVACUATION -> EvacuationScreen(state)
                        Screen.REPORT -> ReportScreen(state)
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.width(196.dp).fillMaxHeight().background(CG.panel).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("CabinGuard", color = CG.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(s(Res.string.app_tagline), color = CG.mute, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
                        for (sc in Screen.entries) NavItem(screenLabel(sc), sc == screen, Modifier.fillMaxWidth()) { screen = sc }
                    }
                    content(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    content(Modifier.weight(1f).fillMaxWidth())
                    Row(Modifier.fillMaxWidth().background(CG.panel).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (sc in Screen.entries) NavItem(screenLabel(sc), sc == screen, Modifier.weight(1f), compact = true) { screen = sc }
                    }
                }
            }
        }
    }
}

@Composable
private fun screenLabel(sc: Screen): String = when (sc) {
    Screen.CABIN -> s(Res.string.nav_cabin)
    Screen.CREW -> s(Res.string.nav_crew)
    Screen.PASSENGER -> s(Res.string.nav_passenger)
    Screen.EVACUATION -> s(Res.string.nav_evacuation)
    Screen.REPORT -> s(Res.string.nav_report)
}

@Composable
private fun NavItem(label: String, selected: Boolean, modifier: Modifier, compact: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CG.panel2 else CG.panel)
            .border(1.dp, if (selected) CG.cyan else CG.panel, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 2.dp else 12.dp, vertical = 10.dp),
        contentAlignment = if (compact) Alignment.Center else Alignment.CenterStart,
    ) {
        Text(label, color = if (selected) CG.ink else CG.mute, fontSize = if (compact) 11.sp else 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
    }
}
