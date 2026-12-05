package io.github.cabinguard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.hygiene.CleaningPlanner
import io.github.cabinguard.core.util.formatDecimals
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.resources.*

/** Everything the ground teams need from this flight, written by the rules while the flight goes on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(state: DemoState) {
    val r = state.snapshot.report
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusBar(state)
        Text(s(Res.string.report_title), color = CG.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Sub(s(Res.string.report_intro, r.passengers.toString()))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val w = Modifier.width(340.dp)
            Panel(s(Res.string.report_cleaning), w) {
                for (step in r.cleaning) KeyValue("${step.priority} · ${cleaningText(step.task)}", s(Res.string.report_units_minutes, step.units.size.toString(), step.minutes(6).toString()))
                Sub(s(Res.string.report_cleaning_note))
            }
            Panel(s(Res.string.report_health), w) {
                if (r.unwell.isEmpty()) Empty(s(Res.string.report_nobody_unwell))
                for (u in r.unwell) KeyValue(s(Res.string.place_seat, u.toString()), s(Res.string.report_contact, CleaningPlanner.contactSeats(listOf(u)).size.toString()), CG.caut)
            }
            Panel(s(Res.string.report_lost), w) {
                if (r.left.isEmpty()) Empty(s(Res.string.report_nothing_left))
                for (item in r.left) {
                    val what = item.pocket?.let { k -> pocketText(k) } ?: s(Res.string.bag)
                    KeyValue("${item.location} · $what", leftStateText(item.state) + (item.reference?.let { ref -> " · $ref" } ?: ""), when (item.state) {
                        LeftState.RETURNED -> CG.ok
                        LeftState.LOST_AND_FOUND -> CG.caut
                        else -> CG.ink
                    })
                    if (item.contacts.isNotEmpty()) {
                        val wrong = if (item.wrongBin) " · " + s(Res.string.report_wrong_bin) else ""
                        Sub(item.contacts.map { c -> channelText(c.channel) }.joinToString(" → ") + wrong)
                    }
                }
            }
            Panel(s(Res.string.report_turbulence), w) {
                if (r.turbulence.isEmpty()) Empty(s(Res.string.report_no_turbulence))
                for (t in r.turbulence) {
                    KeyValue(levelText(t.level), s(Res.string.report_turb_line, t.durationS.formatDecimals(0), (t.peakG.values.maxOrNull() ?: 0.0).formatDecimals(2)))
                    Sub(s(Res.string.report_turb_secure, t.secureAheadS?.let { formatMinSec(it) } ?: "–", t.cartsSecured.toString(), t.carts.toString(), t.crewSeated.toString()))
                }
            }
            Panel(s(Res.string.report_crew_log), w) {
                for (sr in r.secureRounds) KeyValue(secureKindText(sr.kind), sr.cabinReadyAtMs?.let { s(Res.string.report_secure_took, formatMinSec((it - sr.startedAtMs) / 1000.0)) } ?: s(Res.string.zones_reported, sr.reported.size.toString()))
                if (r.incidents.isEmpty()) Empty(s(Res.string.report_no_incidents))
                for (i in r.incidents) KeyValue("${alertTitle(i.alert.type)} · ${placeText(i.alert.place)}", if (i.sent) s(Res.string.report_sent) else s(Res.string.report_draft, i.crew))
                r.evacuationS?.let { KeyValue(s(Res.string.report_evacuation), formatMinSec(it), CG.ok) }
            }
            Panel(s(Res.string.report_lavatories), w) {
                for ((id, n) in r.lavatoryVisits.entries.sortedBy { it.key }) KeyValue(s(Res.string.place_lav, id.toString()), s(Res.string.report_visits, n.toString()))
            }
        }
    }
}
