package br.com.mo2log.mobile.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2SwipeRulesTest {
    @Test
    fun shortDragReturnsAndLongDragDeletes() {
        assertFalse(Mo2SwipeRules.shouldDelete(-200f, 1000, 0f, 500f))
        assertTrue(Mo2SwipeRules.shouldDelete(-400f, 1000, 0f, 500f))
    }

    @Test
    fun quickFlingDeletesOnlyAfterAMinimumDistance() {
        assertTrue(Mo2SwipeRules.shouldDelete(-200f, 1000, -900f, 500f))
        assertFalse(Mo2SwipeRules.shouldDelete(-50f, 1000, -900f, 500f))
    }

    @Test
    fun flingBackToTheRightCancels() {
        assertFalse(Mo2SwipeRules.shouldDelete(-600f, 1000, 900f, 500f))
    }

    @Test
    fun onlyMovesLeftAndResistsWhenBlocked() {
        assertEquals(0f, Mo2SwipeRules.offsetFor(80f, 1000, true), 0f)
        assertEquals(-300f, Mo2SwipeRules.offsetFor(-300f, 1000, true), 0f)
        assertEquals(-200f, Mo2SwipeRules.offsetFor(-900f, 1000, false), 0.01f)
    }
}
