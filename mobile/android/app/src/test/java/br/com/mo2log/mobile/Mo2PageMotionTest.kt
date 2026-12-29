package br.com.mo2log.mobile

import br.com.mo2log.mobile.ui.Mo2Page
import br.com.mo2log.mobile.ui.Mo2PageMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2PageMotionTest {
    private val home = Mo2Page("home|", 0, 0)
    private val running = Mo2Page("running|", 2, 0)
    private val detail = Mo2Page("running|detail:r1", 2, 1)

    @Test
    fun sameScreenStaysInPlace() {
        assertTrue(Mo2PageMotion.between(running, running.copy()).stays)
    }

    @Test
    fun tabsMoveInTheDirectionOfTheBar() {
        assertEquals(1, Mo2PageMotion.between(home, running).direction)
        assertEquals(-1, Mo2PageMotion.between(running, home).direction)
        assertFalse(Mo2PageMotion.between(home, running).inner)
    }

    @Test
    fun innerScreensEnterFromTheRightAndReturnFromTheLeft() {
        val open = Mo2PageMotion.between(running, detail)
        val back = Mo2PageMotion.between(detail, running)
        assertEquals(1, open.direction)
        assertFalse(open.returns)
        assertEquals(-1, back.direction)
        assertTrue(back.returns)
    }

    /** Trocar de aba com uma tela interna aberta segue a barra e nao recupera rolagem antiga. */
    @Test
    fun leavingAnInnerScreenForAnotherTabIsATabChange() {
        val move = Mo2PageMotion.between(detail, home)
        assertEquals(-1, move.direction)
        assertFalse(move.returns)
        assertFalse(move.inner)
    }

    @Test
    fun firstScreenAndPeersOnlyAppear() {
        assertEquals(0, Mo2PageMotion.between(null, home).direction)
        val done = Mo2PageMotion.between(Mo2Page("workout|", 1, 0), Mo2Page("workout|done", 1, 0))
        assertFalse(done.stays)
        assertEquals(0, done.direction)
    }
}
