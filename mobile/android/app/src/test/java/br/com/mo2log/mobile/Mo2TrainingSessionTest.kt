package br.com.mo2log.mobile

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar

class Mo2TrainingSessionTest {
    private val prefs = FakePreferences()
    private var clock = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 28, 12, 0, 0) }.timeInMillis
    private val spoken = mutableListOf<String>()
    private var restAlerts = 0
    private val cues = object : Mo2TrainingCues {
        override fun say(text: String) { spoken += text }
        override fun restFinished() { restAlerts += 1 }
        override fun cancelRestAlert() = Unit
    }
    private val session = newSession()

    /** Outra sessao com as mesmas preferencias: o app fechado e aberto de novo. */
    private fun newSession() = Mo2TrainingSession(prefs, { catalogJson }, cues) { clock }

    private fun logs(key: String) = JSONArray(prefs.getString(key, "[]"))

    private fun advance(seconds: Long, on: Mo2TrainingSession = session) {
        repeat(seconds.toInt()) {
            clock += 1_000L
            on.tick()
        }
    }

    private fun startRun(): RunningWorkout {
        val workout = session.runningPlan.first { it.stages.size >= 3 }
        session.beginRunningWorkout(workout)
        return workout
    }

    @Test
    fun runAdvancesByItselfUntilTheEndAndIsSavedOnce() {
        val workout = startRun()
        assertTrue(session.needsTicking())
        assertEquals("Corrida em andamento", session.sessionNotice()?.title)

        val planned = workout.stages.sumOf { it.distanceKm / it.speedKmh * 3600.0 }.toLong()
        advance(5L + planned + 5L)

        assertNull(session.activeRunningWorkout())
        assertFalse(session.needsTicking())
        val log = logs("run_logs").getJSONObject(0)
        assertEquals(1, logs("run_logs").length())
        assertEquals(workout.id, log.getString("run_workout_id"))
        assertEquals(workout.stages.size, log.getInt("completed_stages"))
        assertEquals(session.roundKm(session.totalRunDistance(workout)), log.getDouble("distance"), 0.001)
        assertEquals(planned.toDouble(), log.getDouble("duration_seconds"), 3.0)
        assertEquals("guided", log.getString("source"))
        assertNotNull(session.pendingRunSummary)
        assertEquals(1, spoken.count { it.startsWith("Comece.") })
        assertEquals(workout.stages.size - 1, spoken.count { it.startsWith("Etapa concluída.") })
        assertEquals(workout.stages.size, spoken.count { it.startsWith("Em 30 segundos") })
        assertEquals(1, spoken.count { it.startsWith("Treino concluído.") })
    }

    @Test
    fun aLateTickCountsTheWholeGap() {
        val workout = startRun()
        advance(5L)
        clock += 30_000L
        session.tick()
        assertEquals(workout.stages[0].speedKmh * 30 / 3600.0, prefs.getString("running_active_distance_done", "")!!.toDouble(), 0.0001)
    }

    @Test
    fun pausedRunDoesNotMoveNorNeedTheClock() {
        startRun()
        advance(25L)
        session.toggleActiveRunPause()
        val distance = prefs.getString("running_active_distance_done", "")
        assertFalse(session.needsTicking())
        assertTrue(session.sessionNotice()!!.text.startsWith("Pausada"))

        clock += 600_000L
        session.tick()
        session.toggleActiveRunPause()
        assertEquals(distance, prefs.getString("running_active_distance_done", ""))
        assertEquals(20L, session.activeRunElapsedSeconds())
    }

    @Test
    fun runInterruptedByAClosedAppComesBackPausedWhereItStopped() {
        startRun()
        advance(65L)
        val distance = prefs.getString("running_active_distance_done", "")
        clock += 3_600_000L

        val reopened = newSession()
        reopened.pauseInterruptedRun()
        reopened.tick()

        assertTrue(reopened.isActiveRunPaused())
        assertNotNull(reopened.notice)
        assertEquals(60L, reopened.activeRunElapsedSeconds())
        assertEquals(distance, prefs.getString("running_active_distance_done", ""))
        reopened.toggleActiveRunPause()
        advance(10L, reopened)
        assertEquals(70L, reopened.activeRunElapsedSeconds())
    }

    @Test
    fun aQuickReopenKeepsTheRunGoing() {
        startRun()
        advance(20L)
        clock += 20_000L
        val reopened = newSession()
        reopened.pauseInterruptedRun()
        assertFalse(reopened.isActiveRunPaused())
        assertNull(reopened.notice)
    }

    @Test
    fun speedAndStageCommandsReachTheRecord() {
        val workout = startRun()
        advance(10L)
        session.adjustActiveRunSpeed(0.5)
        val adjusted = session.currentActiveRunSpeed(workout)
        assertEquals(workout.stages[0].speedKmh + 0.5, adjusted, 0.001)
        session.finishCurrentRunStage()
        advance(10L)
        session.finishActiveRunningWorkout(workout)

        val log = logs("run_logs").getJSONObject(0)
        assertEquals(1, log.getInt("completed_stages"))
        assertEquals(adjusted, log.getJSONArray("stages").getJSONObject(0).getDouble("speed"), 0.05)
        assertTrue(spoken.last().startsWith("Treino encerrado."))
    }

    @Test
    fun markingTheSameSetTwiceRecordsItOnce() {
        assertEquals(Mo2SetResult.SetDone, session.completePlannedSet(0, "20", "10"))
        assertEquals(Mo2SetResult.Ignored, session.completePlannedSet(0, "20", "10"))
        assertEquals(Mo2SetResult.Ignored, session.completePlannedSet(99, "20", "10"))
        val log = logs("set_logs").getJSONObject(0)
        assertEquals(1, logs("set_logs").length())
        assertEquals(20.0, log.getDouble("load"), 0.0)
        assertEquals(10, log.getInt("reps"))

        session.uncompletePlannedSet(0, "20", "10")
        assertEquals(0, logs("set_logs").length())
    }

    @Test
    fun restEndsWithOneAlertAndTheNextSetInTheNotice() {
        session.completePlannedSet(0, "20", "10")
        val rest = session.restTimerRemainingSeconds()
        assertTrue(rest > 0L)
        assertTrue(session.sessionNotice()!!.text.startsWith("Descanso até"))
        advance(rest + 5L)
        assertEquals(1, restAlerts)
        assertFalse(session.needsTicking())
        assertTrue(session.sessionNotice()!!.text.contains("série 2 de"))
    }

    @Test
    fun restThatEndedLongAgoStaysSilent() {
        session.completePlannedSet(0, "20", "10")
        clock += 3_600_000L
        assertTrue(session.tick())
        assertEquals(0, restAlerts)
        assertNull(session.sessionNotice())
    }

    @Test
    fun strengthLeavesTheNoticeAfterHalfAnHourIdleOrWhenFinished() {
        assertNull(session.sessionNotice())
        session.completePlannedSet(0, "20", "10")
        session.clearRestTimer()
        assertTrue(session.isStrengthInProgress())
        clock += 31L * 60_000L
        assertFalse(session.isStrengthInProgress())

        session.completePlannedSet(1, "20", "10")
        val record = session.finishStrengthWorkout()
        assertFalse(session.isStrengthInProgress())
        assertNull(session.sessionNotice())
        assertFalse(session.needsTicking())
        assertEquals(2, record.getInt("completed_sets"))
        assertEquals(1, logs("strength_session_logs").length())
    }

    @Test
    fun lastSetOfTheExerciseLeadsToTheNextPendingOne() {
        val sets = session.plannedSetsForCurrentExercise().length()
        val results = (0 until sets).map { session.completePlannedSet(it, "20", "10") }
        assertEquals(Mo2SetResult.ExerciseDone, results.last())
        assertEquals(sets - 1, results.count { it == Mo2SetResult.SetDone })
        assertTrue(session.selectNextPendingExercise())
        assertEquals(1, session.selectedExerciseIndex)
    }

    private companion object {
        val catalogJson by lazy { File("src/main/assets/exercise_catalog.json").readText() }
    }

    @Test
    fun plannedSetsBringTheRepsOfTheLastWorkout() {
        val exercise = session.currentExercise()
        val (low, high) = session.targetRepBounds(exercise.target)
        fun set(day: String, reps: Int, load: Double, reduced: Boolean = false) = org.json.JSONObject()
            .put("exercise", exercise.name).put("day", day).put("load", load).put("reps", reps)
            .put("rir", 0).put("rpe", 10.0).put("effort_informed", true).put("reduced_day", reduced)
        prefs.edit().putString("set_logs", JSONArray()
            .put(set("2026-12-14", low, 30.0))
            .put(set("2026-12-21", high, 20.0)).put(set("2026-12-21", low, 20.0))
            .put(set("2026-12-24", low, 10.0, reduced = true)).toString()).apply()

        val sets = session.plannedSetsForCurrentExercise()

        assertEquals(listOf(high, low), session.previousSetsFor(exercise.name).map { it.reps })
        assertEquals(high.toString(), sets.getJSONObject(0).getString("reps"))
        assertEquals(low.toString(), sets.getJSONObject(1).getString("reps"))
        assertEquals("20", sets.getJSONObject(0).getString("load"))
    }

    @Test
    fun changingTheDayLevelRecalculatesOnlyUntouchedReps() {
        val exercise = session.currentExercise().copy(target = "4 x 8-12")
        prefs.edit().putString("set_logs", JSONArray().apply {
            listOf(10, 10, 8, 10).forEach { reps ->
                put(org.json.JSONObject().put("exercise", exercise.name).put("day", "2026-12-21").put("load", 50.0)
                    .put("reps", reps).put("rir", 2).put("rpe", 8.0).put("effort_informed", true))
            }
        }.toString()).apply()
        val sets = List(4) { session.newPlannedSet("50", "8").put("done", it == 3) }
        sets[1].put("reps", "6")
        fun reps() = sets.map { it.getString("reps") }

        session.changeOpenSetsLevel(exercise, sets, Mo2LoadLevel.LightWeek, Mo2LoadLevel.Normal)
        assertEquals(listOf("11", "6", "9", "8"), reps())

        session.changeOpenSetsLevel(exercise, sets, Mo2LoadLevel.Normal, Mo2LoadLevel.LightWeek)
        assertEquals(listOf("8", "6", "8", "8"), reps())
        assertEquals("45", sets[0].getString("load"))
        assertEquals("50", sets[3].getString("load"))
    }

    @Test
    fun anExerciseComesBackLighterAfterThreeWeeks() {
        val exercise = session.currentExercise()
        val (low, high) = session.targetRepBounds(exercise.target)
        fun history(day: String) = prefs.edit().putString("set_logs", JSONArray().apply {
            repeat(3) {
                put(org.json.JSONObject().put("exercise", exercise.name).put("day", day).put("load", 50.0)
                    .put("reps", high).put("rir", 2).put("rpe", 8.0).put("effort_informed", true))
            }
        }.toString()).apply()

        history("2026-12-08")
        assertNull(session.comebackLevelFor(exercise.name))
        assertEquals("50", session.startLoadFor(exercise, 0))

        history("2026-12-07")
        val sets = session.plannedSetsForCurrentExercise()
        val planned = session.defaultSetCountFor(exercise.target)
        assertEquals(maxOf(minOf(2, planned), planned - 1), sets.length())
        assertEquals("45", sets.getJSONObject(0).getString("load"))
        assertEquals(low.toString(), sets.getJSONObject(0).getString("reps"))

        history("2026-11-01")
        assertEquals("40", session.startLoadFor(exercise, 0))
    }

    @Test
    fun onlyRunsOfThisWeekAreShortenedAfterMissedRuns() {
        fun long(id: String, day: String, km: Double) = org.json.JSONObject()
            .put("id", id).put("week", 1).put("dayIndex", 1).put("title", "Longão leve — ${km.toInt()} km")
            .put("scheduledDate", day).put("description", "Ritmo fácil")
            .put("stages", JSONArray().put(org.json.JSONObject().put("title", "Longão").put("distanceKm", km).put("speedKmh", 8.4)))
        prefs.edit()
            .putString("custom_running_plan", JSONArray().put(long("a", "2026-12-28", 11.0)).put(long("b", "2027-01-04", 12.0)).toString())
            .putString("running_plan_start_day", "2026-12-28").apply()
        val today = session.runningWorkoutById("a")!!
        val next = session.runningWorkoutById("b")!!
        // Sem nenhum registro o app nao sabe de faltas.
        assertEquals(11.0, session.totalRunDistance(session.dayRun(today)), 0.001)

        prefs.edit().putString("run_logs", JSONArray()
            .put(org.json.JSONObject().put("day", "2026-11-20").put("distance", 12.0))
            .put(org.json.JSONObject().put("day", "2026-12-10").put("distance", 8.0)).toString()).apply()
        val shorter = session.dayRun(today)

        assertEquals(8.8, session.totalRunDistance(shorter), 0.001)
        assertEquals("Longão leve — 8,8 km", shorter.title)
        assertTrue(shorter.description.startsWith("Mais curta que os 11"))
        assertEquals(8.8, session.totalRunDistance(session.dayRun(shorter)), 0.001)
        assertEquals(12.0, session.totalRunDistance(session.dayRun(next)), 0.001)

        session.beginRunningWorkout(shorter)
        assertEquals(8.8, session.totalRunDistance(session.activeRunningWorkout()!!), 0.001)
        assertEquals(11.0, session.totalRunDistance(session.runningWorkoutById("a")!!), 0.001)

        // Quem segue a corrida encurtada fez o que foi pedido, e ela continua com a distancia feita.
        session.saveRunCompletion(shorter, manual = true)
        assertEquals(8.8, session.plannedRunResults("2026-12-28").single().plannedDistanceKm, 0.001)
        assertEquals("Longão leve — 8,8 km", session.dayRun(session.runningWorkoutById("a")!!).title)
    }

    @Test
    fun intervalsKeepTheirTimesAfterMissedRuns() {
        fun stage(title: String, km: Double, speed: Double) = org.json.JSONObject().put("title", title).put("distanceKm", km).put("speedKmh", speed)
        prefs.edit().putString("custom_running_plan", JSONArray().put(org.json.JSONObject()
            .put("id", "q").put("week", 1).put("dayIndex", 1).put("title", "Blocos").put("scheduledDate", "2026-12-28")
            .put("stages", JSONArray().put(stage("Aquecimento", 2.0, 8.8)).put(stage("Bloco", 4.0, 10.2)).put(stage("Soltura", 1.0, 8.5)))).toString())
            .putString("run_logs", JSONArray().put(org.json.JSONObject().put("day", "2026-12-10").put("distance", 4.0)).toString()).apply()

        assertEquals(7.0, session.totalRunDistance(session.dayRun(session.runningWorkoutById("q")!!)), 0.001)
    }

    @Test
    fun savedLogsAreSeenRightAwayAndCopiesDoNotLeak() {
        val workout = session.runningPlan.first()
        assertFalse(session.isRunWorkoutCompleted(workout))
        assertEquals(0, session.readSetLogs().length())

        prefs.edit().putString("run_logs", """[{"id":"a","run_workout_id":"${workout.id}","day":"2026-12-28"}]""").apply()
        prefs.edit().putString("set_logs", """[{"id":"s","exercise":"Teste","day":"2026-12-27","load":20,"reps":10}]""").apply()
        assertTrue(session.isRunWorkoutCompleted(workout))
        assertEquals("20", session.lastLoadFor("Teste"))

        session.runLogs().remove(0)
        session.allLogs().getJSONObject(0).put("load", 99)
        assertTrue(session.isRunWorkoutCompleted(workout))
        assertEquals("20", session.lastLoadFor("Teste"))

        prefs.edit().putString("run_logs", "[]").putString("set_logs", "[]").apply()
        assertFalse(session.isRunWorkoutCompleted(workout))
        assertEquals("0", session.lastLoadFor("Teste"))
    }

    @Test
    fun dayMathFollowsTheClock() {
        assertEquals("2026-12-28", session.dayKey())
        clock += 12 * 3_600_000L
        assertEquals("2026-12-29", session.dayKey())
        assertEquals("2027-01-01", session.addDays("2026-12-28", 4))
        assertEquals(4L, session.signedDaysBetween("2026-12-28", "2027-01-01"))
        assertTrue(session.isValidDayKey("2028-02-29"))
        assertFalse(session.isValidDayKey("2026-02-30"))
        assertFalse(session.isValidDayKey(""))
        assertNull(session.signedDaysBetween("", "2027-01-01"))
    }
}
