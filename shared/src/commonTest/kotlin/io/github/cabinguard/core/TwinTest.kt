package io.github.cabinguard.core

import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.DemoFlight
import io.github.cabinguard.core.twin.Beam
import io.github.cabinguard.core.twin.Polygon
import io.github.cabinguard.core.twin.Projector
import io.github.cabinguard.core.twin.TwinCamera
import io.github.cabinguard.core.twin.TwinLabels
import io.github.cabinguard.core.twin.TwinLayer
import io.github.cabinguard.core.twin.TwinRenderer
import io.github.cabinguard.core.twin.TwinView
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TwinTest {
    private val labels = TwinLabels({ it.name }, { "LAV $it" })

    @Test
    fun theCameraTargetIsTheMiddleOfTheScreen() {
        val cam = TwinCamera().apply { settle(1200f, 700f) }
        val p = assertNotNull(Projector(cam, 1200f, 700f).p(cam.tx, cam.ty, cam.tz))
        assertTrue(abs(p.x - 600f) < 0.01f && abs(p.y - 350f) < 0.01f)
    }

    @Test
    fun pointsBehindTheCameraAreNotDrawn() {
        val cam = TwinCamera().apply { settle(1200f, 700f) }
        val pr = Projector(cam, 1200f, 700f)
        // Twice as far from the target as the camera, on the camera's side: behind it.
        assertNull(pr.p(2 * pr.cx - cam.tx, 2 * pr.cy - cam.ty, 2 * pr.cz - cam.tz))
    }

    @Test
    fun everySeatCanBeTappedFromAbove() {
        val r = TwinRenderer()
        r.camera.setView(TwinView.TOP)
        val f = r.frame(DemoFlight().snapshot(), 1600f, 900f, 0.0, 0.0, TwinLayer.BELTS, null, labels)
        assertEquals(A350.seats.size, f.hits.size)
        val seat = SeatId.parse("34B")!!
        val hit = f.hits.first { it.seat == seat }
        assertEquals(seat, f.seatAt(hit.x, hit.y, radius = 3f))
    }

    @Test
    fun anOverheatingPhoneGetsABeam() {
        val flight = DemoFlight()
        flight.jumpTo(Chapter.PHONE_HEAT)
        repeat(300) { flight.advance(100) } // 30 s: the overheat alert is open
        val f = TwinRenderer().frame(flight.snapshot(), 1600f, 900f, 1.0, 0.0, TwinLayer.HEAT, null, labels)
        assertTrue(f.prims.any { it is Beam })
    }

    @Test
    fun theSlidesAreOutDuringTheEvacuation() {
        val flight = DemoFlight()
        flight.jumpTo(Chapter.EVACUATION)
        repeat(400) { flight.advance(100) }
        val s = flight.snapshot()
        assertNotNull(s.evacuation)
        val f = TwinRenderer().frame(s, 1600f, 900f, 1.0, 0.0, TwinLayer.EXITS, null, labels)
        val slides = f.prims.count { it is Polygon && it.fill?.let { c -> c.r == 240 && c.g == 200 } == true }
        assertEquals(8 - s.evacuation!!.blocked.size, slides)
    }

    @Test
    fun flyingToASeatEndsCloseToIt() {
        val r = TwinRenderer()
        val seat = A350.seat(SeatId.parse("46D")!!)
        r.camera.flyTo(seat.x, seat.y)
        repeat(120) { r.camera.step(1.0 / 30, 1200f, 700f) }
        assertTrue(abs(r.camera.tx - seat.x) < 0.05 && abs(r.camera.ty - seat.y * 0.5) < 0.05)
        assertTrue(abs(r.camera.dist - 30.0) < 0.5)
    }
}
