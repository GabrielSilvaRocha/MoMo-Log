package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2RacePacePlanTest {
    @Test
    fun `13 km em 80 minutos fecha no tempo e acelera no fim`() {
        val splits = Mo2RacePacePlan.splits(13.0, 4800)
        assertEquals(13, splits.size)
        assertEquals(4800L, splits.last().elapsedSeconds)
        assertEquals(listOf(380L, 380L, 369L), splits.take(3).map { it.paceSecondsPerKm })
        assertTrue(splits.takeLast(4).all { it.paceSecondsPerKm in 360L..368L })
    }

    @Test
    fun `os tempos sempre somam a meta e nunca voltam`() {
        for (distance in listOf(0.8, 1.0, 3.0, 4.0, 5.0, 10.0, 13.0, 21.1, 42.195)) {
            val target = (distance * 371).toLong()
            val splits = Mo2RacePacePlan.splits(distance, target)
            assertEquals(target, splits.last().elapsedSeconds)
            assertEquals(distance, splits.sumOf { it.distanceKm }, 0.001)
            assertTrue(splits.zipWithNext().all { (first, second) -> second.elapsedSeconds > first.elapsedSeconds })
            assertTrue("$distance", splits.all { it.paceSecondsPerKm in 340L..400L })
        }
    }

    @Test
    fun `ultimo trecho quebrado mantem o ritmo por quilometro`() {
        val splits = Mo2RacePacePlan.splits(21.1, 7800)
        assertEquals(22, splits.size)
        assertEquals(0.1, splits.last().distanceKm, 0.0001)
    }

    @Test
    fun `sem distancia ou meta nao ha plano`() {
        assertTrue(Mo2RacePacePlan.splits(0.0, 4800).isEmpty())
        assertTrue(Mo2RacePacePlan.splits(13.0, 0).isEmpty())
    }
}
