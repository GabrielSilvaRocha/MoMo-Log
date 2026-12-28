package br.com.mo2log.mobile.wear

import br.com.mo2log.mobile.watch.Mo2WatchExercise
import br.com.mo2log.mobile.watch.Mo2WatchSet
import br.com.mo2log.mobile.watch.Mo2WatchState
import br.com.mo2log.mobile.watch.Mo2WatchSummary
import br.com.mo2log.mobile.watch.Mo2WatchWorkout
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchRulesTest {
    private val exercise = Mo2WatchExercise("Supino reto", listOf(Mo2WatchSet("40", "8", true), Mo2WatchSet("42.5", "8", false)))
    private val workout = Mo2WatchWorkout("a", "Empurrar", 0, listOf(exercise), inProgress = true, askEffort = false)
    private val state = Mo2WatchState("2026-12-29", "Terça", emptyList(), workout = workout)

    private fun screen(page: WatchPage, state: Mo2WatchState? = this.state, reachable: Boolean? = true, now: Long = 100L) =
        WatchRules.screen(page, state, "2026-12-29", reachable, now)

    @Test
    fun screenFollowsThePhone() {
        assertEquals(WatchScreen.Home, screen(WatchPage.Home))
        assertEquals(WatchScreen.Series, screen(WatchPage.Workout))
        assertEquals(WatchScreen.Rest, screen(WatchPage.Workout, state.copy(restEndAt = 200L)))
        assertEquals(WatchScreen.Series, screen(WatchPage.Workout, state.copy(restEndAt = 200L), now = 200L))
        assertEquals(WatchScreen.Effort, screen(WatchPage.Workout, state.copy(restEndAt = 200L, workout = workout.copy(askEffort = true))))
        assertEquals(WatchScreen.Exercises, screen(WatchPage.Exercises, state.copy(restEndAt = 200L)))
        assertEquals(WatchScreen.Summary, screen(WatchPage.Workout, state.copy(workout = null, summary = Mo2WatchSummary("a", 14, 3000L))))
        assertEquals(WatchScreen.Home, screen(WatchPage.Workout, state.copy(workout = null)))
    }

    @Test
    fun adjustingEndsWhenThePhoneCompletesTheLastSet() {
        assertEquals(WatchScreen.Adjust, screen(WatchPage.AdjustLoad))
        val done = workout.copy(exercises = listOf(exercise.copy(sets = exercise.sets.map { it.copy(done = true) })))
        assertEquals(WatchScreen.Series, screen(WatchPage.AdjustLoad, state.copy(workout = done)))
    }

    @Test
    fun farPhoneKeepsOnlyTheRunningRest() {
        assertEquals(WatchScreen.Offline, screen(WatchPage.Workout, reachable = false))
        assertEquals(WatchScreen.Rest, screen(WatchPage.Workout, state.copy(restEndAt = 200L), reachable = false))
        assertEquals(WatchScreen.Offline, screen(WatchPage.Home, null, reachable = false))
    }

    @Test
    fun yesterdaysStateIsNotShown() {
        assertEquals(WatchScreen.Loading, screen(WatchPage.Workout, state.copy(day = "2026-12-28")))
        assertEquals(WatchScreen.Loading, screen(WatchPage.Home, null, reachable = null))
    }

    @Test
    fun loadWalksThroughTheGymWeightsWhenKnown() {
        val gym = exercise.copy(weights = listOf(10.0, 12.5, 20.0))
        assertEquals(12.5, WatchRules.nextLoad(gym, 10.0, 1, 1.0), 0.0)
        assertEquals(20.0, WatchRules.nextLoad(gym, 20.0, 1, 1.0), 0.0)
        assertEquals(12.5, WatchRules.nextLoad(gym, 15.0, -1, 1.0), 0.0)
        assertEquals(41.0, WatchRules.nextLoad(exercise, 40.0, 1, 1.0), 0.0)
        assertEquals(0.0, WatchRules.nextLoad(exercise, 0.0, -1, 1.0), 0.0)
        assertEquals(1.0, WatchRules.nextReps(1.0, -1), 0.0)
    }

    @Test
    fun numbersAreReadableAndStoredLikeThePhone() {
        assertEquals("42,5", WatchRules.display(WatchRules.number("42.5")))
        assertEquals("42.5", WatchRules.stored(WatchRules.number("42,5")))
        assertEquals("100", WatchRules.stored(100.0))
        assertEquals("1.25", WatchRules.stored(1.25))
        assertEquals("Série 2 · 42,5 kg × 8", WatchRules.setLine(exercise))
        assertEquals("1:14", WatchRules.countdown(73_200L))
        assertEquals("0:00", WatchRules.countdown(0L))
    }
}
