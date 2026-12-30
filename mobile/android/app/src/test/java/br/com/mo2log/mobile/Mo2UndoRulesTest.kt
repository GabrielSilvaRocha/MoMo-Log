package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2UndoRulesTest {
    private val before = mapOf("set_logs" to "[1,2]", "selected_plan" to 1, "theme" to "dark")
    private val after = mapOf("set_logs" to "[1]", "theme" to "dark", "editor_plan" to 0)

    @Test
    fun findsChangedRemovedAndCreatedKeys() {
        assertEquals(setOf("set_logs", "selected_plan", "editor_plan"), Mo2UndoRules.changedKeys(before, after))
    }

    @Test
    fun otherDataMayChangeBeforeUndo() {
        val keys = Mo2UndoRules.changedKeys(before, after)
        assertTrue(Mo2UndoRules.canUndo(keys, after, after + ("theme" to "light")))
    }

    /** Uma serie registrada depois da exclusao nao pode sumir ao desfazer. */
    @Test
    fun newerDataBlocksUndo() {
        val keys = Mo2UndoRules.changedKeys(before, after)
        assertFalse(Mo2UndoRules.canUndo(keys, after, after + ("set_logs" to "[1,3]")))
        assertFalse(Mo2UndoRules.canUndo(emptySet(), after, after))
    }
}
