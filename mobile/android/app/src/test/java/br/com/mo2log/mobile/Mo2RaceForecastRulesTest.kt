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

    @Test
    fun confidenceKeepsFiveKmRulesAndAsksMoreVolumeForLongerRaces() {
        assertEquals("Alta", Mo2RaceForecastRules.confidence(5, 20.0, 5.0))
        assertEquals("Media", Mo2RaceForecastRules.confidence(2, 6.0, 5.0))
        assertEquals("Media", Mo2RaceForecastRules.confidence(5, 28.9, 13.0))
        assertEquals("Baixa", Mo2RaceForecastRules.confidence(2, 6.0, 13.0))
    }

    @Test
    fun paceToleranceAndLabelsUseTheRaceDistance() {
        assertEquals(369L, Mo2RaceForecastRules.paceSeconds(4800L, 13.0))
        assertEquals(5850L, Mo2RaceForecastRules.secondsAtSpeed(13.0, 8.0))
        assertEquals(45L, Mo2RaceForecastRules.scaledTolerance(45L, 5.0))
        assertEquals(124L, Mo2RaceForecastRules.scaledTolerance(45L, 13.0))
        assertEquals("13 km", Mo2RaceForecastRules.distanceLabel(13.0))
        assertEquals("21,1 km", Mo2RaceForecastRules.distanceLabel(21.1))
        assertEquals("42,16 km", Mo2RaceForecastRules.distanceLabel(42.16))
    }
}
