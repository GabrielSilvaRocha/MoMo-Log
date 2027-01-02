package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

class Mo2SeasonPlannerTest {
    private val start = "2027-03-29"
    private val strength = listOf(Mo2StrengthSlot("a", 2, false), Mo2StrengthSlot("b", 3, false), Mo2StrengthSlot("c", 5, true))

    private fun base(days: Set<Int> = setOf(1, 2, 4, 5), long: Int = 1) =
        Mo2CycleRequest("s", start, "", 0.0, 0, days, long, 13.0, 32.0, 1_800, "2027-03-27", 13.0)

    private fun race(day: String, km: Double, main: Boolean = true) =
        Mo2CycleRace(day, km, Mo2CyclePlanner.predictedSeconds(1_800, km), main = main)

    private fun km(run: RunningWorkout) = run.stages.sumOf { it.distanceKm }
    private fun between(first: String, second: String) = ChronoUnit.DAYS.between(LocalDate.parse(first), LocalDate.parse(second))

    @Test
    fun eachMainRaceGetsItsOwnPreparationAndRecovery() {
        val parts = Mo2SeasonPlanner.build(base(), listOf(race("2027-10-24", 42.2), race("2027-07-04", 21.1)), strength)
        assertEquals(listOf("2027-07-04", "2027-10-24"), parts.map { it.race.day })
        val second = parts[1].plan
        assertEquals("2027-07-05", second.request.startDay)
        assertEquals("2027-07-04", second.request.previousRaceDay)
        assertEquals(21.1, second.request.longestKm, 0.01)
        assertEquals(listOf(Mo2CyclePhase.Recovery, Mo2CyclePhase.Recovery), second.weeks.take(2).map { it.phase })
        assertEquals(Mo2CyclePhase.Race, second.weeks.last().phase)
        val runs = parts.flatMap { it.plan.workouts }
        assertEquals(runs.size, runs.map { it.id }.toSet().size)
        assertEquals(runs.size, runs.map { it.scheduledDate }.toSet().size)
        assertTrue(runs.none { between("2027-07-04", it.scheduledDate) in 1..3 })
        val short = Mo2SeasonPlanner.build(base(), listOf(race("2027-07-04", 21.1), race("2027-09-19", 10.0)), strength)[1].plan.weeks
        assertTrue(short.toString(), short[1].distanceKm <= short[2].distanceKm + 0.5)
    }

    @Test
    fun aLongerRaceLaterRaisesTheBaseBeforeIt() {
        val alone = Mo2SeasonPlanner.build(base(), listOf(race("2027-06-20", 5.0)), strength).first().plan
        val before = Mo2SeasonPlanner.build(base(), listOf(race("2027-06-20", 5.0), race("2027-08-29", 21.1)), strength).first().plan
        assertTrue("${alone.longestKm} ${before.longestKm}", before.longestKm > alone.longestKm)
        val shorter = Mo2SeasonPlanner.build(base(), listOf(race("2027-06-20", 21.1), race("2027-08-29", 5.0)), strength).first().plan
        assertEquals(Mo2SeasonPlanner.build(base(), listOf(race("2027-06-20", 21.1)), strength).first().plan.workouts, shorter.workouts)
    }

    @Test
    fun aTuneUpTakesThePlaceOfTheHardRun() {
        val races = listOf(race("2027-07-04", 21.1), race("2027-05-30", 10.0, main = false))
        val plain = Mo2SeasonPlanner.build(base(), races.take(1), strength).single().plan
        val part = Mo2SeasonPlanner.build(base(), races, strength).single()
        val tuneUp = part.plan.workouts.single { it.isTuneUp }
        assertEquals("2027-05-30", tuneUp.scheduledDate)
        assertEquals(10.0, km(tuneUp), 0.01)
        assertTrue(Mo2TuneUps.isRacedRun(tuneUp))
        assertFalse(tuneUp.isRace)
        val week = part.plan.workouts.filter { it.week == tuneUp.week }
        assertTrue(Mo2WeekArranger.kinds(week).none { it == Mo2RunKind.Hard })
        assertTrue(part.plan.workouts.none { it.scheduledDate in listOf("2027-05-29", "2027-05-31") })
        // O longao de segunda, dia de descanso, vai para quinta: quatro dias depois da prova e antes do longao seguinte.
        val long = plain.workouts.single { it.scheduledDate == "2027-05-31" }
        val moved = part.plan.workouts.single { it.id == long.id + "-dia" }
        assertEquals(long.stages, moved.stages)
        assertEquals("2027-06-03", moved.scheduledDate)
        assertTrue(Mo2WeekArranger.kinds(part.plan.workouts.filter { it.week == tuneUp.week + 1 }).none { it == Mo2RunKind.Hard })
        // Antes da semana da prova nada muda, e depois dela a quilometragem volta aos poucos.
        assertEquals(plain.workouts.filter { it.week < tuneUp.week }, part.plan.workouts.filter { it.week < tuneUp.week })
        val weekly = part.plan.weeks.map { it.distanceKm }
        for (week in tuneUp.week + 1..tuneUp.week + 2) {
            assertTrue("$weekly", weekly[week] <= (weekly[week - 1] + weekly[week - 2]) / 2 * 1.3 + 1.0)
        }
        assertEquals(plain.workouts, Mo2TuneUps.removeAll(part.plan.workouts, part.tuneUps, start, emptySet(), RunningWorkout::scheduledDate))
    }

    @Test
    fun aTuneUpNearTheMainRaceIsEasy() {
        val part = Mo2SeasonPlanner.build(base(), listOf(race("2027-07-04", 10.0), race("2027-06-29", 5.0, main = false)), strength).single()
        val tuneUp = part.plan.workouts.single { it.isTuneUp }
        assertEquals(1, tuneUp.stages.size)
        assertFalse(Mo2TuneUps.isRacedRun(tuneUp))
        assertEquals("2027-07-04", part.plan.workouts.last().scheduledDate)
    }

    @Test
    fun problemsAreFoundBeforeBuilding() {
        fun issue(vararg races: Mo2CycleRace) = Mo2SeasonPlanner.problem(races.toList(), start)?.issue
        assertNull(issue(race("2027-07-04", 10.0), race("2027-07-11", 5.0)))
        assertEquals(Mo2SeasonIssue.NoMain, issue(race("2027-07-04", 10.0, main = false)))
        assertEquals(Mo2SeasonIssue.SameDay, issue(race("2027-07-04", 10.0), race("2027-07-04", 5.0, main = false)))
        assertEquals(Mo2SeasonIssue.FirstTooSoon, issue(race("2027-04-10", 10.0)))
        assertEquals(Mo2SeasonIssue.TooFar, issue(race("2027-07-04", 10.0), race("2028-07-04", 5.0)))
        assertEquals(Mo2SeasonIssue.MainsTooClose, issue(race("2027-07-04", 10.0), race("2027-07-10", 5.0)))
        assertEquals(Mo2SeasonIssue.TuneUpLast, issue(race("2027-07-04", 10.0), race("2027-07-11", 5.0, main = false)))
        assertEquals(Mo2SeasonIssue.TuneUpAfterMain, issue(race("2027-07-01", 10.0), race("2027-07-04", 5.0, main = false), race("2027-08-01", 5.0)))
        assertEquals(Mo2SeasonIssue.TuneUpTooSoon, issue(race("2027-03-29", 5.0, main = false), race("2027-07-04", 10.0)))
    }

    @Test
    fun everyCombinationKeepsTheRules() {
        val first = LocalDate.parse(start)
        val kilometers = listOf(5.0, 10.0, 21.1, 42.2)
        for ((days, long) in listOf(setOf(1, 2, 4, 5) to 1, setOf(2, 4, 7) to 7, setOf(1, 2, 3, 4, 5, 6) to 6))
            for (one in kilometers) for (two in kilometers) for (gap in listOf(7L, 13L, 28L, 70L)) for (prepWeek in listOf(3L, 9L)) for (prepDay in listOf(0L, 5L, 6L)) for (prepKm in listOf(5.0, 21.1)) {
                val main = first.plusDays(12 * 7L + 6)
                val races = listOf(
                    race(main.toString(), one), race(main.plusDays(gap).toString(), two),
                    race(first.plusWeeks(prepWeek).plusDays(prepDay).toString(), prepKm, main = false),
                )
                val where = "$days $one $two $gap $prepWeek $prepDay $prepKm"
                assertNull(where, Mo2SeasonPlanner.problem(races, start))
                val parts = Mo2SeasonPlanner.build(base(days, long), races, strength)
                val runs = parts.flatMap { it.plan.workouts }
                assertEquals(where, runs.size, runs.map { it.scheduledDate }.toSet().size)
                assertEquals(where, runs.size, runs.map { it.id }.toSet().size)
                assertEquals(where, runs.map { it.scheduledDate }.sorted(), runs.map { it.scheduledDate })
                assertEquals(where, 2, runs.count { it.isRace })
                val prep = runs.single { it.isTuneUp }
                for (run in runs) {
                    assertEquals(where, LocalDate.parse(run.scheduledDate).dayOfWeek.value, run.dayIndex)
                    val away = between(prep.scheduledDate, run.scheduledDate)
                    if (run.id.endsWith("-dia")) assertTrue("$where ${run.scheduledDate}", runs.none { it.stages.sumOf { s -> s.distanceKm } >= 0.9 * km(run) && !it.isAnyRace && between(run.scheduledDate, it.scheduledDate) in 1..3 && it.title.startsWith("Long") })
                    assertFalse("$where ${run.scheduledDate}", away == -1L || away in 1..(if (prepKm > 16.0) 3 else 1))
                }
                parts.forEach { part ->
                    val request = part.plan.request
                    assertTrue(where, part.plan.workouts.all { it.scheduledDate >= request.startDay && it.scheduledDate <= part.race.day })
                    part.plan.weeks.forEachIndexed { index, week ->
                        val own = part.plan.workouts.filter { it.week == index + 1 }
                        assertTrue("$where ${week.monday}", own.all { between(week.monday, it.scheduledDate) in 0..6 })
                        assertEquals(where, own.sumOf(::km), week.distanceKm, 0.02)
                    }
                    // Fora as provas, nenhum treino passa do aumento seguro sobre o ponto de partida e o que ja foi corrido.
                    var most = request.longestKm
                    part.plan.workouts.forEach { run ->
                        if (!run.isAnyRace) assertTrue("$where ${run.scheduledDate} ${km(run)} $most", km(run) <= most * 1.1 + 0.51)
                        most = maxOf(most, km(run))
                    }
                }
            }
        assertNotNull(first)
    }

    @Test
    fun testsGoIntoLightWeeksAwayFromRaces() {
        val races = listOf(race("2027-10-24", 42.2), race("2027-07-18", 10.0, main = false))
        val without = Mo2SeasonPlanner.build(base(), races, strength).single().plan
        for (soon in listOf(false, true)) {
            val plan = Mo2SeasonPlanner.build(base().copy(tests = true, testSoon = soon), races, strength).single().plan
            val tests = plan.workouts.filter(Mo2FiveKmTests::isTest)
            assertTrue("$soon", tests.isNotEmpty())
            tests.zipWithNext().forEach { (a, b) -> assertTrue(between(a.scheduledDate, b.scheduledDate) >= 35) }
            tests.forEach {
                assertTrue(between(it.scheduledDate, "2027-10-24") >= 21)
                assertTrue(abs(between(it.scheduledDate, "2027-07-18")) >= 14)
                assertEquals(7.5, km(it), 0.01)
            }
            if (soon) assertTrue(tests.first().scheduledDate <= "2027-04-18") else assertTrue(tests.all { plan.weeks[it.week - 1].light })
            assertEquals(without.workouts.size, plan.workouts.size)
            assertEquals(without.workouts.map { it.scheduledDate }, plan.workouts.map { it.scheduledDate })
        }
        val near = Mo2SeasonPlanner.build(base().copy(tests = true, testSoon = true), listOf(race("2027-04-25", 10.0)), strength).single().plan
        assertTrue(near.workouts.none { Mo2FiveKmTests.isTest(it) && between(it.scheduledDate, "2027-04-25") < 21 })
    }

    @Test
    fun newPacesChangeOnlySpeeds() {
        val old = base().copy(raceDay = "2027-07-04", distanceKm = 21.1, targetSeconds = Mo2CyclePlanner.predictedSeconds(1_800, 21.1))
        val plan = Mo2CyclePlanner.build(old, strength)
        val from = Mo2CyclePlanner.Paces(old)
        val to = Mo2CyclePlanner.Paces(old.copy(fiveKmSeconds = 1_700))
        val fresh = Mo2CyclePlanner.build(old.copy(fiveKmSeconds = 1_700), strength)
        plan.workouts.zip(fresh.workouts).forEach { (run, expected) ->
            val changed = Mo2CyclePlanner.repace(run, from, to)
            assertEquals(run.stages.map { it.distanceKm }, changed.stages.map { it.distanceKm })
            if (run.stages.map { it.title } == expected.stages.map { it.title }) changed.stages.zip(expected.stages).forEach { (a, b) ->
                assertEquals(run.title + " " + a.title, b.speedKmh, a.speedKmh, 0.21)
            }
        }
        assertEquals(plan.workouts.last(), Mo2CyclePlanner.repace(plan.workouts.last(), from, to))
    }
}
