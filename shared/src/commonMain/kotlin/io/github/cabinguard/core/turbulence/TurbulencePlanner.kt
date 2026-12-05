package io.github.cabinguard.core.turbulence

import kotlin.math.ceil

/** A service cart as the planner sees it. [rowsToGalley] is the distance back to the nearest galley. */
data class CartState(val id: String, val inAisle: Boolean, val row: Int, val rowsToGalley: Double, val returning: Boolean = false)

sealed interface PlanStep {
    val done: Boolean

    data class StopHotDrinks(override val done: Boolean) : PlanStep

    /** There is time: push the cart back to the galley and latch it. */
    data class ReturnCart(val cart: String, val rows: Int, val seconds: Double, val spareSeconds: Double, override val done: Boolean = false) : PlanStep

    /** No time: brakes on where it stands, crew sit within [Planner.CART_ROWS] rows of it. */
    data class ParkCart(val cart: String, val row: Int, override val done: Boolean) : PlanStep

    data class SignOn(override val done: Boolean) : PlanStep

    data class PassengersBelted(val open: Int, val away: Int, override val done: Boolean) : PlanStep

    data class LavatoriesEmpty(val occupied: Int, override val done: Boolean) : PlanStep

    data class CrewSeated(val seated: Int, val total: Int, override val done: Boolean) : PlanStep
}

data class TurbulencePlan(
    /** Seconds until the forecast onset. */
    val leadSeconds: Double,
    /** Seconds the cabin needs to be secure, including the safety margin. */
    val needSeconds: Double,
    val steps: List<PlanStep>,
) {
    val fits: Boolean get() = needSeconds <= leadSeconds
    val doneCount: Int get() = steps.count { it.done }
    val secure: Boolean get() = steps.all { it.done }
}

/**
 * Compares the time it takes to secure the cabin with the time left before forecast turbulence, and decides cart by
 * cart whether to bring it back or brake it where it stands. Times are demo seconds (the demo runs faster than life).
 */
object Planner {
    const val RETURN_S_PER_ROW = 0.9
    const val LATCH_S = 2.0
    const val WALK_BACK_S = 1.5
    const val SIT_S = 2.0
    const val MARGIN_S = 3.0
    /** FAA guidance: crew no more than three rows from a cart left in the aisle. */
    const val CART_ROWS = 3

    fun returnSeconds(c: CartState): Double = c.rowsToGalley * RETURN_S_PER_ROW + LATCH_S

    fun plan(
        leadSeconds: Double,
        carts: List<CartState>,
        hotDrinks: Boolean,
        signOn: Boolean,
        beltsOpen: Int,
        notSeated: Int,
        lavatoriesOccupied: Int,
        crewSeated: Int,
        crewTotal: Int,
        urgent: Boolean = false,
        parkedCarts: Set<String> = emptySet(),
    ): TurbulencePlan {
        val steps = mutableListOf<PlanStep>()
        var need = WALK_BACK_S + SIT_S + MARGIN_S
        if (hotDrinks || carts.any { it.inAisle }) steps += PlanStep.StopHotDrinks(done = !hotDrinks)
        for (c in carts.filter { it.inAisle }) {
            val back = returnSeconds(c) + WALK_BACK_S + SIT_S + MARGIN_S
            if (c.returning || (!urgent && back <= leadSeconds)) {
                steps += PlanStep.ReturnCart(c.id, ceil(c.rowsToGalley).toInt(), returnSeconds(c), leadSeconds - back + MARGIN_S)
                need = maxOf(need, back)
            } else {
                steps += PlanStep.ParkCart(c.id, c.row, done = c.id in parkedCarts)
            }
        }
        steps += PlanStep.SignOn(signOn)
        steps += PlanStep.PassengersBelted(beltsOpen, notSeated, signOn && beltsOpen == 0 && notSeated == 0)
        steps += PlanStep.LavatoriesEmpty(lavatoriesOccupied, lavatoriesOccupied == 0)
        steps += PlanStep.CrewSeated(crewSeated, crewTotal, crewSeated == crewTotal)
        return TurbulencePlan(leadSeconds, need, steps)
    }
}
