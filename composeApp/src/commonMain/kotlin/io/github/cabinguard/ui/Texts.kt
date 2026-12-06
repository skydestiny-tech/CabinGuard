package io.github.cabinguard.ui

import androidx.compose.runtime.Composable
import io.github.cabinguard.core.alerts.Alert
import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.alerts.Place
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.belongings.Channel
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.belongings.PocketKind
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.cabin.Equipment
import io.github.cabinguard.core.demo.Caption
import io.github.cabinguard.core.demo.CaptionKey
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.CrewMessage
import io.github.cabinguard.core.demo.FlightPhase
import io.github.cabinguard.core.demo.HelpKind
import io.github.cabinguard.core.demo.MessageKind
import io.github.cabinguard.core.evacuation.Assist
import io.github.cabinguard.core.evacuation.Scenario
import io.github.cabinguard.core.evacuation.Strategy
import io.github.cabinguard.core.hygiene.CleaningTask
import io.github.cabinguard.core.secure.SecureItem
import io.github.cabinguard.core.secure.SecureKind
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.turbulence.PlanStep
import io.github.cabinguard.core.util.formatDecimals
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/*
 * The shared rules return enums and numbers; this file turns them into words, in the user's language,
 * from composeResources/values(-zh)/strings.xml.
 */

@Composable
fun s(res: StringResource, vararg args: Any): String = stringResource(res, *args)

@Composable
fun captionText(c: Caption): String {
    val a = c.args + List(4) { "" }
    return when (c.key) {
        CaptionKey.NIGHT_CRUISE -> s(Res.string.cap_night_cruise, a[0])
        CaptionKey.OVERHEAT_START -> s(Res.string.cap_overheat_start, a[0])
        CaptionKey.OVERHEAT_CAUTION -> s(Res.string.cap_overheat_caution, a[0])
        CaptionKey.OVERHEAT_WARNING -> s(Res.string.cap_overheat_warning)
        CaptionKey.OVERHEAT_SECURED -> s(Res.string.cap_overheat_secured)
        CaptionKey.TURB_FORECAST -> s(Res.string.cap_turb_forecast, a[0])
        CaptionKey.TURB_SECURE -> s(Res.string.cap_turb_secure, a[0])
        CaptionKey.TURB_ONSET -> s(Res.string.cap_turb_onset)
        CaptionKey.TURB_REPORT -> s(Res.string.cap_turb_report, a[0], a[1])
        CaptionKey.LAV_UNLOCKED -> s(Res.string.cap_lav_unlocked, a[0])
        CaptionKey.LAV_STILL -> s(Res.string.cap_lav_still, a[0])
        CaptionKey.LAV_OK -> s(Res.string.cap_lav_ok, a[0])
        CaptionKey.MEDICAL_CALL -> s(Res.string.cap_medical_call, a[0], a[1])
        CaptionKey.ILLNESS -> s(Res.string.cap_illness, a[0], a[1])
        CaptionKey.DESCENT -> s(Res.string.cap_descent)
        CaptionKey.BELTS_CHECK -> s(Res.string.cap_belts_check, a[0])
        CaptionKey.CABIN_SECURE_LANDING -> s(Res.string.cap_cabin_secure_landing, a[0])
        CaptionKey.TOUCHDOWN -> s(Res.string.cap_touchdown)
        CaptionKey.DOOR_ARMED -> s(Res.string.cap_door_armed, a[0])
        CaptionKey.DEPLANING -> s(Res.string.cap_deplaning, a[0])
        CaptionKey.ITEM_LEFT -> s(Res.string.cap_item_left, a[0], a[1])
        CaptionKey.CLEANING -> s(Res.string.cap_cleaning, a[0])
        CaptionKey.BELONGINGS_SUMMARY -> s(Res.string.cap_belongings_summary, a[0], a[1], a[2])
        CaptionKey.BOARDING -> s(Res.string.cap_boarding)
        CaptionKey.CABIN_SECURE_TAKEOFF -> s(Res.string.cap_cabin_secure_takeoff, a[0])
        CaptionKey.TAKEOFF -> s(Res.string.cap_takeoff)
        CaptionKey.REJECTED -> s(Res.string.cap_rejected)
        CaptionKey.EVAC_PLAN -> s(Res.string.cap_evac_plan, a[0], a[1])
        CaptionKey.EVACUATE -> s(Res.string.cap_evacuate)
        CaptionKey.EVAC_DONE -> s(Res.string.cap_evac_done, a[0], a[1], a[2])
    }
}

@Composable
fun alertTitle(t: AlertType): String = when (t) {
    AlertType.DEVICE_OVERHEAT -> s(Res.string.alert_device_overheat)
    AlertType.SMOKE_REPORT -> s(Res.string.alert_smoke_report)
    AlertType.MEDICAL -> s(Res.string.alert_medical)
    AlertType.ASSISTANCE -> s(Res.string.alert_assistance)
    AlertType.TURBULENCE -> s(Res.string.alert_turbulence)
    AlertType.LAV_NO_MOVEMENT -> s(Res.string.alert_lav_no_movement)
    AlertType.LAV_OCCUPIED_BELTS_ON -> s(Res.string.alert_lav_occupied_belts_on)
    AlertType.BELTS_OPEN -> s(Res.string.alert_belts_open)
    AlertType.SEAT_NOT_UPRIGHT -> s(Res.string.alert_seat_not_upright)
    AlertType.BIN_OPEN -> s(Res.string.alert_bin_open)
    AlertType.ILLNESS -> s(Res.string.alert_illness)
    AlertType.DOOR_ARMED_AT_GATE -> s(Res.string.alert_door_armed)
    AlertType.ITEM_LEFT -> s(Res.string.alert_item_left)
    AlertType.EVACUATION -> s(Res.string.alert_evacuation)
}

@Composable
fun alertDetail(a: Alert): String {
    val v = a.value
    val list = a.items.take(6).joinToString(", ") + if (a.items.size > 6) "…" else ""
    return when (a.type) {
        AlertType.DEVICE_OVERHEAT -> if (v != null) s(Res.string.detail_battery, v.formatDecimals(1)) else ""
        AlertType.TURBULENCE -> if (v != null) s(Res.string.detail_turbulence, v.formatDecimals(2)) else ""
        AlertType.BELTS_OPEN, AlertType.SEAT_NOT_UPRIGHT -> s(Res.string.detail_seats, a.items.size.toString(), list)
        AlertType.MEDICAL -> if (a.items.isNotEmpty()) s(Res.string.detail_volunteer, a.items.first()) else s(Res.string.detail_no_volunteer)
        AlertType.ILLNESS -> s(Res.string.detail_illness, a.items.size.toString())
        AlertType.LAV_NO_MOVEMENT -> s(Res.string.detail_lav_still)
        AlertType.LAV_OCCUPIED_BELTS_ON -> s(Res.string.detail_lav_belts)
        AlertType.DOOR_ARMED_AT_GATE -> s(Res.string.detail_door_armed)
        else -> ""
    }
}

@Composable
fun placeText(p: Place): String = when {
    p.seat != null -> s(Res.string.place_seat, p.seat.toString())
    p.lavatory != null -> s(Res.string.place_lav, p.lavatory.toString())
    p.zone != null -> zoneText(p.zone!!)
    p.door != null -> s(Res.string.place_door, p.door!!)
    else -> s(Res.string.place_cabin)
}

@Composable
fun zoneText(z: CabinZone): String = when (z) {
    CabinZone.FORWARD -> s(Res.string.zone_forward)
    CabinZone.MID -> s(Res.string.zone_mid)
    CabinZone.AFT -> s(Res.string.zone_aft)
}

@Composable
fun severityText(sv: Severity): String = if (sv == Severity.WARNING) s(Res.string.sev_warning) else s(Res.string.sev_caution)

@Composable
fun phaseText(p: FlightPhase): String = when (p) {
    FlightPhase.CRUISE -> s(Res.string.phase_cruise)
    FlightPhase.DESCENT -> s(Res.string.phase_descent)
    FlightPhase.APPROACH -> s(Res.string.phase_approach)
    FlightPhase.LANDING -> s(Res.string.phase_landing)
    FlightPhase.TAXI_IN -> s(Res.string.phase_taxi)
    FlightPhase.PARKED -> s(Res.string.phase_parked)
    FlightPhase.TAKEOFF_ROLL -> s(Res.string.phase_takeoff)
    FlightPhase.REJECTED_TAKEOFF -> s(Res.string.phase_rejected)
    FlightPhase.STOPPED -> s(Res.string.phase_stopped)
}

@Composable
fun chapterText(c: Chapter): String = when (c) {
    Chapter.PHONE_HEAT -> s(Res.string.chapter_phone_heat)
    Chapter.TURBULENCE -> s(Res.string.chapter_turbulence)
    Chapter.LAVATORY -> s(Res.string.chapter_lavatory)
    Chapter.MEDICAL -> s(Res.string.chapter_medical)
    Chapter.LANDING -> s(Res.string.chapter_landing)
    Chapter.DEPLANING -> s(Res.string.chapter_deplaning)
    Chapter.EVACUATION -> s(Res.string.chapter_evacuation)
}

@Composable
fun whoText(id: String): String = when (id) {
    "FD" -> s(Res.string.who_flight_deck)
    "ALL" -> s(Res.string.who_all_crew)
    else -> id
}

@Composable
fun messageText(m: CrewMessage): String {
    val a = m.args + List(3) { "" }
    return when (m.kind) {
        MessageKind.FD_TURBULENCE -> s(Res.string.msg_fd_turbulence, levelText(TurbulenceLevel.entries.firstOrNull { it.name == a[0] } ?: TurbulenceLevel.MODERATE), a[1])
        MessageKind.FD_DESCENT -> s(Res.string.msg_fd_descent)
        MessageKind.FD_TAKEOFF_SEATS -> s(Res.string.msg_fd_takeoff_seats)
        MessageKind.FD_AT_STATIONS -> s(Res.string.msg_fd_at_stations)
        MessageKind.FD_EVACUATE -> s(Res.string.msg_fd_evacuate)
        MessageKind.FD_CABIN_RECEIVED -> s(Res.string.msg_fd_cabin_received)
        MessageKind.PURSER_PREPARE_LANDING -> s(Res.string.msg_prepare_landing)
        MessageKind.PURSER_PREPARE_DEPARTURE -> s(Res.string.msg_prepare_departure)
        MessageKind.PURSER_DISARM -> s(Res.string.msg_disarm)
        MessageKind.PURSER_ARM -> s(Res.string.msg_arm)
        MessageKind.ZONE_SECURE -> s(Res.string.msg_zone_secure, a[0])
        MessageKind.CABIN_SECURE -> if (a[0] == "landing") s(Res.string.msg_cabin_secure_landing) else s(Res.string.msg_cabin_secure_takeoff)
    }
}

@Composable
fun secureKindText(k: SecureKind): String = if (k == SecureKind.BEFORE_LANDING) s(Res.string.secure_landing) else s(Res.string.secure_takeoff)

@Composable
fun secureItemText(i: SecureItem): String = when (i) {
    SecureItem.BELTS -> s(Res.string.check_belts)
    SecureItem.UPRIGHT -> s(Res.string.check_upright)
    SecureItem.BINS -> s(Res.string.check_bins)
    SecureItem.LAVATORIES -> s(Res.string.check_lavatories)
    SecureItem.CARTS -> s(Res.string.check_carts)
    SecureItem.EQUIPMENT -> s(Res.string.check_equipment)
}

@Composable
fun equipmentText(e: Equipment): String = when (e) {
    Equipment.OXYGEN_BOTTLE -> s(Res.string.eq_oxygen)
    Equipment.FIRE_EXTINGUISHER -> s(Res.string.eq_extinguisher)
    Equipment.SMOKE_HOOD -> s(Res.string.eq_smoke_hood)
    Equipment.FLASHLIGHT -> s(Res.string.eq_flashlight)
    Equipment.DEMO_LIFE_VEST -> s(Res.string.eq_life_vest)
    Equipment.FIRST_AID_KIT -> s(Res.string.eq_first_aid)
    Equipment.DEFIBRILLATOR -> s(Res.string.eq_defibrillator)
    Equipment.MEGAPHONE -> s(Res.string.eq_megaphone)
}

/** Check-line items are seat numbers, bin ids, "Lav X", cart ids or equipment enum names. */
@Composable
fun checkItemText(item: String): String {
    val eq = Equipment.entries.firstOrNull { it.name == item }
    return when {
        eq != null -> equipmentText(eq)
        item.startsWith("Lav ") -> s(Res.string.place_lav, item.removePrefix("Lav "))
        item.startsWith("Cart ") -> s(Res.string.cart_name, item.removePrefix("Cart "))
        else -> item
    }
}

@Composable
fun activityText(a: Activity): String = when (a) {
    Activity.WATCHING -> s(Res.string.act_watching)
    Activity.SLEEPING -> s(Res.string.act_sleeping)
    Activity.READING -> s(Res.string.act_reading)
    Activity.EATING -> s(Res.string.act_eating)
    Activity.LAPTOP -> s(Res.string.act_laptop)
    Activity.PHONE -> s(Res.string.act_phone)
    Activity.RESTING -> s(Res.string.act_resting)
    Activity.AWAY -> s(Res.string.act_away)
}

@Composable
fun assistText(a: Assist): String = when (a) {
    Assist.WCHC -> s(Res.string.assist_wchc)
    Assist.WCHS -> s(Res.string.assist_wchs)
    Assist.BLND -> s(Res.string.assist_blnd)
    Assist.DEAF -> s(Res.string.assist_deaf)
    Assist.UMNR -> s(Res.string.assist_umnr)
    Assist.INF -> s(Res.string.assist_inf)
}

@Composable
fun levelText(l: TurbulenceLevel): String = when (l) {
    TurbulenceLevel.NONE -> s(Res.string.turb_none)
    TurbulenceLevel.LIGHT -> s(Res.string.turb_light)
    TurbulenceLevel.MODERATE -> s(Res.string.turb_moderate)
    TurbulenceLevel.SEVERE -> s(Res.string.turb_severe)
}

@Composable
fun planStepText(p: PlanStep): String = when (p) {
    is PlanStep.StopHotDrinks -> s(Res.string.plan_hot_drinks)
    is PlanStep.ReturnCart -> s(Res.string.plan_return_cart, cartName(p.cart), p.rows.toString(), formatMinSec(p.seconds))
    is PlanStep.ParkCart -> s(Res.string.plan_park_cart, cartName(p.cart), p.row.toString())
    is PlanStep.SignOn -> s(Res.string.plan_sign_on)
    is PlanStep.PassengersBelted -> s(Res.string.plan_belted, p.open.toString(), p.away.toString())
    is PlanStep.LavatoriesEmpty -> s(Res.string.plan_lavs, p.occupied.toString())
    is PlanStep.CrewSeated -> s(Res.string.plan_crew, p.seated.toString(), p.total.toString())
}

@Composable
fun cartName(id: String): String = s(Res.string.cart_name, id.removePrefix("Cart "))

@Composable
fun pocketText(k: PocketKind): String = when (k) {
    PocketKind.PHONE -> s(Res.string.pocket_phone)
    PocketKind.TABLET -> s(Res.string.pocket_tablet)
    PocketKind.PASSPORT -> s(Res.string.pocket_passport)
    PocketKind.BOOK -> s(Res.string.pocket_book)
    PocketKind.HEADPHONES -> s(Res.string.pocket_headphones)
    PocketKind.GLASSES -> s(Res.string.pocket_glasses)
    PocketKind.WALLET -> s(Res.string.pocket_wallet)
    PocketKind.WATER_BOTTLE -> s(Res.string.pocket_bottle)
}

@Composable
fun leftStateText(st: LeftState): String = when (st) {
    LeftState.LEFT -> s(Res.string.left_left)
    LeftState.COMING_BACK -> s(Res.string.left_coming_back)
    LeftState.RETURNED -> s(Res.string.left_returned)
    LeftState.LOST_AND_FOUND -> s(Res.string.left_lost_found)
}

@Composable
fun channelText(c: Channel): String = when (c) {
    Channel.APP -> s(Res.string.channel_app)
    Channel.SMS -> s(Res.string.channel_sms)
    Channel.CALL -> s(Res.string.channel_call)
}

@Composable
fun cleaningText(t: CleaningTask): String = when (t) {
    CleaningTask.CONTACT_ZONE -> s(Res.string.clean_contact)
    CleaningTask.LAVATORIES -> s(Res.string.clean_lavs)
    CleaningTask.USED_SEATS -> s(Res.string.clean_used)
    CleaningTask.UNUSED_SEATS -> s(Res.string.clean_unused)
}

@Composable
fun strategyText(st: Strategy): String = when (st) {
    Strategy.NEAREST -> s(Res.string.strategy_nearest)
    Strategy.BALANCED -> s(Res.string.strategy_balanced)
    Strategy.LIVE -> s(Res.string.strategy_live)
}

@Composable
fun scenarioText(sc: Scenario): String = when (sc) {
    Scenario.ALL_DOORS -> s(Res.string.scenario_all)
    Scenario.RIGHT_SIDE_FIRE -> s(Res.string.scenario_right)
    Scenario.L2_R3_BLOCKED -> s(Res.string.scenario_l2r3)
    Scenario.RIGHT_FIRE_L2_SLIDE_FAILS -> s(Res.string.scenario_fail)
}

@Composable
fun helpText(h: HelpKind): String = when (h) {
    HelpKind.MEDICAL -> s(Res.string.help_medical)
    HelpKind.SMOKE -> s(Res.string.help_smoke)
    HelpKind.OTHER -> s(Res.string.help_other)
}

/** Demo clock: the demo starts at 02:00 and runs 20 times faster than a real flight. */
fun clock(ms: Long): String {
    val min = (2 * 60 + ms * 20 / 60_000) % (24 * 60)
    return "${(min / 60).toString().padStart(2, '0')}:${(min % 60).toString().padStart(2, '0')}"
}

@Composable
fun cabinClassText(c: io.github.cabinguard.core.cabin.CabinClass): String = when (c) {
    io.github.cabinguard.core.cabin.CabinClass.BUSINESS -> s(Res.string.class_business)
    io.github.cabinguard.core.cabin.CabinClass.PREMIUM -> s(Res.string.class_premium)
    io.github.cabinguard.core.cabin.CabinClass.ECONOMY -> s(Res.string.class_economy)
}

@Composable
fun viewText(v: io.github.cabinguard.core.twin.TwinView): String = when (v) {
    io.github.cabinguard.core.twin.TwinView.ORBIT -> s(Res.string.view_orbit)
    io.github.cabinguard.core.twin.TwinView.TOP -> s(Res.string.view_top)
    io.github.cabinguard.core.twin.TwinView.SIDE -> s(Res.string.view_side)
}
