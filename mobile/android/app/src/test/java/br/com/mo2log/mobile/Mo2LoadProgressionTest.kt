package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Mo2LoadProgressionTest {
    private val step: (Double) -> Double = { load -> if (load < 40.0) 2.5 else 5.0 }

    private fun decide(vararg sets: Mo2LoadSet, available: List<Double>? = null) =
        Mo2LoadProgression.decide(sets.toList(), 8, 12, available, step)

    private fun set(load: Double, reps: Int, reserve: Int?) =
        Mo2LoadSet(load, reps, reserve?.let(Mo2LoadProgression::rpeForReserve))

    @Test
    fun raisesLoadAtTheTopOfTheRangeWithTwoRepsLeft() {
        val decision = decide(set(50.0, 12, 2), set(50.0, 12, 2))
        assertEquals(Mo2LoadMove.Up, decision.move)
        assertEquals(55.0, decision.nextLoad, 0.0)
    }

    @Test
    fun raisesLoadBeforeTheTopWhenThereIsPlentyLeft() {
        assertEquals(Mo2LoadMove.Up, decide(set(50.0, 10, 4)).move)
        assertEquals(Mo2LoadMove.Hold, decide(set(50.0, 9, 4)).move)
    }

    @Test
    fun holdsWhileRepsAreStillInsideTheRange() {
        assertEquals(Mo2LoadMove.Hold, decide(set(20.0, 12, 2), set(20.0, 11, 2)).move)
        assertEquals(Mo2LoadMove.HoldHard, decide(set(20.0, 12, 1)).move)
    }

    @Test
    fun lowersLoadOnFailureOrBelowTheRange() {
        assertEquals(17.5, decide(set(20.0, 12, 0)).nextLoad, 0.0)
        assertEquals(Mo2LoadMove.Down, decide(set(20.0, 7, null)).move)
    }

    @Test
    fun asksForEffortInsteadOfGuessing() {
        val decision = decide(set(20.0, 12, null))
        assertEquals(Mo2LoadMove.NoEffort, decision.move)
        assertEquals(20.0, decision.nextLoad, 0.0)
    }

    @Test
    fun ignoresWarmUpSets() {
        assertEquals(Mo2LoadMove.Up, decide(set(30.0, 5, 2), set(50.0, 12, 2)).move)
    }

    @Test
    fun usesTheNextAvailableWeight() {
        val weights = listOf(18.0, 20.0, 22.0)
        assertEquals(22.0, decide(set(20.0, 12, 2), available = weights).nextLoad, 0.0)
        assertEquals(18.0, decide(set(20.0, 7, 0), available = weights).nextLoad, 0.0)
        assertEquals(Mo2LoadMove.TopWeight, decide(set(22.0, 12, 2), available = weights).move)
    }

    @Test
    fun handlesMissingLoad() {
        assertEquals(Mo2LoadMove.NoLoad, decide(set(0.0, 12, 2)).move)
    }

    @Test
    fun ignoresTheEffortOldVersionsWroteByThemselves() {
        val note = Mo2LoadProgression.ChecklistNote
        assertNull(Mo2LoadProgression.reportedRpe(note, 2, 8.0, informed = false))
        assertEquals(8.0, Mo2LoadProgression.reportedRpe(note, 2, 8.0, informed = true)!!, 0.0)
        assertEquals(7.0, Mo2LoadProgression.reportedRpe(note, 3, 8.0, informed = false)!!, 0.0)
        assertEquals(9.0, Mo2LoadProgression.reportedRpe(note, 2, 9.0, informed = false)!!, 0.0)
        assertEquals(8.0, Mo2LoadProgression.reportedRpe("Catálogo: agachamento", 2, 8.0, informed = false)!!, 0.0)
        assertNull(Mo2LoadProgression.reportedRpe(note, null, null, informed = false))
    }

    private fun last(vararg reps: Int, rpe: Double?) = reps.map { Mo2LoadSet(20.0, it, rpe) }

    @Test
    fun repGoalsStartFromTheLastWorkout() {
        assertEquals(listOf(11, 11, 9), Mo2LoadProgression.repGoals(last(10, 10, 8, rpe = 8.0), List(3) { 20.0 }, 8) { 12 })
        // Sem folga informada, ou com uma so, repete.
        assertEquals(listOf(10, 10, 8), Mo2LoadProgression.repGoals(last(10, 10, 8, rpe = null), List(3) { 20.0 }, 8) { 12 })
        assertEquals(listOf(10, 10, 8), Mo2LoadProgression.repGoals(last(10, 10, 8, rpe = 9.0), List(3) { 20.0 }, 8) { 12 })
    }

    @Test
    fun repGoalsStayInsideTheRangeAndFollowTheLoad() {
        assertEquals(listOf(12, 8), Mo2LoadProgression.repGoals(last(12, 5, rpe = 7.0), List(2) { 20.0 }, 8) { 12 })
        assertEquals(listOf(8, 8), Mo2LoadProgression.repGoals(last(12, 12, rpe = 7.0), List(2) { 22.0 }, 8) { 12 })
        assertEquals(listOf(12, 11), Mo2LoadProgression.repGoals(last(12, 11, rpe = 10.0), List(2) { 18.0 }, 8) { 12 })
        assertEquals(listOf(10, 10, 10), Mo2LoadProgression.repGoals(last(10, rpe = null), List(3) { 20.0 }, 8) { 12 })
        assertEquals(listOf(8, 8), Mo2LoadProgression.repGoals(emptyList(), List(2) { 0.0 }, 8) { 12 })
    }

    @Test
    fun setsAreDescribedWithTheLoadOnlyOnce() {
        val kg = { value: Double -> value.toInt().toString() + " kg" }
        assertEquals("10, 10 e 8 com 20 kg", Mo2LoadProgression.setsLabel(last(10, 10, 8, rpe = null), kg))
        assertEquals("12 com 10 kg e 8 com 20 kg", Mo2LoadProgression.setsLabel(listOf(Mo2LoadSet(10.0, 12, null), Mo2LoadSet(20.0, 8, null)), kg))
        assertEquals("15 repetições", Mo2LoadProgression.setsLabel(listOf(Mo2LoadSet(0.0, 15, null)), kg))
    }

    private val farWeights = listOf(20.0, 25.0, 30.0)

    @Test
    fun aBigJumpAsksForMoreRepsFirst() {
        val decision = decide(set(20.0, 12, 2), set(20.0, 12, 2), available = farWeights)
        assertEquals(Mo2LoadMove.MoreReps, decision.move)
        assertEquals(20.0, decision.nextLoad, 0.0)
        assertEquals(15, Mo2LoadProgression.topReps(20.0, 12, farWeights, step))
        assertEquals(12, Mo2LoadProgression.topReps(30.0, 12, farWeights, step))
        assertEquals(12, Mo2LoadProgression.topReps(50.0, 12, null, step))
        assertEquals(12, Mo2LoadProgression.topReps(0.0, 12, null, step))
    }

    @Test
    fun aBigJumpGoesUpOneSetAtATime() {
        val first = decide(set(20.0, 15, 2), set(20.0, 15, 2), set(20.0, 15, 2), available = farWeights)
        assertEquals(Mo2LoadMove.FirstSet, first.move)
        assertEquals(listOf(25.0, 20.0, 20.0), List(3, first::loadFor))

        val second = decide(set(25.0, 8, 2), set(20.0, 15, 2), set(20.0, 14, 2), available = farWeights)
        assertEquals(Mo2LoadMove.NextSet, second.move)
        assertEquals(listOf(25.0, 25.0, 20.0), List(3, second::loadFor))

        val third = decide(set(25.0, 9, 2), set(25.0, 8, 2), set(20.0, 14, 2), available = farWeights)
        assertEquals(listOf(25.0, 25.0, 25.0), List(3, third::loadFor))
    }

    @Test
    fun theFirstHeavySetDecidesIfTheOthersFollow() {
        val failed = decide(set(25.0, 6, 2), set(20.0, 15, 2), set(20.0, 14, 2), available = farWeights)
        assertEquals(Mo2LoadMove.Down, failed.move)
        assertEquals(listOf(20.0, 20.0, 20.0), List(3, failed::loadFor))

        val sets = listOf(set(25.0, 6, 1), set(20.0, 15, 1), set(20.0, 14, 1))
        assertEquals(listOf(15, 15, 14), Mo2LoadProgression.repGoals(sets, List(3) { 20.0 }, 8) { 15 })

        val unknown = decide(set(25.0, 8, null), set(20.0, 15, null), available = farWeights)
        assertEquals(Mo2LoadMove.NoEffort, unknown.move)
        assertEquals(listOf(25.0, 20.0), List(2, unknown::loadFor))
        assertEquals(Mo2LoadMove.HoldHard, decide(set(25.0, 8, 0), set(20.0, 15, 0), available = farWeights).move)
    }

    @Test
    fun otherLoadPatternsAreNotAPartialRaise() {
        fun raised(vararg loads: Double) = Mo2LoadProgression.raisedSets(loads.map { Mo2LoadSet(it, 10, null) }, farWeights, step)
        assertEquals(1, raised(25.0, 20.0, 20.0))
        assertEquals(0, raised(20.0, 25.0, 25.0))
        assertEquals(0, raised(30.0, 20.0, 20.0))
        assertEquals(0, raised(30.0, 25.0, 20.0))
        assertEquals(0, raised(20.0, 20.0))
        assertEquals(0, raised(25.0))
    }
}
