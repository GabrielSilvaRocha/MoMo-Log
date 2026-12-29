package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2RaceForecastRulesTest {
    @Test
    fun projectionFollowsTheConfiguredRaceDistance() {
        val fiveKm = Mo2RaceForecastRules.projectedSeconds(5.0, 420L, 5.0)!!
        val thirteenKm = Mo2RaceForecastRules.projectedSeconds(5.0, 420L, 13.0)!!

        assertEquals(2100L, fiveKm)
        assertEquals(5782.0, thirteenKm.toDouble(), 2.0)
        assertEquals(5460L, Mo2RaceForecastRules.projectedSeconds(13.0, 420L, 13.0))
    }

    @Test
    fun longRacesAreNotDiscardedByTheFiveKmTimeLimit() {
        assertTrue(Mo2RaceForecastRules.projectedSeconds(10.0, 420L, 42.2)!! > 7200L)
    }

    @Test
    fun implausibleRunsAreIgnoredForAnyRace() {
        assertNull(Mo2RaceForecastRules.projectedSeconds(0.5, 420L, 13.0))
        assertNull(Mo2RaceForecastRules.projectedSeconds(5.0, 0L, 13.0))
        assertNull(Mo2RaceForecastRules.projectedSeconds(5.0, 60L, 13.0))
    }

    private fun run(day: String, km: Double, pace: Long, maximal: Boolean = false) = Mo2RaceEvidence("Treino", day, km, pace, maximal)

    private fun forecast(vararg runs: Mo2RaceEvidence) = Mo2RaceForecastRules.forecast(runs.toList(), "2027-01-20", 13.0)

    @Test
    fun aHardSessionGivesARangeAndNeverHighConfidence() {
        val one = forecast(run("2027-01-07", 5.0, 385L))!!
        assertEquals(5301.0, one.slowestSeconds.toDouble(), 2.0)
        assertEquals(4877.0, one.fastestSeconds.toDouble(), 2.0)
        assertEquals("81 a 88 min", Mo2RaceForecastRules.rangeLabel(one))
        assertEquals("Baixa", one.confidence)

        // Um treino mais pesado e mais lento depois nao piora a previsao.
        val three = forecast(run("2027-01-07", 5.0, 385L), run("2027-01-14", 6.0, 420L), run("2027-01-19", 5.0, 400L))!!
        assertEquals(one.slowestSeconds, three.slowestSeconds)
        assertEquals("Média", three.confidence)
    }

    @Test
    fun theLatestTestWinsUnlessTrainingIsAlreadyFaster() {
        val test = run("2027-01-15", 5.0, 349L, maximal = true)
        val result = forecast(run("2026-12-20", 5.0, 330L, maximal = true), test, run("2027-01-19", 6.0, 400L))!!
        assertEquals(test, result.evidence)
        assertEquals("Alta", result.confidence)
        assertEquals(4806.0, result.middleSeconds.toDouble(), 3.0)

        val faster = run("2027-01-19", 6.0, 340L)
        assertEquals(faster, forecast(test, faster)!!.evidence)
    }

    @Test
    fun withoutRecentEvidenceThereIsNoForecast() {
        assertNull(forecast())
        assertNull(forecast(run("2026-11-24", 5.0, 385L)))
        assertNull(forecast(run("2027-01-21", 5.0, 385L)))
        assertNull(forecast(run("2027-01-19", 2.0, 385L)))
        assertNull(forecast(run("2027-01-19", 5.0, 60L)))
        assertNull(forecast(run("", 5.0, 385L)))
    }

    @Test
    fun paceAndLabelsUseTheRaceDistance() {
        assertEquals(369L, Mo2RaceForecastRules.paceSeconds(4800L, 13.0))
        assertEquals(1743.0, Mo2RaceForecastRules.equivalentSeconds(4800L, 13.0, 5.0).toDouble(), 1.0)
        assertEquals("13 km", Mo2RaceForecastRules.distanceLabel(13.0))
        assertEquals("21,1 km", Mo2RaceForecastRules.distanceLabel(21.1))
        assertEquals("42,16 km", Mo2RaceForecastRules.distanceLabel(42.16))
    }
}
