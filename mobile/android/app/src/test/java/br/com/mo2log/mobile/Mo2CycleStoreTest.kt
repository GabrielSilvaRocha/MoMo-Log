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

    private fun base(): Mo2CycleRequest {
        val base = store.baseline()
        val (days, longDay) = store.usualDays()
        val previous = store.waitsForRace()
        return Mo2CycleRequest(
            "cycle-1", store.nextStartDay(), "", 0.0, 0, days, longDay, base.longestKm, base.weeklyKm, base.fiveKmSeconds,
            data.goalRaceDay().takeIf { previous }, if (previous) 13.0 else 0.0,
        )
    }

    private fun season(vararg races: Mo2CycleRace) = Mo2SeasonPlanner.build(base(), races.toList(), store.strengthSlots())

    private fun season(race: String, km: Double, name: String = "") = season(Mo2CycleRace(race, km, 7200, name))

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
        val parts = season("2027-07-04", 21.1, "Meia de julho")
        val plan = parts.single().plan
        assertEquals("2027-03-29", plan.request.startDay)
        assertEquals(13.0, plan.request.longestKm, 0.0)
        val running = prefs.getString("custom_running_plan", "")
        store.save(parts)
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
        store.save(season("2027-07-04", 21.1))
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
        store.save(season("2027-07-04", 10.0))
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

    private val tenK = Mo2CycleRace("2027-02-14", 10.0, 3_600, "10 km de fevereiro", main = false)

    @Test
    fun aTuneUpEntersTheCurrentPlanAndLeavesIt() {
        currentCycle()
        store.applyRearrangement(store.rearrangement()!!)
        val before = data.runningPlan
        val raw = prefs.getString("custom_running_plan", "")
        val edit = store.editTuneUps(listOf(tenK))
        assertEquals(raw, prefs.getString("custom_running_plan", ""))
        assertEquals(listOf("2027-02-08", "2027-02-15"), edit.weeks.map { it.monday })
        store.apply(edit)
        assertEquals(listOf(tenK), store.openTuneUps())
        val prep = data.runningPlan.single { it.isTuneUp }
        assertEquals("2027-02-14", data.scheduledDayFor(prep))
        assertEquals(10.0, data.totalRunDistance(prep), 0.01)
        assertTrue(data.runningPlan.none { data.scheduledDayFor(it) == "2027-02-15" })
        for (monday in listOf("2027-02-08", "2027-02-15")) {
            val week = store.strengthWeek(monday)
            assertEquals(edit.weeks.first { it.monday == monday }.strengthAfter, week)
            val legs = data.addDays(monday, week.getValue("c") - 1)
            assertFalse(data.runningPlan.any { data.scheduledDayFor(it) == legs })
            assertEquals(if (monday == "2027-02-08") 3 else 5, week["c"])
        }
        store.apply(store.editTuneUps(emptyList()))
        assertEquals(before, data.runningPlan)
        assertTrue(store.tuneUps().isEmpty())
    }

    @Test
    fun tuneUpsSurviveTheNewWeekAndTheShift() {
        currentCycle()
        prefs.edit().putInt("running_goal_schedule_shift_days", 7).putString("running_plan_race_day", "2027-04-03").apply()
        val clean = data.runningPlan.map { it.id to data.scheduledDayFor(it) }
        store.apply(store.editTuneUps(listOf(tenK, tenK.copy(day = "2027-03-07", name = ""))))
        assertEquals(listOf("2027-02-14", "2027-03-07"), data.runningPlan.filter { it.isTuneUp }.map(data::scheduledDayFor))
        val races = store.takeOutTuneUps()
        assertEquals(clean, data.runningPlan.map { it.id to data.scheduledDayFor(it) })
        store.putBackTuneUps(races)
        store.applyRearrangement(store.rearrangement()!!)
        assertEquals(listOf("2027-02-14", "2027-03-07"), store.openTuneUps().map { it.day })
        assertEquals(1, data.runningPlan.count { data.scheduledDayFor(it) == "2027-02-14" })
    }

    @Test
    fun aRunAlreadyDoneIsNeverTouchedByATuneUp() {
        currentCycle("2027-02-11")
        prefs.edit().putString("run_logs", """[{"day":"2027-02-11","run_workout_id":"r10-4","distance":5.5,"duration_seconds":2000}]""").apply()
        val before = data.runningPlan.filter { data.scheduledDayFor(it) <= "2027-02-11" }
        store.apply(store.editTuneUps(listOf(tenK)))
        assertEquals(before, data.runningPlan.filter { data.scheduledDayFor(it) <= "2027-02-11" })
    }

    @Test
    fun severalRacesWaitTheirTurn() {
        currentCycle()
        store.save(season(
            Mo2CycleRace("2027-07-04", 21.1, 7_200, "Meia"), Mo2CycleRace("2027-05-30", 10.0, 3_300, main = false),
            Mo2CycleRace("2027-09-19", 10.0, 3_200, "Dez"),
        ))
        assertEquals(listOf("Meia", "Dez"), store.upcoming().map { it.name })
        assertEquals(listOf("2027-05-30", "2027-07-04", "2027-09-19"), store.upcomingRaces().map { it.day })
        assertEquals(listOf(false, true, true), store.upcomingRaces().map { it.main })
        goTo("2027-03-29")
        assertTrue(store.startDue())
        assertEquals("2027-07-04", data.goalRaceDay())
        assertEquals(listOf("2027-05-30"), store.openTuneUps().map { it.day })
        assertEquals("Dez", store.next()!!.name)
        // Um dia depois da prova anterior ainda nao tem musculacao, mesmo com a meta ja na prova seguinte.
        assertTrue(store.strengthWeek("2027-03-29").values.none { it == 0 })
        goTo("2027-07-05")
        assertTrue(store.startDue())
        assertEquals("2027-09-19", data.goalRaceDay())
        assertTrue(store.upcoming().isEmpty())
        assertTrue(store.strengthWeek("2027-07-05").values.none { it == 1 })
        assertTrue((store.strengthWeek("2027-07-05")["c"] ?: 7) > 2)
        assertEquals(listOf("Meia", "Circuito"), store.past().map { it.name })
    }

    @Test
    fun aLongAbsenceSkipsRacesAlreadyGone() {
        currentCycle()
        store.save(season(Mo2CycleRace("2027-05-30", 10.0, 3_300, "Dez"), Mo2CycleRace("2027-09-19", 21.1, 7_200, "Meia")))
        goTo("2027-06-15")
        assertTrue(store.startDue())
        assertEquals("2027-09-19", data.goalRaceDay())
        assertFalse(store.startDue())
    }

    @Test
    fun movingTheRaceRewritesOnlyWhatComesNext() {
        currentCycle("2027-04-01")
        assertNull("plano de fora do app", store.current())
        assertNull(store.moveRace("2027-07-18"))
        store.save(season(
            Mo2CycleRace("2027-07-04", 21.1, 7_200, "Meia"), Mo2CycleRace("2027-05-30", 10.0, 3_300, main = false),
            Mo2CycleRace("2027-09-19", 10.0, 3_200, "Dez"),
        ))
        goTo("2027-05-05")
        val past = data.runningPlan.filter { data.scheduledDayFor(it) < "2027-05-10" }
        val edit = store.moveRace("2027-07-25")!!
        assertEquals("2027-07-04", data.goalRaceDay())
        assertTrue(edit.weeks.all { it.monday >= "2027-05-10" })
        store.apply(edit)
        assertTrue(store.refitNext())
        assertEquals("2027-07-25", data.goalRaceDay())
        assertEquals(past.map { it.id to it.stages }, data.runningPlan.take(past.size).map { it.id to it.stages })
        assertEquals("2027-07-25", data.scheduledDayFor(data.runningPlan.single { it.isRace }))
        assertEquals(listOf("2027-05-30"), store.openTuneUps().map { it.day })
        assertEquals(6, data.currentRunningPlanWeek())
        assertEquals(data.runningPlan.size, data.runningPlan.map { it.id }.toSet().size)
        data.runningPlan.forEach {
            assertEquals((data.signedDaysBetween("2027-03-29", data.scheduledDayFor(it))!! / 7).toInt() + 1, it.week)
        }
        assertEquals("2027-07-26", store.next()!!.request.startDay)
        // Mais uma vez, e agora a de preparo nao cabe mais.
        val again = store.moveRace("2027-05-23")!!
        assertEquals(listOf("2027-05-30"), again.droppedTuneUps.map { it.day })
        store.apply(again)
        assertTrue(store.tuneUps().isEmpty())
        assertEquals("2027-05-23", data.goalRaceDay())
    }

    private fun log(day: String, run: RunningWorkout?, km: Double, seconds: Long, extra: String = "") =
        """{"day":"$day","run_workout_id":"${run?.id.orEmpty()}","distance":$km,"duration_seconds":$seconds$extra}"""

    private fun halfCycle() {
        currentCycle("2027-04-01")
        val races = listOf(Mo2CycleRace("2027-07-04", 21.1, 7_800, "Meia"), Mo2CycleRace("2027-09-19", 10.0, 3_400, "Dez"))
        store.save(Mo2SeasonPlanner.build(base().copy(longestKm = 13.0, weeklyKm = 32.0, tests = true, testSoon = true, paceDay = "2027-04-01"), races, store.strengthSlots()))
    }

    @Test
    fun aTestTakesAHardRunOfTheCurrentPlanAndGivesItBack() {
        currentCycle()
        val before = data.runningPlan
        val seat = store.testSeats().first()
        assertTrue(seat.id.endsWith("-4"))
        assertTrue(store.testSeats().all { data.scheduledDayFor(it) > "2026-12-31" && data.scheduledDayFor(it) <= "2027-03-06" })
        prefs.edit().putString("running_distance_scale", "0.9").apply()
        store.addTest(seat)
        val test = store.nextTest()!!
        assertEquals(data.scheduledDayFor(seat), data.scheduledDayFor(test))
        assertEquals(7.5, data.totalRunDistance(test), 0.01)
        store.applyRearrangement(store.rearrangement()!!)
        prefs.edit().putString("running_distance_scale", "1.0").apply()
        store.removeTest(store.nextTest()!!)
        assertNull(store.nextTest())
        assertEquals(before.map { it.id to it.stages }.toSet(), data.runningPlan.map { it.id to it.stages }.toSet())
    }

    @Test
    fun aTestResultAsksForNewPacesOnce() {
        halfCycle()
        val test = store.nextTest()!!
        val day = data.scheduledDayFor(test)
        goTo(day)
        assertNull(store.paceOffer())
        val five = store.current()!!.fiveKmSeconds
        prefs.edit().putString("run_logs", "[" + log(day, test, 7.5, 3_000) + "]").apply()
        assertNotNull(data.unansweredTest())
        prefs.edit().putString("run_logs", "[" + log(day, test, 7.5, 3_000, ",\"five_km_seconds\":${five - 120}") + "]").apply()
        assertNull(data.unansweredTest())
        val offer = store.paceOffer()!!
        assertEquals(five - 120, offer.secondsAfter)
        val before = data.runningPlan
        val later = store.next()!!
        store.applyPaces(offer)
        assertNull(store.paceOffer())
        before.zip(data.runningPlan).forEach { (old, new) ->
            assertEquals(old.id to old.stages.map { it.distanceKm }, new.id to new.stages.map { it.distanceKm })
            if (data.scheduledDayFor(old) <= day || old.isRace) assertEquals(old, new)
            else assertTrue(old.title, new.stages.first().speedKmh > old.stages.first().speedKmh)
        }
        assertEquals(later.race, store.next()!!.race)
        assertTrue(store.next()!!.workouts.first().stages.first().speedKmh > later.workouts.first().stages.first().speedKmh)
    }

    @Test
    fun theRacePaceFollowsTheNextCycle() {
        halfCycle()
        goTo("2027-07-04")
        val race = data.runningPlan.single { it.isRace }
        prefs.edit().putString("run_logs", "[" + log("2027-07-04", race, 21.1, 6_900, ",\"is_race\":true") + "]").apply()
        goTo("2027-07-05")
        assertTrue(store.startDue())
        assertEquals("2027-07-04", store.paceOffer()!!.evidence.day)
        store.dismissPaces(store.paceOffer()!!)
        assertNull(store.paceOffer())
    }

    @Test
    fun missedWeeksOfferAGentlerPlan() {
        halfCycle()
        val done = data.runningPlan.filter { data.scheduledDayFor(it) < "2027-05-03" }
            .joinToString(",") { log(data.scheduledDayFor(it), it, data.totalRunDistance(it), 2_400) }
        prefs.edit().putString("run_logs", "[$done]").apply()
        goTo("2027-05-05")
        assertEquals(0, store.missedWeeks())
        goTo("2027-05-12")
        assertEquals(1, store.missedWeeks())
        assertNull(store.restartOffer())
        goTo("2027-05-19")
        assertEquals(2, store.missedWeeks())
        val edit = store.restartOffer()!!
        val planned = data.runningPlan.filter { data.scheduledDayFor(it) in "2027-05-24".."2027-05-30" }.sumOf(data::totalRunDistance)
        val kept = data.runningPlan.filter { data.scheduledDayFor(it) < "2027-05-19" }.map { it.id }
        val later = store.next()!!.workouts.map { it.title to it.scheduledDate }
        // Nenhuma corrida que sobra na semana fica maior do que era.
        fun rest() = data.runningPlan.filter { data.scheduledDayFor(it) in "2027-05-19".."2027-05-23" }
            .associate { data.scheduledDayFor(it) to data.totalRunDistance(it) }
        val remaining = rest()
        store.apply(edit)
        rest().forEach { (day, km) -> assertTrue("$day $km $remaining", km <= remaining.getValue(day)) }
        assertTrue(store.refitNext())
        assertEquals(later, store.next()!!.workouts.map { it.title to it.scheduledDate })
        assertEquals(kept, data.runningPlan.take(kept.size).map { it.id })
        assertEquals("2027-05-19", edit.from)
        val week = data.runningPlan.filter { data.scheduledDayFor(it) in "2027-05-19".."2027-05-23" }
        assertTrue(week.isNotEmpty() && week.sumOf(data::totalRunDistance) < 15.0)
        assertTrue(data.runningPlan.all { it.week == (data.signedDaysBetween("2027-03-29", data.scheduledDayFor(it))!! / 7).toInt() + 1 })
        val now = data.runningPlan.filter { data.scheduledDayFor(it) in "2027-05-24".."2027-05-30" }.sumOf(data::totalRunDistance)
        assertTrue("$now $planned", now < planned)
        assertEquals("2027-07-04", data.goalRaceDay())
        assertNull(store.restartOffer())
    }
}
