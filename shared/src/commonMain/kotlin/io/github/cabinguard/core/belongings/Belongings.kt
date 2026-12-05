package io.github.cabinguard.core.belongings

import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.util.stableHash

enum class PocketKind { PHONE, TABLET, PASSPORT, BOOK, HEADPHONES, GLASSES, WALLET, WATER_BOTTLE }

/** Something in a seat-back pocket, found by the pocket's pressure pad. */
data class PocketItem(val seat: SeatId, val kind: PocketKind)

/** A cabin bag in an overhead bin. [tag] is the QR + RFID tag printed at the gate with the owner's seat, if any. */
data class CabinBag(val tag: String?, val owner: SeatId, val bin: String)

enum class LeftWhere { SEAT_POCKET, OVERHEAD_BIN }

enum class LeftState {
    /** Owner gone, item still on board. */
    LEFT,

    /** Owner answered and is walking back to the door. */
    COMING_BACK,

    /** Crew handed it over at the door. */
    RETURNED,

    /** Owner did not answer in time, or nobody knows whose it is. */
    LOST_AND_FOUND,
}

enum class Channel { APP, SMS, CALL }

data class ContactAttempt(val channel: Channel, val atMs: Long)

data class LeftItem(
    val id: String,
    val where: LeftWhere,
    /** Seat number for a pocket, bin id for a bag. */
    val location: String,
    val owner: SeatId?,
    val pocket: PocketKind? = null,
    val bagTag: String? = null,
    /** True when the bag was not in the bin above its owner: the bin's tag reader still knew whose it was. */
    val wrongBin: Boolean = false,
    /** Door the owner left by: the crew at that door collects it. */
    val exitDoor: String?,
    val leftAtMs: Long,
    val state: LeftState = LeftState.LEFT,
    val collected: Boolean = false,
    val contacts: List<ContactAttempt> = emptyList(),
    val reference: String? = null,
)

/**
 * Notices items left behind while passengers leave, works out whose they are, and contacts the owner:
 * app first, then a text message, then a phone call. Unanswered or unknown items go to lost and found with a
 * reference number the owner can quote.
 */
class BelongingsTracker(private val pockets: List<PocketItem>, private val bags: List<CabinBag>) {
    private val items = linkedMapOf<String, LeftItem>()
    private val taken = mutableSetOf<String>()

    val left: List<LeftItem> get() = items.values.toList()

    /** Before landing: who still has something in their pocket, so their phone can remind them. */
    fun remindersFor(onBoard: Set<SeatId>): List<SeatId> = pockets.map { it.seat }.filter { it in onBoard }.distinct()

    /** The owner took their pocket item or bag with them. */
    fun take(key: String) {
        taken += key
    }

    /** The owner took their cabin bags with them. */
    fun takeBagsOf(owner: SeatId) {
        for (b in bags.filter { it.owner == owner }) taken += if (b.tag != null) "B-${b.tag}" else "B-untagged-${b.bin}-${b.owner}"
    }

    /** A passenger walked out of [door]. Anything they left is now a left item. */
    fun ownerLeft(owner: SeatId, door: String, nowMs: Long) {
        for (p in pockets.filter { it.seat == owner }) {
            val id = "P-${p.seat}"
            if (id in taken || id in items) continue
            items[id] = LeftItem(id, LeftWhere.SEAT_POCKET, p.seat.toString(), owner, pocket = p.kind, exitDoor = door, leftAtMs = nowMs)
        }
        for (b in bags.filter { it.owner == owner && it.tag != null }) {
            val id = "B-${b.tag}"
            if (id in taken || id in items) continue
            val wrong = A350.binFor(owner)?.id != b.bin
            items[id] = LeftItem(id, LeftWhere.OVERHEAD_BIN, b.bin, owner, bagTag = b.tag, wrongBin = wrong, exitDoor = door, leftAtMs = nowMs)
        }
    }

    /** The cabin is empty: bags without a tag cannot be traced to anyone. */
    fun cabinEmpty(nowMs: Long) {
        for (b in bags.filter { it.tag == null }) {
            val id = "B-untagged-${b.bin}-${b.owner}"
            if (id in taken || id in items) continue
            items[id] = LeftItem(id, LeftWhere.OVERHEAD_BIN, b.bin, null, exitDoor = null, leftAtMs = nowMs, state = LeftState.LOST_AND_FOUND, reference = reference(id))
        }
    }

    /**
     * Moves the contact plan along. [answers] decides, per item, whether the owner responds to a channel
     * (in the demo it comes from a stable hash; in service, from the owner's reply).
     */
    fun step(nowMs: Long, answers: (LeftItem, Channel) -> Boolean = { item, ch -> defaultAnswer(item, ch) }) {
        for ((id, it) in items.toList()) {
            if (it.state != LeftState.LEFT) continue
            val since = nowMs - it.leftAtMs
            val next = when {
                it.contacts.none { c -> c.channel == Channel.APP } -> Channel.APP
                since >= SMS_AFTER_MS && it.contacts.none { c -> c.channel == Channel.SMS } -> Channel.SMS
                since >= CALL_AFTER_MS && it.contacts.none { c -> c.channel == Channel.CALL } -> Channel.CALL
                else -> null
            }
            if (next != null) {
                val withContact = it.copy(contacts = it.contacts + ContactAttempt(next, nowMs))
                items[id] = if (answers(withContact, next)) withContact.copy(state = LeftState.COMING_BACK) else withContact
            } else if (since >= GIVE_UP_AFTER_MS) {
                items[id] = it.copy(state = LeftState.LOST_AND_FOUND, reference = reference(id))
            }
        }
    }

    /** Crew picked the item up so it is ready at the door. */
    fun collect(id: String) {
        items[id]?.let { items[id] = it.copy(collected = true) }
    }

    /** Owner is back at the door and gets the item. */
    fun handOver(id: String) {
        items[id]?.let { if (it.state == LeftState.COMING_BACK || it.state == LeftState.LEFT) items[id] = it.copy(state = LeftState.RETURNED, collected = true) }
    }

    companion object {
        const val SMS_AFTER_MS = 6_000L
        const val CALL_AFTER_MS = 14_000L
        const val GIVE_UP_AFTER_MS = 24_000L

        fun reference(id: String): String = "LF-${(stableHash(id) % 90_000 + 10_000)}"

        /** Demo behaviour: most owners react to the app or the text; a few never answer. */
        fun defaultAnswer(item: LeftItem, ch: Channel): Boolean {
            val h = stableHash(item.id) % 10
            return when (ch) {
                Channel.APP -> h < 3
                Channel.SMS -> h < 6
                Channel.CALL -> h < 8
            }
        }
    }
}
