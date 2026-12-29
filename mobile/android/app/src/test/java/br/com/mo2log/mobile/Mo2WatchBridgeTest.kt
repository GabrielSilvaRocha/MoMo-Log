package br.com.mo2log.mobile

import br.com.mo2log.mobile.watch.Mo2WatchCommand
import br.com.mo2log.mobile.watch.Mo2WatchCommand.Type
import br.com.mo2log.mobile.watch.Mo2WatchState
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar

class Mo2WatchBridgeTest {
    private val prefs = FakePreferences()
    private var clock = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 28, 12, 0, 0) }.timeInMillis
    private val cues = object : Mo2TrainingCues {
        override fun say(text: String) = Unit
        override fun restFinished() = Unit
        override fun cancelRestAlert() = Unit
    }
    private val session = newSession()
    private val bridge = Mo2WatchBridge(session)
    private var ids = 0

    private fun newSession() = Mo2TrainingSession(prefs, { catalogJson }, cues) { clock }.also { it.restoreSelection() }

    private fun logs() = JSONArray(prefs.getString("set_logs", "[]"))

    private fun send(
        type: Type, exercise: Int = -1, set: Int = -1, value: Int = 0, load: String = "20", reps: String = "10",
        plan: String = session.currentPlan().id, id: String = "c" + ids++, day: String = session.dayKey(),
    ) = bridge.apply(Mo2WatchCommand(id, type, day, plan, exercise, set, load, reps, value))

    private fun openPlan(): String = session.plans.first().id.also { assertTrue(send(Type.Open, plan = it)) }

    @Test
    fun stateAndCommandsSurviveTheTrip() {
        openPlan()
        send(Type.CompleteSet, exercise = 0, set = 0)
        val state = bridge.state()
        assertEquals(state, Mo2WatchState.fromJson(state.toJson()))
        val command = Mo2WatchCommand("x", Type.CompleteSet, "2026-12-28", "p", 1, 2, "12.5", "8", 30)
        assertEquals(command, Mo2WatchCommand.fromJson(command.toJson()))
        assertNull(Mo2WatchState.fromJson("{}"))
        assertNull(Mo2WatchCommand.fromJson("""{"id":"x","type":"Outro"}"""))
    }

    @Test
    fun beforeOpeningThereIsNoWorkoutAndNothingIsWritten() {
        val before = prefs.values.toMap()
        assertNull(bridge.state().workout)
        assertEquals(before, prefs.values.toMap())
    }

    @Test
    fun openShowsTheWorkoutAndTheSetReachesTheHistory() {
        openPlan()
        assertEquals(0, bridge.state().workout!!.current)
        assertTrue(send(Type.CompleteSet, exercise = 0, set = 0, load = "42", reps = "8"))
        val log = logs().getJSONObject(0)
        assertEquals(42.0, log.getDouble("load"), 0.0)
        assertEquals(8, log.getInt("reps"))
        val state = bridge.state()
        assertTrue(state.workout!!.exercises[0].sets[0].done)
        assertEquals(1, state.workout!!.exercises[0].nextSet)
        assertTrue(state.workout!!.inProgress)
        assertTrue(state.restEndAt > clock)
        assertEquals("c1", state.ack)
    }

    @Test
    fun repeatedLateOrForeignTouchesChangeNothing() {
        openPlan()
        assertTrue(send(Type.CompleteSet, exercise = 0, set = 0, id = "same"))
        assertFalse(send(Type.CompleteSet, exercise = 0, set = 0, id = "same"))
        assertFalse(send(Type.CompleteSet, exercise = 0, set = 0))
        assertFalse(send(Type.CompleteSet, exercise = 0, set = 1, day = "2026-12-27"))
        assertFalse(send(Type.CompleteSet, exercise = 0, set = 1, plan = "outro"))
        assertFalse(send(Type.CompleteSet, exercise = 99, set = 1))
        assertEquals(1, logs().length())
    }

    @Test
    fun theTouchGoesToTheExerciseShownOnTheWatch() {
        openPlan()
        session.selectExercise(2)
        assertTrue(send(Type.CompleteSet, exercise = 0, set = 0))
        assertEquals(session.currentPlan().exercises[0].name, logs().getJSONObject(0).getString("exercise"))
        assertEquals(0, session.selectedExerciseIndex)
    }

    @Test
    fun effortIsAskedOnceAndLeadsToTheNextExercise() {
        openPlan()
        repeat(bridge.state().workout!!.exercises[0].sets.size) { send(Type.CompleteSet, exercise = 0, set = it) }
        assertTrue(bridge.state().workout!!.askEffort)
        assertTrue(send(Type.Effort, exercise = 0, value = 2))
        val state = bridge.state()
        assertFalse(state.workout!!.askEffort)
        assertEquals(1, state.workout!!.current)
        assertEquals(2, logs().getJSONObject(0).getInt("rir"))
        assertFalse(send(Type.Effort, exercise = 0, value = 4))
        assertEquals(2, logs().getJSONObject(0).getInt("rir"))
    }

    @Test
    fun aWholeWorkoutFromTheWatchIsSavedOnce() {
        val plan = openPlan()
        while (true) {
            val workout = bridge.state().workout ?: break
            val exercise = workout.exercises[workout.current]
            if (workout.askEffort) send(Type.Effort, exercise = workout.current, value = -1)
            else send(Type.CompleteSet, exercise = workout.current, set = exercise.nextSet)
            clock += 60_000L
        }
        val state = bridge.state()
        assertEquals(plan, state.summary!!.planId)
        assertEquals(logs().length(), state.summary!!.sets)
        assertEquals(0L, state.restEndAt)
        assertEquals(1, JSONArray(prefs.getString("strength_session_logs", "[]")).length())
        assertFalse(send(Type.CompleteSet, exercise = 0, set = 0))
        assertFalse(logs().getJSONObject(0).optBoolean("effort_informed"))
    }

    @Test
    fun restCanGrowAndBeSkipped() {
        openPlan()
        send(Type.CompleteSet, exercise = 0, set = 0)
        val end = bridge.state().restEndAt
        assertTrue(send(Type.AddRest, value = 30))
        assertEquals(end + 30_000L, bridge.state().restEndAt)
        assertTrue(send(Type.SkipRest))
        assertEquals(0L, bridge.state().restEndAt)
        assertFalse(send(Type.AddRest, value = 30))
    }

    @Test
    fun aNewProcessContinuesTheSameWorkout() {
        openPlan()
        send(Type.CompleteSet, exercise = 0, set = 0)
        send(Type.SelectExercise, exercise = 2)
        val reborn = Mo2WatchBridge(newSession()).state()
        assertNotNull(reborn.workout)
        assertEquals(2, reborn.workout!!.current)
        assertTrue(reborn.workout!!.exercises[0].sets[0].done)
    }

    /** Poe o relogio no dia de uma corrida com pelo menos duas etapas. */
    private fun goToRunDay(): RunningWorkout {
        val workout = session.runningPlan.first { it.stages.size >= 2 }
        val (year, month, date) = session.scheduledDayFor(workout).split("-").map(String::toInt)
        clock = Calendar.getInstance().apply { clear(); set(year, month - 1, date, 12, 0, 0) }.timeInMillis
        return workout
    }

    private fun runLogs() = JSONArray(prefs.getString("run_logs", "[]"))

    private fun startRun(): RunningWorkout {
        val workout = goToRunDay()
        assertEquals(workout.id, bridge.state().run!!.id)
        assertTrue(send(Type.StartRun, plan = workout.id))
        return workout
    }

    private fun advance(seconds: Int) = repeat(seconds) {
        clock += 1_000L
        session.tick()
    }

    @Test
    fun runStartsFromTheWatchWithTheSameCountdown() {
        val workout = startRun()
        val run = bridge.state().activeRun!!
        assertEquals(clock + 5_000L, run.startAt)
        assertEquals((run.startAt + run.stages[0].millis).toDouble(), run.stageEndAt.toDouble(), 500.0)
        assertEquals(workout.stages.size, run.stages.size)
        assertEquals(bridge.state(), Mo2WatchState.fromJson(bridge.state().toJson()))
        assertFalse(send(Type.StartRun, plan = workout.id))
        assertFalse(send(Type.PauseRun, plan = workout.id))
        assertFalse(send(Type.NextStage, plan = workout.id, exercise = 0))
    }

    @Test
    fun theStateStaysTheSameWithinAStage() {
        startRun()
        advance(10)
        val state = bridge.state().toJson()
        repeat(20) {
            advance(1)
            assertEquals(state, bridge.state().toJson())
        }
    }

    @Test
    fun pauseSpeedAndStageTouchesApplyOnce() {
        val workout = startRun()
        advance(20)
        assertTrue(send(Type.PauseRun, plan = workout.id, exercise = 0))
        assertFalse(send(Type.PauseRun, plan = workout.id, exercise = 0))
        val left = bridge.state().activeRun!!.leftMillis
        assertTrue(bridge.state().activeRun!!.paused)
        advance(60)
        assertEquals(left, bridge.state().activeRun!!.leftMillis)
        assertTrue(send(Type.ResumeRun, plan = workout.id, exercise = 0))
        assertFalse(send(Type.ResumeRun, plan = workout.id, exercise = 0))

        assertTrue(send(Type.SetRunSpeed, plan = workout.id, exercise = 0, value = 93))
        assertEquals(9.3, bridge.state().activeRun!!.stages[0].speed, 0.001)
        assertTrue(send(Type.NextStage, plan = workout.id, exercise = 0))
        assertFalse(send(Type.NextStage, plan = workout.id, exercise = 0))
        assertFalse(send(Type.SetRunSpeed, plan = workout.id, exercise = 0, value = 120))
        assertEquals(1, bridge.state().activeRun!!.stage)
        assertEquals(workout.stages[1].speedKmh, bridge.state().activeRun!!.stages[1].speed, 0.001)
        assertFalse(send(Type.FinishRun, plan = "outra"))
        assertEquals(0, runLogs().length())
    }

    @Test
    fun endingTheRunSavesItOnceAndShowsTheSummary() {
        val workout = startRun()
        advance(125)
        assertTrue(send(Type.FinishRun, plan = workout.id, exercise = 0))
        assertFalse(send(Type.FinishRun, plan = workout.id, exercise = 0))
        val state = bridge.state()
        assertNull(state.activeRun)
        assertEquals(1, runLogs().length())
        assertEquals("guided", runLogs().getJSONObject(0).getString("source"))
        assertEquals(120L, state.runSummary!!.seconds)
        assertEquals(workout.id, state.run!!.id)
        assertTrue(state.run!!.done)
        assertFalse(send(Type.StartRun, plan = workout.id))
    }

    @Test
    fun theRunEndsByItselfWithTheWatchOpen() {
        val workout = startRun()
        advance(6 + workout.stages.sumOf { it.distanceKm / it.speedKmh * 3600.0 }.toInt() + 5)
        assertNull(bridge.state().activeRun)
        assertEquals(session.totalRunDistance(workout), bridge.state().runSummary!!.km, 0.01)
        assertEquals(1, runLogs().length())
    }

    private companion object {
        val catalogJson by lazy { File("src/main/assets/exercise_catalog.json").readText() }
    }
}
