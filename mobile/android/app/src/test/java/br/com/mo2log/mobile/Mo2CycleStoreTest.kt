package br.com.mo2log.mobile

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Calendar

class Mo2CycleStoreTest {
    private val prefs = FakePreferences()
    private var clock = 0L
    private val data = Mo2TrainingData(prefs, { "[]" }) { clock }
    private val store get() = data.cycles

    /** Ciclo de 13 km como o do Gabriel: seg longao, ter leve, qui forte, sex leve, prova em 27/03/2027. */
    private fun currentCycle(today: String = "2026-12-31") {
        goTo(today)
        val easy = listOf(RunningStage("Leve", 4.0, 8.0, ""))
        val hard = listOf(RunningStage("Leve", 1.5, 8.0, ""), RunningStage("Ritmo", 3.0, 10.0, ""), RunningStage("Leve", 1.0, 8.0, ""))
        val first = LocalDate.parse("2026-11-30")
        val runs = (0 until 17).flatMap { week ->
            listOf(1 to listOf(RunningStage("Longo", 9.0, 7.8, "")), 2 to easy, 4 to hard, 5 to easy).map { (day, stages) ->
                run("r$week-$day", week + 1, day, first.plusDays(week * 7L + day - 1), stages)
            }.filterNot { week == 16 && it.dayIndex == 5 }
        } + run("race", 17, 6, LocalDate.parse("2027-03-27"), listOf(RunningStage("Prova", 13.0, 9.75, ""))).copy(isRace = true)
        prefs.edit()
            .putString("custom_running_plan", Mo2CycleStore.planJson(runs).toString())
            .putString("running_plan_start_day", "2026-11-30")
            .putString("running_plan_race_day", "2027-03-27")
            .putString("running_plan_target_distance_km", "13.0")
            .putLong("running_goal_5k_seconds", 4800L)
            .putString("running_goal_title", "Circuito")
            .putString("custom_workout_plans", JSONArray(listOf(
                plan("a", "Treino A — Empurrar", "Peito, ombros, tríceps e core; prioridade corrida; RIR 2–3", 2),
                plan("b", "Treino B — Puxar", "Costas, deltoide posterior, bíceps e core; RIR 2–3", 3),
                plan("c", "Treino C — Pernas e estabilidade", "Quadríceps, glúteos, posteriores, panturrilhas e tibial; RIR 2–3; joelho monitorado", 5),
            )).toString())
            .apply()
    }

    private fun run(id: String, week: Int, day: Int, date: LocalDate, stages: List<RunningStage>) =
        RunningWorkout(id, week, "", day, id, "", "", stages, date.toString(), "atual")

    private fun plan(id: String, title: String, focus: String, day: Int) = JSONObject()
        .put("id", id).put("title", title).put("focus", focus).put("dayIndex", day)
        .put("exercises", JSONArray(listOf(JSONObject().put("name", "Agachamento").put("target", "3 x 8").put("rest", "90 s").put("notes", ""))))

    private fun goTo(day: String) {
        val date = LocalDate.parse(day)
        clock = Calendar.getInstance().apply { clear(); set(date.year, date.monthValue - 1, date.dayOfMonth, 12, 0, 0) }.timeInMillis
    }

    private fun build(race: String, km: Double): Mo2CyclePlan {
        val base = store.baseline()
        val (days, longDay) = store.usualDays()
        val previous = store.waitsForRace()
        return Mo2CyclePlanner.build(Mo2CycleRequest(
            "cycle-$race", store.nextStartDay(), race, km, 7200, days, longDay, base.longestKm, base.weeklyKm, base.fiveKmSeconds,
            data.goalRaceDay().takeIf { previous }, if (previous) 13.0 else 0.0,
        ), store.strengthSlots())
    }

    private fun day(id: String) = data.scheduledDayFor(data.runningWorkoutById(id)!!)

    @Test
    fun nothingChangesBeforeThePersonAccepts() {
        currentCycle()
        assertEquals(mapOf("a" to 2, "b" to 3, "c" to 5), store.strengthWeek("2027-01-04"))
        val before = prefs.values.toMap()
        assertNotNull(store.rearrangement())
        assertEquals(before, prefs.values.toMap())
    }

    @Test
    fun currentCycleGetsTheModelWeekFromNextMonday() {
        currentCycle()
        val distances = data.runningPlan.associate { it.id to it.stages }
        store.applyRearrangement(store.rearrangement()!!)
        assertEquals(mapOf("a" to 2, "b" to 3, "c" to 5), store.strengthWeek("2026-12-28"))
        assertEquals("2026-12-31", day("r4-4"))
        assertEquals(mapOf("a" to 2, "c" to 3, "b" to 4), store.strengthWeek("2027-01-04"))
        assertEquals("2027-01-04", day("r5-1"))
        assertEquals("2027-01-08", day("r5-4"))
        assertEquals("2027-01-07", day("r5-5"))
        assertEquals("2027-03-27", day("race"))
        assertEquals(distances, data.runningPlan.associate { it.id to it.stages })
        for (week in 5..15) {
            val monday = LocalDate.parse("2026-11-30").plusWeeks(week.toLong()).toString()
            val legs = data.addDays(monday, store.strengthWeek(monday).getValue("c") - 1)
            assertFalse(data.runningPlan.any { data.scheduledDayFor(it) == legs })
        }
        assertEquals(2, store.strengthWeek("2027-03-22")["a"])
        assertNull("pernas no dia seguinte a prova", store.strengthWeek("2027-03-22")["c"])
        assertNull(store.rearrangement())
        assertEquals(data.runningPlan.map { it.scheduledDate }.sorted(), data.runningPlan.map { it.scheduledDate })
    }

    @Test
    fun rearrangingKeepsTheShiftAndTheRunsMovedByHand() {
        currentCycle()
        prefs.edit().putInt("running_goal_schedule_shift_days", 7).putString("running_plan_race_day", "2027-04-03")
            .putString("running_schedule_overrides", """{"r5-4":"2027-01-16"}""").apply()
        store.applyRearrangement(store.rearrangement()!!)
        assertEquals("2027-01-16", day("r5-4"))
        assertEquals("2027-01-22", day("r6-4"))
        assertEquals("2027-01-21", day("r6-5"))
    }

    @Test
    fun movingARunMovesTheStrengthOnlyInThatWeek() {
        currentCycle()
        store.applyRearrangement(store.rearrangement()!!)
        val easy = data.runningWorkoutById("r5-2")!!
        val change = store.strengthAfterMove(easy, "2027-01-06")
        assertEquals(setOf("2027-01-04"), change.keys)
        assertEquals(2, change.getValue("2027-01-04")["c"])
        val editor = prefs.edit().putString("running_schedule_overrides", """{"r5-2":"2027-01-06"}""")
        store.saveStrengthWeeks(editor, change)
        editor.apply()
        assertEquals(2, store.strengthWeek("2027-01-04")["c"])
        assertEquals(3, store.strengthWeek("2027-01-11")["c"])
    }

    @Test
    fun aDoneWorkoutDoesNotMoveWithTheRun() {
        currentCycle()
        store.applyRearrangement(store.rearrangement()!!)
        goTo("2027-01-07")
        prefs.edit().putString("strength_session_logs", """[{"day":"2027-01-06","plan_id":"c","status":"completed"}]""").apply()
        val days = store.strengthAfterMove(data.runningWorkoutById("r5-4")!!, "2027-01-09")["2027-01-04"] ?: store.strengthWeek("2027-01-04")
        assertEquals(3, days["c"])
        assertEquals(2, days["a"])
    }

    @Test
    fun nextCycleWaitsForTheRaceAndThenStarts() {
        currentCycle()
        val plan = build("2027-07-04", 21.1)
        assertEquals("2027-03-29", plan.request.startDay)
        assertEquals(13.0, plan.request.longestKm, 0.0)
        val running = prefs.getString("custom_running_plan", "")
        store.save(plan, "Meia de julho")
        assertEquals(running, prefs.getString("custom_running_plan", ""))
        assertEquals(plan.workouts.map { it.id to it.scheduledDate }, store.next()!!.workouts.map { it.id to it.scheduledDate })
        assertEquals(plan.request, store.next()!!.request)
        assertFalse(store.startDue())
        goTo("2027-03-28")
        assertFalse(store.startDue())
        goTo("2027-03-29")
        assertFalse(store.takeStarted())
        assertTrue(store.startDue())
        assertTrue(store.takeStarted())
        assertFalse(store.takeStarted())
        assertNull(store.next())
        assertEquals("2027-07-04", data.goalRaceDay())
        assertEquals(1, data.currentRunningPlanWeek())
        assertEquals(plan.workouts.size, data.runningPlan.size)
        assertEquals(plan.workouts.map { it.stages }, data.runningPlan.map { it.stages })
        assertEquals(3, store.strengthWeek("2027-04-12")["c"])
        val past = store.past().single()
        assertEquals("Circuito", past.name)
        assertEquals(68, past.total)
        assertFalse(store.startDue())
    }

    @Test
    fun nextCycleFollowsANewDateForTheCurrentRace() {
        currentCycle()
        store.save(build("2027-07-04", 21.1), "Meia")
        prefs.edit().putString("running_plan_race_day", "2027-04-10").putInt("running_goal_schedule_shift_days", 14).apply()
        assertTrue(store.refitNext())
        assertEquals("2027-04-12", store.next()!!.request.startDay)
        prefs.edit().putString("running_plan_race_day", "2027-06-27").apply()
        assertFalse(store.refitNext())
    }

    @Test
    fun afterTheRaceTheCycleStartsAtOnce() {
        currentCycle("2027-04-01")
        assertEquals("2027-04-01", store.nextStartDay())
        store.save(build("2027-07-04", 10.0), "10 km")
        assertNull(store.next())
        assertEquals("2027-07-04", data.goalRaceDay())
        assertEquals("2027-03-29", data.goalStartDay())
        // Quinta-feira: os dias que ja passaram ficam como estavam.
        assertEquals(2, store.strengthWeek("2027-03-29")["a"])
        assertEquals(3, store.strengthWeek("2027-03-29")["b"])
    }

    @Test
    fun legWorkoutsAreFoundByName() {
        fun plan(title: String, focus: String, card: String = "") = WorkoutPlan(title, title, focus, emptyList(), 1, card)
        assertEquals(setOf(1), Mo2CycleStore.legPlans(listOf(plan("A", "Empurrar", "legs"), plan("B", "Inferiores"))))
        assertEquals(setOf(1), Mo2CycleStore.legPlans(listOf(
            plan("Puxar", "Costas, deltoide posterior e bíceps"), plan("C", "Quadríceps, glúteos, posteriores"),
        )))
        assertEquals(setOf(0), Mo2CycleStore.legPlans(listOf(plan("A", "Dia 1", "legs"), plan("B", "Dia 2", "push"))))
    }
}
