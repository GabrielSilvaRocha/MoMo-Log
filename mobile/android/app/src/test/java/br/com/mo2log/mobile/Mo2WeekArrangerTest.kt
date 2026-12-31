package br.com.mo2log.mobile

import br.com.mo2log.mobile.Mo2RunKind.Easy
import br.com.mo2log.mobile.Mo2RunKind.Hard
import br.com.mo2log.mobile.Mo2RunKind.Long
import br.com.mo2log.mobile.Mo2RunKind.Race
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2WeekArrangerTest {
    private val abc = listOf(
        Mo2StrengthSlot("A", 2, legs = false),
        Mo2StrengthSlot("B", 3, legs = false),
        Mo2StrengthSlot("C", 5, legs = true),
    )
    private val fourRuns = runs(1 to Long, 2 to Easy, 4 to Hard, 5 to Easy)

    @Test
    fun currentCycleBecomesTheModelWeek() {
        val week = Mo2WeekArranger.arrange(fourRuns, abc, moveRuns = true, nextMonday = Long)
        assertEquals(mapOf("A" to 2, "C" to 3, "B" to 4), week.strength)
        assertEquals(mapOf("run-1" to 1, "run-2" to 2, "run-4" to 5, "run-5" to 4), week.runs)
    }

    @Test
    fun movedRunBringsTheStrengthAlong() {
        // A corrida de terca passou para quarta: pernas nao podem ficar na quarta.
        val week = Mo2WeekArranger.arrange(
            runs(1 to Long, 3 to Easy, 4 to Easy, 5 to Hard),
            listOf(abc[0], abc[1].copy(day = 4), abc[2].copy(day = 3)), moveRuns = false, nextMonday = Long,
        )
        assertEquals(2, week.strength["C"])
        assertEquals(1, week.runs["run-1"])
        assertEquals(3, week.runs["run-3"])
    }

    @Test
    fun noFreeDayLeavesLegsOut() {
        val week = Mo2WeekArranger.arrange((1..7).map { Mo2RunSlot("run-$it", it, Easy) }, abc, moveRuns = true)
        assertEquals(setOf("A", "B"), week.strength.keys)
        assertEquals(listOf("C"), week.skipped(abc).map { it.id })
    }

    @Test
    fun raceWeekKeepsLegsAwayAndTheEveFree() {
        // Prova no sabado: vespera na sexta.
        val week = Mo2WeekArranger.arrange(runs(2 to Easy, 4 to Easy, 6 to Race), abc, moveRuns = false, raceDay = 6)
        assertTrue(week.strength.values.none { it in 5..6 })
        assertTrue(week.strength["C"]?.let { it <= 2 } != false)
    }

    @Test
    fun raceOnMondayProtectsTheSundayBefore() {
        val sunday = listOf(Mo2StrengthSlot("A", 7, legs = false))
        assertFalse(Mo2WeekArranger.arrange(emptyList(), sunday, moveRuns = false, raceDay = 8).strength["A"] == 7)
    }

    @Test
    fun theDayAfterTheRaceIsForRest() {
        val saturday = Mo2WeekArranger.arrange(runs(1 to Easy, 2 to Easy, 4 to Easy, 6 to Race), abc, moveRuns = false, raceDay = 6)
        assertTrue(saturday.strength.values.none { it in 5..7 })
        val sundayBefore = Mo2WeekArranger.arrange(emptyList(), listOf(abc[0].copy(day = 1), abc[2].copy(day = 2)), moveRuns = false, raceDay = 0)
        assertTrue(sundayBefore.strength.getValue("A") > 1)
        assertTrue(sundayBefore.strength.getValue("C") > 2)
    }

    @Test
    fun aGentleProgressionStillCountsAsHard() {
        fun run(vararg stages: Pair<Double, Double>) =
            RunningWorkout("x", 1, "", 1, "", "", "", stages.map { RunningStage("Trecho", it.first, it.second, "") })
        val week = listOf(run(12.0 to 8.4), run(5.0 to 8.8), run(3.0 to 9.0, 3.0 to 9.7), run(4.5 to 8.6))
        assertEquals(listOf(Long, Easy, Hard, Easy), Mo2WeekArranger.kinds(week))
    }

    @Test
    fun doneStrengthStaysAndNothingMovesToThePast() {
        val week = Mo2WeekArranger.arrange(
            fourRuns, listOf(abc[0].copy(fixed = true), abc[1].copy(day = 4), abc[2]), moveRuns = false, firstDay = 4,
        )
        assertEquals(2, week.strength["A"])
        assertTrue(week.strength.filterKeys { it != "A" }.values.all { it >= 4 })
    }

    @Test
    fun everyCombinationRespectsTheLegRule() {
        val kinds = listOf(null, Easy, Hard, Long)
        for (code in 0 until 4 * 4 * 4 * 4 * 4 * 4 * 4 step 3) {
            var rest = code
            val runs = (1..7).mapNotNull { day ->
                val kind = kinds[rest % 4].also { rest /= 4 }
                kind?.let { Mo2RunSlot("run-$day", day, it) }
            }
            if (runs.size > 5) continue
            val week = Mo2WeekArranger.arrange(runs, abc, moveRuns = true)
            assertFalse("$runs", week.strength["C"]?.let { it in week.runs.values } == true)
            assertEquals(runs.map { it.day }.toSet(), week.runs.values.toSet())
            assertEquals("$runs", 3, week.strength.size)
        }
    }

    @Test
    fun recognisesTheKindOfEachRun() {
        fun run(vararg stages: Pair<Double, Double>, title: String = "Etapa") = RunningWorkout(
            "x", 1, "", 1, "", "", "", stages.mapIndexed { i, s -> RunningStage("$title $i", s.first, s.second, "") },
        )
        val strides = RunningWorkout("s", 1, "", 1, "", "", "", listOf(
            RunningStage("Leve", 3.0, 8.0, ""), RunningStage("Aceleração 1", 0.1, 11.0, ""),
            RunningStage("Aceleração 2", 0.1, 11.0, ""), RunningStage("Aceleração 3", 0.1, 11.0, ""),
        ))
        val tempo = run(1.5 to 8.0, 3.0 to 10.0, 1.0 to 7.0)
        assertEquals(listOf(Long, Easy, Hard, Easy), Mo2WeekArranger.kinds(listOf(run(9.0 to 8.0), strides, tempo, run(4.0 to 8.0))))
        assertEquals(listOf(Easy, Easy), Mo2WeekArranger.kinds(listOf(run(5.0 to 8.0), run(5.0 to 8.0))))
    }

    private fun runs(vararg days: Pair<Int, Mo2RunKind>) = days.map { Mo2RunSlot("run-${it.first}", it.first, it.second) }
}
