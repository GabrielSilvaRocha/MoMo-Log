package br.com.mo2log.mobile

import br.com.mo2log.mobile.ui.Mo2ProgressMemory
import br.com.mo2log.mobile.ui.Mo2ProgressMotionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2ProgressMotionRulesTest {
    @Test
    fun `preenchimento vai do ponto anterior ao novo sem recuar`() {
        var last = 0.2f
        for (time in 0L..900L step 50L) {
            val now = Mo2ProgressMotionRules.fill(0.2f, 0.6f, time, 900L, steady = false)
            assertTrue(now >= last && now <= 0.6f)
            last = now
        }
        assertEquals(0.6f, last, 0f)
    }

    @Test
    fun `ritmo constante anda igual em cada parte e duracao zero vai direto`() {
        assertEquals(0.5f, Mo2ProgressMotionRules.fill(0.4f, 0.6f, 500L, 1_000L, steady = true), 0.0001f)
        assertEquals(0.6f, Mo2ProgressMotionRules.fill(0.4f, 0.6f, 0L, 0L, steady = false), 0f)
    }

    @Test
    fun `onda se achata ao pausar e volta ao continuar`() {
        var level = 1f
        repeat(30) { level = Mo2ProgressMotionRules.waveLevel(level, waving = false, frameMillis = 16L) }
        assertEquals(0f, level, 0f)
        repeat(30) { level = Mo2ProgressMotionRules.waveLevel(level, waving = true, frameMillis = 16L) }
        assertEquals(1f, level, 0f)
    }

    @Test
    fun `memoria continua na mesma tela e recomeca em outra`() {
        Mo2ProgressMemory.enterScreen("workout")
        Mo2ProgressMemory.keep("workout_plan", 0.5f, 1f)
        Mo2ProgressMemory.enterScreen("workout")
        assertEquals(0.5f, Mo2ProgressMemory.fill("workout_plan"), 0f)
        Mo2ProgressMemory.enterScreen("home")
        assertEquals(0f, Mo2ProgressMemory.fill("workout_plan"), 0f)
    }
}
