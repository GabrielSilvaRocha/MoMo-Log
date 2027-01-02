package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

class Mo2CyclePlannerTest {
    private val abc = listOf(
        Mo2StrengthSlot("A", 2, legs = false), Mo2StrengthSlot("B", 3, legs = false), Mo2StrengthSlot("C", 5, legs = true),
    )

    private fun request(
        km: Double, weeks: Int, start: String = "2027-03-29", days: Set<Int> = setOf(1, 2, 4, 5), longDay: Int = 1,
        longest: Double = 13.0, weekly: Double = 26.0, five: Long = 1860, target: Long? = null, previous: Double = 0.0,
    ) = Mo2CycleRequest(
        "ciclo", start, LocalDate.parse(start).plusDays(weeks * 7L - 1L).toString(), km,
        target ?: Mo2CyclePlanner.predictedSeconds(five, km), days, longDay, longest, weekly, five,
        if (previous > 0.0) LocalDate.parse(start).minusDays(2).toString() else null, previous,
    )

    private fun RunningWorkout.km() = stages.sumOf { it.distanceKm }

    @Test
    fun raceClosesThePlanWithTheExactDistanceAndTarget() {
        for (km in listOf(5.0, 7.5, 10.0, 13.0, 15.0, 21.1, 42.2)) {
            val request = request(km, 18, target = (km * 390).toLong())
            val plan = Mo2CyclePlanner.build(request, abc)
            val race = plan.workouts.last()
            assertTrue(race.isRace)
            assertEquals(request.raceDay, race.scheduledDate)
            assertEquals(km, race.km(), 0.001)
            val seconds = race.stages.sumOf { it.distanceKm / it.speedKmh * 3600.0 }
            assertEquals(request.targetSeconds.toDouble(), seconds, request.targetSeconds * 0.015)
            assertEquals(1, plan.workouts.count { it.isRace })
        }
    }

    @Test
    fun weekFollowsTheModel() {
        val plan = Mo2CyclePlanner.build(request(13.0, 14), abc)
        assertEquals(mapOf("A" to 2, "C" to 3, "B" to 4), plan.strengthDays)
        val build = plan.weeks.indexOfFirst { it.phase == Mo2CyclePhase.Build && !it.light } + 1
        val week = plan.workouts.filter { it.week == build }
        assertEquals(listOf(1, 2, 4, 5), week.map { it.dayIndex })
        assertTrue(Mo2RunAdjustment.isQuality(week.last()))
    }

    @Test
    fun fitDependsOnTheTimeLeft() {
        assertEquals(Mo2CycleFit.Enough, Mo2CyclePlanner.build(request(21.1, 14), abc).fit)
        assertEquals(Mo2CycleFit.Short, Mo2CyclePlanner.build(request(42.2, 10), abc).fit)
        assertEquals(Mo2CycleFit.Sharpen, Mo2CyclePlanner.build(request(10.0, 5), abc).fit)
        assertTrue(Mo2CyclePlanner.minimumWeeks(42.2, 8.0) > Mo2CyclePlanner.minimumWeeks(42.2, 20.0))
    }

    @Test
    fun recoveryComesFirstAndHasNoHardRuns() {
        val plan = Mo2CyclePlanner.build(request(10.0, 14, previous = 21.1), abc)
        assertEquals(listOf(Mo2CyclePhase.Recovery, Mo2CyclePhase.Recovery), plan.weeks.take(2).map { it.phase })
        assertTrue(plan.workouts.filter { it.week <= 2 }.none(Mo2RunAdjustment::isQuality))
    }

    @Test
    fun aGoalTooFastDoesNotSpeedUpTraining() {
        val five = 1860L
        val dream = Mo2CyclePlanner.build(request(21.1, 14, target = 5400, five = five), abc)
        val fastest = dream.workouts.filterNot { it.isRace }.flatMap { it.stages }.maxOf { it.speedKmh }
        assertTrue(fastest <= 5.0 / (five / 3600.0) * 1.05)
    }

    @Test
    fun marathonPredictionIsMoreCareful() {
        val half = Mo2CyclePlanner.predictedSeconds(1800, 21.1)
        assertTrue(Mo2CyclePlanner.predictedSeconds(1800, 42.2) > half * 2.1)
        assertEquals(1800L, Mo2CyclePlanner.predictedSeconds(1800, 5.0))
    }

    @Test
    fun randomCyclesStaySafe() {
        val random = Random(13_800)
        repeat(3_000) {
            val km = listOf(5.0, 6.0, 8.0, 10.0, 12.0, 13.0, 15.0, 16.0, 21.1, 25.0, 30.0, 42.2).random(random)
            val days = (1..7).shuffled(random).take(random.nextInt(3, 7)).toSet()
            val longest = random.nextInt(6, 45) / 2.0
            val request = request(
                km, 1, days = days, longDay = days.random(random), longest = longest,
                weekly = longest * (1.2 + random.nextDouble() * 2), five = random.nextLong(1080, 2700),
                previous = if (random.nextBoolean()) listOf(5.0, 13.0, 21.1, 42.2).random(random) else 0.0,
            ).let { base ->
                val start = LocalDate.parse(base.startDay).plusDays(random.nextLong(0, 7))
                base.copy(startDay = start.toString(), raceDay = start.plusDays(random.nextLong(14, 300)).toString())
            }
            check(request)
        }
    }

    private fun check(request: Mo2CycleRequest) {
        val plan = Mo2CyclePlanner.build(request, abc)
        val text = request.toString()
        val race = LocalDate.parse(request.raceDay)
        val dates = plan.workouts.map { LocalDate.parse(it.scheduledDate) }
        assertEquals(text, dates.sorted(), dates)
        assertEquals(text, dates.distinct().size, dates.size)
        assertEquals(text, plan.workouts.size, plan.workouts.map { it.id }.distinct().size)
        assertTrue(text, dates.all { !it.isBefore(LocalDate.parse(request.startDay)) && !it.isAfter(race) })
        assertFalse(text, race.minusDays(1) in dates)
        assertEquals(text, race, dates.last())
        plan.workouts.forEach { run ->
            assertEquals(text, LocalDate.parse(run.scheduledDate).dayOfWeek.value, run.dayIndex)
            assertTrue(text, run.stages.all { it.distanceKm > 0.0 && it.speedKmh in 3.0..25.0 })
            assertTrue(text, Mo2RunIntervals.split(run) == run)
        }
        val training = plan.workouts.filterNot { it.isRace }
        // Nenhuma corrida passa 10% (ou 2 km) da maior dos 30 dias anteriores.
        training.forEach { run ->
            val day = LocalDate.parse(run.scheduledDate)
            val before = training.filter {
                ChronoUnit.DAYS.between(LocalDate.parse(it.scheduledDate), day) in 1..30
            }.maxOfOrNull { it.km() } ?: 0.0
            val known = if (ChronoUnit.DAYS.between(LocalDate.parse(request.startDay), day) <= 30) maxOf(before, request.longestKm) else before
            val floor = 7.0
            assertTrue("$text ${run.scheduledDate} ${run.title} ${run.km()} > $known", run.km() <= maxOf(floor, known * 1.1 + 0.01))
        }
        // No maximo dois treinos fortes por semana, fora o longao com ritmo de prova; nada forte nos tres dias antes da prova.
        plan.weeks.indices.forEach { index ->
            val hard = training.filter { it.week == index + 1 && Mo2RunAdjustment.hardDistance(it.stages) >= 1.0 }
            assertTrue(text, hard.size <= 2 + (if (request.distanceKm >= 17.0) 1 else 0))
        }
        assertTrue(text, training.none {
            Mo2RunAdjustment.hardDistance(it.stages) >= 1.0 && ChronoUnit.DAYS.between(LocalDate.parse(it.scheduledDate), race) <= 3
        })
        plan.strengthDays["C"]?.let { assertFalse(text, it in request.runDays) }
        // A folga de 0,5 km e o arredondamento das corridas.
        plan.weeks.forEachIndexed { index, week ->
            assertTrue(text, week.distanceKm + 0.001 >= week.longKm)
            if (index > 0 && week.phase != Mo2CyclePhase.Race && request.previousRaceKm == 0.0) {
                val recent = maxOf(request.weeklyKm.takeIf { index < 4 } ?: 0.0, plan.weeks.subList(maxOf(0, index - 4), index).maxOf { it.distanceKm })
                assertTrue("$text semana ${index + 1}: ${week.distanceKm} > $recent", week.distanceKm <= maxOf(recent * 1.35, recent + 6.0, 20.0) + 0.5)
            }
        }
    }
}
