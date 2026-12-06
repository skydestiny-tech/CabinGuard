package io.github.cabinguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.NavGroup
import io.github.cabinguard.Page
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.resources.*

@Composable
fun pageName(p: Page): String = when (p) {
    Page.OVERVIEW -> s(Res.string.page_overview)
    Page.ALERTS -> s(Res.string.page_alerts)
    Page.TURBULENCE -> s(Res.string.page_turbulence)
    Page.REPORT -> s(Res.string.page_report)
    Page.LAVATORIES -> s(Res.string.page_lavatories)
    Page.DOORS -> s(Res.string.page_doors)
    Page.CLIMATE -> s(Res.string.page_climate)
    Page.HYGIENE -> s(Res.string.page_hygiene)
    Page.BELONGINGS -> s(Res.string.page_belongings)
    Page.MEALS -> s(Res.string.page_meals)
    Page.BLANKETS -> s(Res.string.page_blankets)
    Page.PASSENGER -> s(Res.string.page_passenger)
    Page.FAP -> s(Res.string.page_fap)
    Page.CREW_PHONE -> s(Res.string.page_crew_phone)
}

@Composable
private fun groupName(g: NavGroup): String = when (g) {
    NavGroup.MONITOR -> s(Res.string.group_monitor)
    NavGroup.CABIN -> s(Res.string.group_cabin)
    NavGroup.SERVICE -> s(Res.string.group_service)
    NavGroup.CREW_DEVICES -> s(Res.string.group_crew_devices)
}

/** Small glyphs that are in the bundled font, standing in for the preview's line icons. */
private fun icon(p: Page): String = when (p) {
    Page.OVERVIEW -> "◎"
    Page.ALERTS -> "△"
    Page.TURBULENCE -> "≈"
    Page.REPORT -> "▤"
    Page.LAVATORIES -> "◐"
    Page.DOORS -> "⇆"
    Page.CLIMATE -> "☀"
    Page.HYGIENE -> "☆"
    Page.BELONGINGS -> "◇"
    Page.MEALS -> "♨"
    Page.BLANKETS -> "▦"
    Page.PASSENGER -> "□"
    Page.FAP -> "▣"
    Page.CREW_PHONE -> "■"
}

/** Count shown next to a page in the navigation, with its colour, or null for none. */
private fun badge(state: DemoState, p: Page): Pair<Int, Color>? {
    val s = state.snapshot
    val n = when (p) {
        Page.ALERTS -> s.alerts.size
        Page.MEALS -> s.carts.count { it.inAisle }
        Page.BLANKETS -> s.passengers.count { it.occupied && it.activity == Activity.SLEEPING && !it.doNotDisturb } / 9
        Page.BELONGINGS -> s.left.count { it.reference == null && it.contacts.isNotEmpty() }
        Page.CREW_PHONE -> s.alerts.count { it.place.assignee == "L1" }
        else -> 0
    }
    if (n <= 0) return null
    val c = if (p == Page.ALERTS && s.alerts.any { it.severity == Severity.WARNING }) CG.warn else if (p == Page.ALERTS) CG.caut else CG.cyan
    return n to c
}

@Composable
fun Sidebar(state: DemoState, page: Page, onPage: (Page) -> Unit) {
    Column(
        Modifier.width(236.dp).fillMaxHeight().background(CG.panel).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Text("◎", color = CG.cyan, fontSize = 16.sp)
            }
            Column {
                Text("CabinGuard", color = CG.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(s(Res.string.app_subtitle), color = CG.mute, fontSize = 12.sp)
            }
        }
        for (g in NavGroup.entries) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(groupName(g), color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp, bottom = 4.dp))
                for (p in Page.entries.filter { it.group == g }) SideItem(p, p == page, badge(state, p)) { onPage(p) }
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CG.bg).border(1.dp, CG.line, RoundedCornerShape(10.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(s(Res.string.aircraft_label), color = CG.mute, fontSize = 12.sp)
            Text(s(Res.string.aircraft_name), color = CG.ink, fontSize = 13.sp)
            Text(s(Res.string.cabin_label), color = CG.mute, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            Text(s(Res.string.cabin_config), color = CG.ink, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun SideItem(p: Page, selected: Boolean, badge: Pair<Int, Color>?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(if (selected) CG.panel2 else Color.Transparent)
            .border(1.dp, if (selected) CG.cyan.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.width(3.dp).height(18.dp).background(if (selected) CG.cyan else Color.Transparent))
        Text(icon(p), color = if (selected) CG.cyan else CG.mute, fontSize = 14.sp, modifier = Modifier.width(18.dp))
        Text(pageName(p), color = if (selected) CG.ink else CG.mute, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if (badge != null) Badge(badge.first, badge.second)
    }
}

@Composable
private fun Badge(n: Int, c: Color) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(c).padding(horizontal = 7.dp, vertical = 1.dp)) {
        Text("$n", color = Color(0xFF090C11), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** On a phone: the pages as a scrolling tab strip, as the preview does on narrow screens. */
@Composable
fun TopTabs(state: DemoState, page: Page, onPage: (Page) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(CG.panel).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("◎", color = CG.cyan, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 6.dp))
        for (p in Page.entries) {
            val sel = p == page
            Column(Modifier.clip(RoundedCornerShape(8.dp)).clickable { onPage(p) }.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pageName(p), color = if (sel) CG.ink else CG.mute, fontSize = 14.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    badge(state, p)?.let { Badge(it.first, it.second) }
                }
                Box(Modifier.padding(top = 4.dp).width(36.dp).height(2.dp).background(if (sel) CG.cyan else Color.Transparent))
            }
        }
    }
}

/** Page title on the left; the flight's state and the demo controls on the right, wrapping on a phone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Header(state: DemoState, page: Page, compact: Boolean, onLanguage: ((String) -> Unit)? = null) {
    val snap = state.snapshot
    val warnings = snap.alerts.count { it.severity == Severity.WARNING }
    val cautions = snap.alerts.count { it.severity == Severity.CAUTION }
    Column(Modifier.fillMaxWidth().background(CG.bg).padding(horizontal = if (compact) 14.dp else 26.dp, vertical = if (compact) 10.dp else 14.dp)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (!compact) Column(Modifier.padding(end = 16.dp)) {
                Text(s(Res.string.header_live), color = CG.mute, fontSize = 12.sp)
                Text(pageName(page), color = CG.ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
            val belt = when {
                compact && snap.beltSign -> s(Res.string.belts_on_short)
                compact -> s(Res.string.belts_off_short)
                snap.beltSign -> s(Res.string.belts_on)
                else -> s(Res.string.belts_off_long)
            }
            HeaderBox(belt, if (snap.beltSign) CG.caut else CG.mute, small = compact)
            val play = if (compact) { if (state.playing) s(Res.string.demo_pause_short) else s(Res.string.demo_play_short) } else { if (state.playing) s(Res.string.demo_pause) else s(Res.string.demo_play) }
            HeaderBox((if (state.playing) "● " else "▶ ") + play, CG.ink, onClick = { state.playing = !state.playing }, small = compact)
            CountBox(warnings, s(Res.string.sev_warning), CG.warn, small = compact)
            CountBox(cautions, s(Res.string.sev_caution), CG.caut, small = compact)
            Text("T+" + elapsed(snap.nowMs), color = CG.mute, fontSize = if (compact) 13.sp else 14.sp, fontWeight = FontWeight.Bold)
            HeaderBox(s(Res.string.demo_restart), CG.mute, onClick = { state.act { jumpTo(Chapter.PHONE_HEAT) } }, small = compact)
            if (onLanguage != null) {
                val zh = androidx.compose.ui.text.intl.Locale.current.language == "zh"
                // Each language names itself, as on the preview's button.
                HeaderBox(if (zh) "English" else "中文", Color(0xFFB9C6FF), onClick = { onLanguage(if (zh) "en" else "zh") }, small = compact)
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(CG.line))
}

@Composable
private fun HeaderBox(text: String, color: Color, onClick: (() -> Unit)? = null, small: Boolean = false) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(CG.panel).border(1.dp, CG.line, RoundedCornerShape(8.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = if (small) 9.dp else 12.dp, vertical = if (small) 5.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = color, fontSize = if (small) 12.sp else 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun CountBox(n: Int, label: String, c: Color, small: Boolean = false) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(if (n > 0) c else CG.panel).border(1.dp, if (n > 0) c else CG.line, RoundedCornerShape(8.dp))
            .padding(horizontal = if (small) 9.dp else 12.dp, vertical = if (small) 5.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("$n", color = if (n > 0) Color(0xFF090C11) else CG.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(label, color = if (n > 0) Color(0xFF090C11) else CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Demo time since the start of the loop, as mm:ss. */
fun elapsed(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return "${(sec / 60).toString().padStart(2, '0')}:${(sec % 60).toString().padStart(2, '0')}"
}

/** A page body: scrolls, with the preview's spacing. */
@Composable
fun PageColumn(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    BoxWithMax {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = it, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun BoxWithMax(content: @Composable (androidx.compose.ui.unit.Dp) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        content(if (maxWidth < 600.dp) 12.dp else 26.dp)
    }
}
