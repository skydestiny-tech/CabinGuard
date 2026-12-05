package io.github.cabinguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.demo.HelpKind
import io.github.cabinguard.core.sensing.ThermalAssessment
import io.github.cabinguard.core.sensing.ThermalTrendRule
import io.github.cabinguard.core.sensing.TurbulenceConsensus
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.util.formatDecimals
import io.github.cabinguard.platform.DeviceReading
import io.github.cabinguard.platform.DeviceSensors
import io.github.cabinguard.resources.*

/**
 * The passenger's own phone, opened from the cabin Wi-Fi. On Android it also reads this phone's real battery
 * temperature and accelerometer and runs them through the same shared rules as the simulated cabin.
 */
@Composable
fun PassengerScreen(state: DemoState, sensors: DeviceSensors?) {
    val snap = state.snapshot
    val seats = remember(snap.passengers.size) { snap.passengers.filter { it.seat.row in 44..46 }.map { it.seat }.ifEmpty { snap.passengers.map { it.seat } } }
    var seat by remember { mutableStateOf<SeatId?>(null) }
    val mySeat = seat ?: seats.firstOrNull() ?: SeatId(45, 'A')
    val me = snap.passengers.firstOrNull { it.seat == mySeat }
    val door = A350.nearestDoor(mySeat)
    val ev = snap.evacuation

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.widthIn(max = 400.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(CG.bg).border(6.dp, CG.panel2, RoundedCornerShape(28.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(clock(snap.nowMs), color = CG.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(s(Res.string.cabin_wifi), color = CG.mute, fontSize = 12.sp)
            }
            Text(s(Res.string.pax_title, mySeat.toString()), color = CG.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            ChipRow { for (id in seats.take(18)) ChoiceChip(id.toString(), id == mySeat, { seat = id }) }

            if (ev != null) {
                val assigned = ev.people.firstOrNull { it.seat == mySeat }?.door ?: door.id
                Banner(CG.warn, s(Res.string.pax_evacuate, assigned), s(Res.string.pax_evacuate_sub))
                Sub(s(Res.string.evac_progress, ev.out.toString(), ev.total.toString()))
            } else if (snap.beltSign) {
                Banner(CG.caut, s(Res.string.pax_fasten), if (snap.turbulence.forecastLevel != null) s(Res.string.pax_turbulence) else s(Res.string.pax_fasten_sub))
            }
            if (snap.left.any { it.owner == mySeat && it.state != LeftState.RETURNED }) {
                val item = snap.left.first { it.owner == mySeat }
                Banner(CG.warn, s(Res.string.pax_left_item), s(Res.string.pax_left_item_sub, item.exitDoor ?: "L1"))
            }

            Panel(s(Res.string.pax_status)) {
                if (me == null || me.gone) Sub(s(Res.string.seat_empty))
                else {
                    KeyValue(s(Res.string.seat_belt), if (me.buckled) s(Res.string.legend_fastened) else s(Res.string.legend_open), if (me.buckled) CG.ok else CG.caut)
                    KeyValue(s(Res.string.pax_nearest_exit), s(Res.string.place_door, door.id))
                    me.temperatureC?.let { KeyValue(s(Res.string.pax_phone_temp), "${it.formatDecimals(1)} °C", if (me.thermal != null) CG.warn else CG.ink) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s(Res.string.pax_share), color = CG.ink, fontSize = 13.sp)
                        Sub(s(Res.string.pax_share_sub))
                    }
                    Switch(checked = me?.sharing == true, onCheckedChange = { on -> state.act { setSharing(mySeat, on) } })
                }
            }

            Panel(s(Res.string.pax_help)) {
                for (h in HelpKind.entries) {
                    val active = me?.help == h
                    ActionButton(if (active) s(Res.string.pax_help_sent, helpText(h)) else helpText(h), { state.act { requestHelp(mySeat, h) } }, if (h == HelpKind.OTHER) CG.cyan else CG.warn, primary = active, modifier = Modifier.fillMaxWidth())
                }
                Sub(s(Res.string.pax_help_sub))
            }

            if (sensors != null) ThisPhone(sensors)

            Sub(s(Res.string.pax_privacy), CG.dim)
        }
    }
}

@Composable
private fun Banner(color: androidx.compose.ui.graphics.Color, title: String, sub: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.14f)).border(1.dp, color, RoundedCornerShape(10.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(title, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Sub(sub, CG.ink)
    }
}

/** This phone's own sensors, through the shared rules. Android only. */
@Composable
private fun ThisPhone(sensors: DeviceSensors) {
    var reading by remember { mutableStateOf<DeviceReading?>(null) }
    var assessment by remember { mutableStateOf<ThermalAssessment?>(null) }
    var motion by remember { mutableStateOf(TurbulenceLevel.NONE) }
    val rule = remember { ThermalTrendRule() }
    val levels = remember { TurbulenceConsensus() }
    val me = remember { SeatId(45, 'A') }
    DisposableEffect(sensors) {
        var t = 0L
        sensors.start { r ->
            t += 1_000
            reading = r
            assessment = rule.record(me, t, r.batteryTemperatureC, r.thermalState)
            r.motionPeakG?.let { motion = levels.levelFor(it) }
        }
        onDispose { sensors.stop() }
    }
    Panel(s(Res.string.this_phone, sensors.platformName), accent = CG.call) {
        val r = reading
        if (r == null) Sub(s(Res.string.this_phone_waiting))
        else {
            KeyValue(s(Res.string.this_phone_battery), r.batteryTemperatureC?.let { "${it.formatDecimals(1)} °C" } ?: "–")
            KeyValue(s(Res.string.this_phone_trend), assessment?.risePerMinute?.let { "${it.formatDecimals(1)} °C/min" } ?: s(Res.string.this_phone_collecting))
            KeyValue(s(Res.string.this_phone_alert), assessment?.level?.let { severityText(it) } ?: s(Res.string.this_phone_ok), if (assessment?.level != null) CG.warn else CG.ok)
            KeyValue(s(Res.string.this_phone_motion), levelText(motion))
        }
        Sub(s(Res.string.this_phone_sub))
    }
}
