package br.com.mo2log.mobile.wear

import br.com.mo2log.mobile.watch.Mo2WatchActiveRun
import br.com.mo2log.mobile.watch.Mo2WatchExercise
import br.com.mo2log.mobile.watch.Mo2WatchRun
import br.com.mo2log.mobile.watch.Mo2WatchRunSummary
import br.com.mo2log.mobile.watch.Mo2WatchSet
import br.com.mo2log.mobile.watch.Mo2WatchStage
import br.com.mo2log.mobile.watch.Mo2WatchState
import br.com.mo2log.mobile.watch.Mo2WatchSummary
import br.com.mo2log.mobile.watch.Mo2WatchWorkout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    /** Duas etapas de 6 minutos; largada em 10 s. */
    private val stages = listOf(Mo2WatchStage("Leve", 0.9, 9.0), Mo2WatchStage("Forte", 1.0, 10.0))
    private val run = Mo2WatchActiveRun("r", "Rodagem", stages, 0, startAt = 10_000L, stageEndAt = 370_000L, paused = false, leftMillis = 0L)
    private val running = Mo2WatchState("2026-12-29", "Terça", emptyList(), run = Mo2WatchRun("r", "Rodagem", stages, false), activeRun = run)

    @Test
    fun runScreensFollowTheClock() {
        assertEquals(WatchScreen.RunReady, screen(WatchPage.Run, running.copy(activeRun = null)))
        assertEquals(WatchScreen.RunCountdown, screen(WatchPage.Run, running, now = 5_000L))
        assertEquals(WatchScreen.RunStage, screen(WatchPage.Run, running, now = 10_000L))
        assertEquals(WatchScreen.RunControls, screen(WatchPage.RunControls, running, now = 10_000L))
        assertEquals(WatchScreen.RunPaused, screen(WatchPage.Run, running.copy(activeRun = run.copy(paused = true, leftMillis = 9L)), now = 10_000L))
        val done = running.copy(activeRun = null, run = running.run!!.copy(done = true), runSummary = Mo2WatchRunSummary(1.9, 720L))
        assertEquals(WatchScreen.RunSummary, screen(WatchPage.Run, done))
        assertEquals(WatchScreen.Home, screen(WatchPage.Home, running, now = 10_000L))
    }

    @Test
    fun theWatchKeepsCountingWithThePhoneFar() {
        assertEquals(WatchScreen.RunStage, screen(WatchPage.RunControls, running, reachable = false, now = 20_000L))
        assertEquals(RunNow(0, 360_000L, 360_000L), WatchRules.runNow(run, 10_000L))
        assertEquals(RunNow(1, 359_000L, 360_000L), WatchRules.runNow(run, 371_000L))
        assertEquals(RunNow(1, 0L, 360_000L, finished = true), WatchRules.runNow(run, 730_000L))
    }

    @Test
    fun eachStageVibratesOnce() {
        assertNull(WatchRules.cue(running, 9_999L))
        assertEquals(CueKind.RunStart, WatchRules.cue(running, 10_000L)!!.kind)
        val byWatch = WatchRules.cue(running, 370_000L)!!
        val byPhone = WatchRules.cue(running.copy(activeRun = run.copy(stage = 1, stageEndAt = 730_500L)), 370_600L)!!
        assertEquals(CueKind.Stage, byWatch.kind)
        assertEquals(byWatch, byPhone)
        assertNull(WatchRules.cue(running, 500_000L))
        assertEquals(10_000L, WatchRules.nextCueAt(running, 5_000L))
        assertEquals(370_000L, WatchRules.nextCueAt(running, 10_000L))
        assertEquals(730_000L, WatchRules.nextCueAt(running, 370_000L))
        assertNull(WatchRules.nextCueAt(running, 730_000L))
    }

    @Test
    fun theEndVibratesOnceNoMatterWhoNoticesFirst() {
        val saved = running.copy(activeRun = null, runSummary = Mo2WatchRunSummary(1.9, 720L))
        assertEquals(WatchRules.cue(running, 730_000L), WatchRules.endedCue(running, saved, 730_300L))
        assertNull(WatchRules.endedCue(running, running.copy(activeRun = null), 50_000L))
        val resting = state.copy(restEndAt = 100_000L)
        assertEquals(WatchRules.cue(resting, 100_000L), WatchRules.endedCue(resting, state, 99_500L))
        assertNull(WatchRules.endedCue(resting, state, 50_000L))
    }

    @Test
    fun aRunCrossesMidnight() {
        assertEquals(WatchScreen.RunStage, screen(WatchPage.Run, running.copy(day = "2026-12-28"), now = 20_000L))
        assertEquals(WatchScreen.Loading, screen(WatchPage.Run, running.copy(day = "2026-12-28"), now = 800_000L))
    }

    @Test
    fun runNumbersMatchThePhone() {
        assertEquals("6:40", WatchRules.pace(9.0))
        assertEquals(9.1, WatchRules.nextSpeed(9.0, 1), 0.0)
        assertEquals(18.0, WatchRules.nextSpeed(18.0, 1), 0.0)
        assertEquals("Leve · 1 de 2", WatchRules.stageLine(run, 0))
        assertEquals("1:02:05", WatchRules.duration(3725L))
        assertEquals("8,50 km", WatchRules.km(8.5))
    }

    @Test
    fun theClockCorrectsOnlyWhatIsProven() {
        val clock = PhoneClock()
        clock.received("", sentAt = 10_000L, receivedAt = 10_800L)
        assertEquals(0L, clock.offset)
        // Relogio 10 s atrasado: o envio parece chegar antes de sair.
        clock.received("", sentAt = 20_000L, receivedAt = 10_200L)
        assertEquals(-9_800L, clock.offset)
        // Relogio 10 s adiantado: so a resposta a um toque prova.
        clock.received("", sentAt = 30_000L, receivedAt = 40_300L)
        assertEquals(-9_800L, clock.offset)
        clock.asked("a", 41_000L)
        clock.received("a", sentAt = 31_200L, receivedAt = 41_500L)
        assertEquals(9_800L, clock.offset)
        // Os dois acertaram a hora.
        clock.asked("b", 50_000L)
        clock.received("b", sentAt = 50_100L, receivedAt = 50_300L)
        assertEquals(0L, clock.offset)
        clock.received("", sentAt = 0L, receivedAt = 50_300L)
        assertEquals(0L, clock.offset)
    }
}
