package br.com.mo2log.mobile

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

class Mo2RunAdjustmentTest {
    private val monday = "2027-01-11"

    private fun long(done: Boolean = true, speed: Double? = 8.4, rpe: Double? = 5.0, distance: Double? = 9.5) =
        Mo2PlannedRunResult(9.5, 8.4, quality = false, done = done, distanceKm = distance, speedKmh = speed, rpe = rpe)

    private fun easy(done: Boolean = true, speed: Double? = 8.8, rpe: Double? = 4.0, distance: Double? = 4.0) =
        Mo2PlannedRunResult(4.0, 8.8, quality = false, done = done, distanceKm = distance, speedKmh = speed, rpe = rpe)

    private fun fast(done: Boolean = true, speed: Double? = 9.2, rpe: Double? = 7.0, distance: Double? = 6.0) =
        Mo2PlannedRunResult(6.0, 9.2, quality = true, done = done, distanceKm = distance, speedKmh = speed, rpe = rpe)

    private fun decide(
        week: List<Mo2PlannedRunResult>,
        offset: Double = 0.0,
        scale: Double = 1.0,
        adjusted: String? = null,
        daysToRace: Long? = 75L,
    ) = Mo2RunAdjustment.decide(monday, week, offset, scale, adjusted, daysToRace)

    @Test
    fun aWeekDoneOnPaceWithRoomToSpareGoesUpOneSmallStep() {
        assertEquals(Mo2RunDecision(Mo2RunMove.Faster, 0.1, 1.0), decide(listOf(long(), easy(), fast(), easy())))
        // Uma corrida perdida nao impede; a distancia so volta ate o plano original.
        assertEquals(Mo2RunDecision(Mo2RunMove.Faster, 0.0, 0.98), decide(listOf(long(), easy(), fast(), easy(done = false)), -0.1, 0.96))
        assertEquals(1.1, decide(listOf(long(), easy(), fast(), easy()), 0.1, 1.1).distanceScale, 0.001)
    }

    @Test
    fun aSlowerLongRunIsNotAWorseWeek() {
        // O longao e bem mais lento que o intervalado, mas esta no ritmo que ele mesmo pedia.
        assertEquals(Mo2RunMove.Faster, decide(listOf(fast(), easy(), easy(), long())).move)
    }

    @Test
    fun onlySeveralHardRunsEaseThePlan() {
        assertEquals(Mo2RunMove.Hold, decide(listOf(long(rpe = 8.0), easy(), fast(), easy())).move)
        assertEquals(Mo2RunDecision(Mo2RunMove.Reduce, -0.1, 0.98), decide(listOf(long(rpe = 8.0), easy(speed = 8.0), fast(), easy())))
        assertEquals(
            Mo2RunDecision(Mo2RunMove.ReduceMore, -0.2, 0.96),
            decide(listOf(long(distance = 5.0), easy(rpe = 9.0), fast(rpe = 9.0), easy())),
        )
        // Esforco 8 e esperado em um treino forte.
        assertEquals(Mo2RunMove.Hold, decide(listOf(long(), easy(), fast(rpe = 8.0), easy())).move)
    }

    @Test
    fun missingRunsOrMissingEffortNeverChangeThePlan() {
        val missed = decide(listOf(long(), easy(done = false), fast(done = false), easy(done = false)), 0.2, 0.9)
        assertEquals(Mo2RunDecision(Mo2RunMove.MissedWeek, 0.2, 0.9), missed)
        val noEffort = listOf(long(rpe = null), easy(rpe = null), fast(rpe = null), easy(rpe = null))
        assertEquals(Mo2RunDecision(Mo2RunMove.NoEffort, 0.0, 1.0), decide(noEffort))
        assertEquals(Mo2RunMove.NoWeek, decide(emptyList()).move)
    }

    @Test
    fun runsWithoutReliableNumbersDoNotCountAsFastOrSlow() {
        val marked = easy(speed = null, distance = null)
        assertEquals(Mo2RunMove.Hold, decide(listOf(long(), marked, marked, easy())).move)
        assertEquals(Mo2RunMove.Hold, decide(listOf(long(speed = 495.0), easy(speed = 14.0), fast(), easy())).move)
    }

    @Test
    fun thePlanChangesAtMostOnceAWeekAndIncreasesWaitTwo() {
        val great = listOf(long(), easy(), fast(), easy())
        val hard = listOf(long(rpe = 9.0), easy(rpe = 9.0), fast(), easy())
        assertEquals(Mo2RunDecision(Mo2RunMove.AlreadyAdjusted, 0.1, 1.0), decide(great, 0.1, adjusted = monday))
        assertEquals(Mo2RunMove.AlreadyAdjusted, decide(hard, adjusted = monday).move)
        assertEquals(Mo2RunMove.Hold, decide(great, adjusted = "2027-01-04").move)
        assertEquals(Mo2RunMove.Reduce, decide(hard, adjusted = "2027-01-04").move)
        assertEquals(Mo2RunMove.Faster, decide(great, adjusted = "2026-12-28").move)
    }

    @Test
    fun theLastTwoWeeksBeforeTheRaceNeverGoFaster() {
        val great = listOf(long(), easy(), fast(), easy())
        assertEquals(Mo2RunMove.Faster, decide(great, daysToRace = 15L).move)
        assertEquals(Mo2RunMove.RaceNear, decide(great, daysToRace = 14L).move)
        assertEquals(Mo2RunMove.Faster, decide(great, daysToRace = null).move)
    }

    @Test
    fun adjustmentsStayInsideTheLimitsOfTheEditor() {
        val hard = List(4) { easy(rpe = 10.0) }
        assertEquals(Mo2RunDecision(Mo2RunMove.ReduceMore, -2.0, 0.6), decide(hard, -1.9, 0.61))
        assertEquals(2.0, decide(listOf(long(), easy(), fast(), easy()), 2.0).speedOffset, 0.001)
    }

    private val prefs = FakePreferences()
    private var today = LocalDate.parse("2026-11-30")
    private val session = Mo2TrainingSession(prefs, { File("src/main/assets/exercise_catalog.json").readText() }, object : Mo2TrainingCues {
        override fun say(text: String) = Unit
        override fun restFinished() = Unit
        override fun cancelRestAlert() = Unit
    }) { today.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }

    private fun workout(id: String, date: LocalDate, stages: List<Triple<String, Double, Double>>, race: Boolean = false) = JSONObject()
        .put("id", id).put("week", 1).put("dayIndex", date.dayOfWeek.value).put("title", id)
        .put("scheduledDate", date.toString()).put("isRace", race)
        .put("stages", JSONArray().apply {
            stages.forEach { (title, km, speed) -> put(JSONObject().put("title", title).put("distanceKm", km).put("speedKmh", speed)) }
        })

    /** Semanas no formato de um plano de 13 km: longao na segunda, leve, forte e leve. */
    private fun savePlan(weeks: Int, start: LocalDate) {
        val plan = JSONArray()
        for (week in 0 until weeks) {
            val first = start.plusWeeks(week.toLong())
            plan.put(workout("w$week-mon", first, listOf(Triple("Longão", 6.0 + week * 0.5, 8.4))))
            plan.put(workout("w$week-tue", first.plusDays(1), listOf(Triple("Leve", 4.0, 8.8))))
            plan.put(workout("w$week-thu", first.plusDays(3), listOf(Triple("Aquecimento", 1.2, 8.8), Triple("Blocos", 3.0, 10.2), Triple("Desaquecimento", 1.0, 8.5))))
            plan.put(workout("w$week-fri", first.plusDays(4), listOf(Triple("Leve", 4.0, 8.6))))
        }
        plan.put(workout("race", start.plusWeeks(weeks.toLong()).minusDays(2), listOf(Triple("Prova", 13.0, 9.6)), race = true))
        prefs.edit().putString("custom_running_plan", plan.toString()).putString("running_plan_start_day", start.toString()).apply()
    }

    private fun decideToday(): Mo2RunDecision {
        val week = Mo2TrainingLoad.mondayOf(session.dayKey())!!
        return Mo2RunAdjustment.decide(week, session.plannedRunResults(session.addDays(week, -7)), 0.0, 1.0, null, 60L)
    }

    @Test
    fun followingThePlanNeverAsksToSlowDown() {
        val start = LocalDate.parse("2026-11-30")
        savePlan(8, start)
        val logs = JSONArray()
        session.runningPlan.filterNot { it.isRace }.forEach { workout ->
            today = LocalDate.parse(session.scheduledDayFor(workout))
            logs.put(JSONObject().put("run_workout_id", workout.id).put("day", session.dayKey()).put("rpe", 5)
                .put("distance", session.totalRunDistance(workout)).put("duration_seconds", session.estimatedWorkoutSeconds(workout)))
            prefs.edit().putString("run_logs", logs.toString()).apply()

            val expected = if (today < start.plusWeeks(1)) Mo2RunMove.NoWeek else Mo2RunMove.Faster
            assertEquals(session.dayKey(), expected, decideToday().move)
        }
    }

    @Test
    fun plannedRunsAreReadWithWhatWasReallyDone() {
        savePlan(2, LocalDate.parse("2026-11-30"))
        prefs.edit().putString("run_logs", JSONArray()
            .put(JSONObject().put("run_workout_id", "w0-mon").put("distance", 6.0).put("duration_seconds", 2700).put("rpe", 6))
            .put(JSONObject().put("run_workout_id", "w0-tue").put("distance", 4.0).put("duration_seconds", 1636).put("manual", true))
            .toString()).apply()

        val week = session.plannedRunResults("2026-11-30")

        assertEquals(listOf(true, true, false, false), week.map { it.done })
        assertEquals(listOf(false, false, true, false), week.map { it.quality })
        assertEquals(8.0, week[0].speedKmh!!, 0.001)
        assertEquals(6.0, week[0].rpe!!, 0.001)
        assertEquals(null, week[1].speedKmh)
        assertEquals(null, week[1].rpe)
        // A semana da prova so traz os treinos.
        assertEquals(4, session.plannedRunResults("2026-12-07").size)
    }

    @Test
    fun theCycleAdjustmentLeavesTheRaceAlone() {
        savePlan(2, LocalDate.parse("2026-11-30"))
        prefs.edit().putString("running_distance_scale", "0.9").putString("running_speed_offset", "-0.3").apply()

        val race = session.runningPlan.first { it.isRace }
        val easy = session.runningPlan.first { it.id == "w0-tue" }

        assertEquals(13.0, session.totalRunDistance(race), 0.001)
        assertEquals(9.6, race.stages.single().speedKmh, 0.001)
        assertEquals(3.6, session.totalRunDistance(easy), 0.001)
        assertEquals(8.5, easy.stages.single().speedKmh, 0.001)
    }

    @Test
    fun onlyHardCompleteRunsAreEvidenceForTheRace() {
        savePlan(1, LocalDate.parse("2026-11-30"))
        val fast = listOf(1.2 to 8.8, 3.0 to 10.2, 1.0 to 8.5)
        fun log(title: String, stages: List<Pair<Double, Double>>, seconds: Int, rpe: Int? = null) = JSONObject()
            .put("day", "2026-12-03").put("workout_title", "Quinta - $title").put("rpe", rpe)
            .put("distance", stages.sumOf { it.first }).put("duration_seconds", seconds)
            .put("completed_stages", stages.size).put("total_stages", stages.size)
            .put("stages", JSONArray().apply {
                stages.forEach { (km, speed) -> put(JSONObject().put("title", "").put("distance", km).put("speed", speed).put("planned_speed", speed)) }
            })
        val easy = listOf(5.0 to 8.8)
        prefs.edit().putString("run_logs", JSONArray()
            .put(log("Forte", fast, 1980))
            .put(log("Incompleto", fast, 1980).put("completed_stages", 1))
            .put(log("Etapa pulada", fast, 1500))
            .put(log("Marcado", fast, 1980).put("manual", true))
            .put(log("Leve", easy, 2045))
            .put(log("Leve com esforço baixo", easy, 2045, 5))
            .put(log("Leve e rápido demais", easy, 1500, 7))
            .put(log("Acelerações", listOf(3.0 to 8.8, 0.6 to 10.8, 0.9 to 8.5), 1850))
            .put(log("Teste", easy, 1750, 9))
            .put(log("Importado", emptyList(), 1980).put("distance", 5.2).put("run_workout_id", "w0-thu"))
            .toString()).apply()

        val evidence = session.raceEvidence()

        assertEquals(listOf("Forte", "Teste", "Importado"), evidence.map { it.title })
        assertEquals(listOf(false, true, false), evidence.map { it.maximal })
        assertEquals(350L, evidence[1].paceSecondsPerKm)
    }

    @Test
    fun onlyRunsWithFasterStagesAreQuality() {
        fun run(vararg speeds: Double) = RunningWorkout("r", 1, "", 1, "", "", "", speeds.map { RunningStage("", 1.0, it, "") })
        assertTrue(Mo2RunAdjustment.isQuality(run(8.8, 10.2, 8.5)))
        assertFalse(Mo2RunAdjustment.isQuality(run(8.4)))
        assertFalse(Mo2RunAdjustment.isQuality(run(9.0, 9.5, 8.8)))
        assertFalse(Mo2RunAdjustment.isQuality(run()))
    }
}
