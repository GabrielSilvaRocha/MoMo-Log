package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class Mo2TrainingLoadTest {
    private val race = "2027-03-27"

    private fun level(day: String, light: Set<String> = emptySet(), raceDay: String? = race) =
        Mo2TrainingLoad.weekLevel(day, raceDay, light)

    @Test
    fun raceWeekFollowsTheConfiguredDate() {
        assertEquals(Mo2LoadLevel.Normal, level("2027-03-20"))
        assertEquals(Mo2LoadLevel.RaceWeek, level("2027-03-22"))
        assertEquals(Mo2LoadLevel.RaceWeek, level(race))
        assertEquals(Mo2LoadLevel.Normal, level("2027-03-28"))
        assertEquals(Mo2LoadLevel.Normal, level("2027-03-24", raceDay = null))
        assertEquals(Mo2LoadLevel.RaceWeek, level("2027-04-05", raceDay = "2027-04-06"))
    }

    @Test
    fun markedWeekGoesFromMondayToSundayAndRaceWeekWins() {
        val light = setOf("2027-01-11", "2027-03-22")
        assertEquals(Mo2LoadLevel.Normal, level("2027-01-10", light))
        assertEquals(Mo2LoadLevel.LightWeek, level("2027-01-11", light))
        assertEquals(Mo2LoadLevel.LightWeek, level("2027-01-17", light))
        assertEquals(Mo2LoadLevel.Normal, level("2027-01-18", light))
        assertEquals(Mo2LoadLevel.RaceWeek, level("2027-03-24", light))
        assertEquals(Mo2LoadLevel.Normal, level("data", light))
    }

    @Test
    fun checkInNeverMakesAReducedWeekHeavier() {
        assertEquals(Mo2LoadLevel.Normal, Mo2TrainingLoad.dayLevel(Mo2LoadLevel.Normal, ""))
        assertEquals(Mo2LoadLevel.Normal, Mo2TrainingLoad.dayLevel(Mo2LoadLevel.Normal, "green"))
        assertEquals(Mo2LoadLevel.Tired, Mo2TrainingLoad.dayLevel(Mo2LoadLevel.Normal, "yellow"))
        assertEquals(Mo2LoadLevel.RaceWeek, Mo2TrainingLoad.dayLevel(Mo2LoadLevel.RaceWeek, "yellow"))
        assertEquals(Mo2LoadLevel.Exhausted, Mo2TrainingLoad.dayLevel(Mo2LoadLevel.LightWeek, "red"))
        for (sets in 1..8) for (week in listOf(Mo2LoadLevel.LightWeek, Mo2LoadLevel.RaceWeek)) {
            assertEquals(true, Mo2TrainingLoad.sets(sets, week) <= Mo2TrainingLoad.sets(sets, Mo2LoadLevel.Tired))
        }
    }

    @Test
    fun onlyTheNumberOfSetsChangesInTheTarget() {
        assertEquals("2 x 8-10", Mo2TrainingLoad.target("3 x 8-10", Mo2LoadLevel.Tired))
        assertEquals("3 x 10-12 cada lado", Mo2TrainingLoad.planTarget("2 x 10-12 cada lado"))
        assertEquals("4 x 8-10", Mo2TrainingLoad.planTarget("4 x 8-10"))
        assertEquals("1 x 10 min", Mo2TrainingLoad.planTarget("1 x 10 min"))
        assertEquals("10 min", Mo2TrainingLoad.planTarget("10 min"))
        assertEquals("3 x 8-10", Mo2TrainingLoad.target("4 x 8-10", Mo2LoadLevel.Tired))
        assertEquals("2 x 8-10", Mo2TrainingLoad.target("4 x 8-10", Mo2LoadLevel.LightWeek))
        assertEquals("3x12", Mo2TrainingLoad.target("5x12", Mo2LoadLevel.LightWeek))
        assertEquals("2 x 30 s", Mo2TrainingLoad.target("4 x 30 s", Mo2LoadLevel.RaceWeek))
        assertEquals("1 x 20", Mo2TrainingLoad.target("1 x 20", Mo2LoadLevel.Exhausted))
        assertEquals("10 min", Mo2TrainingLoad.target("10 min", Mo2LoadLevel.RaceWeek))
    }

    @Test
    fun anyPlanIsReducedWithoutChangingTheSavedOne() {
        val saved = Mo2FiveKmPlan.strengthPlans()[1].copy(id = "13k-2027-strength-b")
        val copy = saved.copy()
        val reduced = Mo2TrainingLoad.plan(saved, Mo2LoadLevel.RaceWeek)
        assertEquals(true, reduced.exercises.all { it.target.startsWith("2 x") })
        assertEquals(saved.exercises.map { it.name }, reduced.exercises.map { it.name })
        assertEquals(saved.title, reduced.title)
        assertEquals(copy, saved)
        assertSame(saved, Mo2TrainingLoad.plan(saved, Mo2LoadLevel.Normal))
    }

    @Test
    fun reducedLoadUsesAWeightThatExists() {
        fun load(base: Double, level: Mo2LoadLevel, step: Double, weights: List<Double>? = null) =
            Mo2TrainingLoad.load(base, level, weights, step)
        assertEquals(17.5, load(20.0, Mo2LoadLevel.LightWeek, 2.5), 0.001)
        assertEquals(15.0, load(20.0, Mo2LoadLevel.Exhausted, 2.5), 0.001)
        assertEquals(55.0, load(60.0, Mo2LoadLevel.RaceWeek, 5.0), 0.001)
        assertEquals(10.0, load(12.5, Mo2LoadLevel.RaceWeek, 2.5), 0.001)
        assertEquals(1.0, load(1.0, Mo2LoadLevel.RaceWeek, 1.0), 0.001)
        assertEquals(20.0, load(20.0, Mo2LoadLevel.Tired, 2.5), 0.001)
        assertEquals(0.0, load(0.0, Mo2LoadLevel.Exhausted, 2.5), 0.001)
        assertEquals(18.0, load(20.0, Mo2LoadLevel.LightWeek, 2.5, listOf(14.0, 18.0, 20.0)), 0.001)
        assertEquals(20.0, load(20.0, Mo2LoadLevel.LightWeek, 2.5, listOf(20.0, 24.0)), 0.001)
    }

    @Test
    fun checkInEasesTheRunButNeverTheRace() {
        val runs = Mo2FiveKmPlan.runningWorkouts()
        val run = runs.first { !it.isRace }
        val tired = Mo2TrainingLoad.run(run, "yellow")
        assertEquals(run.stages.map { it.distanceKm }, tired.stages.map { it.distanceKm })
        assertEquals(true, run.stages.zip(tired.stages).all { (plan, day) -> day.speedKmh < plan.speedKmh })
        val exhausted = Mo2TrainingLoad.run(run, "red")
        assertEquals(run.stages.sumOf { it.distanceKm } * 0.6, exhausted.stages.sumOf { it.distanceKm }, 0.05)
        assertEquals(run.id, exhausted.id)
        assertSame(run, Mo2TrainingLoad.run(run, "green"))
        val race = runs.single { it.isRace }
        assertSame(race, Mo2TrainingLoad.run(race, "red"))
    }

    @Test
    fun markedWeeksFollowTheRaceDate() {
        assertEquals(setOf("2027-01-18"), Mo2TrainingLoad.shiftWeeks(setOf("2027-01-11"), 7L))
        assertEquals(setOf("2027-01-11"), Mo2TrainingLoad.shiftWeeks(setOf("2027-01-11"), 1L))
        assertEquals(setOf("2027-01-04"), Mo2TrainingLoad.shiftWeeks(setOf("2027-01-11"), -6L))
        assertEquals("2026-12-28", Mo2TrainingLoad.mondayOf("2027-01-03"))
    }

    @Test
    fun aRunAfterMissedWeeksGrowsAtMostTenPercent() {
        assertEquals(9.5, Mo2TrainingLoad.returnDistance(9.5, 8.5), 0.001)
        assertEquals(8.8, Mo2TrainingLoad.returnDistance(11.0, 8.0), 0.001)
        assertEquals(5.5, Mo2TrainingLoad.returnDistance(11.0, 4.0), 0.001)
        assertEquals(5.0, Mo2TrainingLoad.returnDistance(10.0, 0.0), 0.001)
        assertEquals(6.0, Mo2TrainingLoad.returnDistance(6.0, 12.0), 0.001)
    }

    @Test
    fun aShorterRunKeepsPaceAndFixesTheTitle() {
        fun run(title: String, race: Boolean = false) =
            RunningWorkout("r", 1, "Segunda", 1, title, "", "", listOf(RunningStage("Longão", 11.0, 8.4, "")), isRace = race)
        val shorter = Mo2TrainingLoad.shorten(run("Longão leve — 11 km"), 0.8)
        assertEquals("Longão leve — 8.8 km".replace('.', ','), shorter.title)
        assertEquals(8.8, shorter.stages.single().distanceKm, 0.001)
        assertEquals(8.4, shorter.stages.single().speedKmh, 0.001)
        assertEquals("3 × 1 km", Mo2TrainingLoad.shorten(run("3 × 1 km"), 0.8).title)
        assertEquals(11.0, Mo2TrainingLoad.shorten(run("Prova", race = true), 0.8).stages.single().distanceKm, 0.001)
    }

    private val weeklyKm = listOf(21.9, 24.1, 19.8, 24.3, 26.2, 20.5, 28.0, 26.5, 24.2, 26.5, 26.0, 16.5, 23.9)
        .mapIndexed { index, km -> java.time.LocalDate.parse("2026-12-28").plusWeeks(index.toLong()).toString() to km }.toMap()

    @Test
    fun lightWeeksFollowTheRunningPlan() {
        assertEquals(
            listOf("2027-01-11", "2027-02-01", "2027-02-22", "2027-03-15"),
            Mo2TrainingLoad.suggestLightWeeks(weeklyKm, "2027-03-27", "2026-12-29"),
        )
        // A semana que ja comecou fica de fora.
        assertEquals(
            listOf("2027-02-01", "2027-02-22", "2027-03-15"),
            Mo2TrainingLoad.suggestLightWeeks(weeklyKm, "2027-03-27", "2027-01-12"),
        )
        assertEquals(emptyList<String>(), Mo2TrainingLoad.suggestLightWeeks(weeklyKm, null, "2026-12-29"))
        assertEquals(emptyList<String>(), Mo2TrainingLoad.suggestLightWeeks(weeklyKm, "2027-03-27", "2027-03-20"))
        assertEquals(emptyList<String>(), Mo2TrainingLoad.suggestLightWeeks(emptyMap(), "2027-03-27", "2026-12-29"))
    }
}
