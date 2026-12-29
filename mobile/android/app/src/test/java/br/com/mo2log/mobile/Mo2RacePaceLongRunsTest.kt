package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Mo2RacePaceLongRunsTest {
    private fun run(day: String, km: Double, race: Boolean = false, speed: Double = 8.4) =
        RunningWorkout(day, 1, "", 1, "Longão", "", "", listOf(RunningStage("Longão confortável", km, speed, "")), day, isRace = race)

    private val plan = listOf(
        run("2027-02-01", 9.0), run("2027-02-08", 11.5), run("2027-02-09", 4.0, speed = 8.8), run("2027-02-15", 12.0),
        run("2027-02-22", 10.0), run("2027-03-01", 12.5), run("2027-03-08", 10.0), run("2027-03-15", 11.0),
        run("2027-03-27", 13.0, race = true, speed = 9.6),
    )
    private val choice = Mo2RacePaceChoice(9.7, "2027-02-05")

    private fun segments(choice: Mo2RacePaceChoice = this.choice) = Mo2RacePaceLongRuns.segments(plan, choice) { it.scheduledDate }

    private fun forecast(middle: Long, maximal: Boolean) =
        Mo2RaceForecast(middle, middle, Mo2RaceEvidence("Teste", "2027-02-04", 5.0, 349L, maximal), "Alta")

    @Test
    fun theLastKilometersGrowAndSkipRecoveryAndTaper() {
        assertEquals(mapOf("2027-02-08" to 2.0, "2027-02-15" to 3.0, "2027-03-01" to 4.0), segments())
        assertEquals(emptyMap<String, Double>(), segments(Mo2RacePaceChoice(8.6, "2027-02-05")))
        assertEquals(mapOf("2027-03-01" to 2.0), segments(Mo2RacePaceChoice(9.7, "2027-02-16")))
    }

    @Test
    fun theTotalDistanceStaysAndUndoRestoresThePlan() {
        val changed = Mo2RacePaceLongRuns.apply(plan, choice) { it.scheduledDate }
        assertEquals(plan.map { it.stages.sumOf(RunningStage::distanceKm) }, changed.map { it.stages.sumOf(RunningStage::distanceKm) })
        assertEquals(listOf(9.5 to 8.4, 2.0 to 9.7), changed[1].stages.map { it.distanceKm to it.speedKmh })
        assertEquals(plan.last(), changed.last())
        assertEquals(plan, Mo2RacePaceLongRuns.undo(changed, choice, segments().keys))
    }

    @Test
    fun theSpeedComesOnlyFromATestAndNeverBeatsIt() {
        assertNull(Mo2RacePaceLongRuns.speedFor(null, 4800L, 13.0))
        assertNull(Mo2RacePaceLongRuns.speedFor(forecast(4800L, maximal = false), 4800L, 13.0))
        assertEquals(9.7, Mo2RacePaceLongRuns.speedFor(forecast(4600L, maximal = true), 4800L, 13.0)!!, 0.001)
        assertEquals(9.0, Mo2RacePaceLongRuns.speedFor(forecast(5200L, maximal = true), 4800L, 13.0)!!, 0.001)
    }

    @Test
    fun theChoiceSurvivesBeingSaved() {
        assertEquals(choice, Mo2RacePaceChoice.decode(choice.encode()))
        assertNull(Mo2RacePaceChoice.decode(null))
        assertNull(Mo2RacePaceChoice.decode("x|2027-02-05"))
    }
}
