package br.com.mo2log.mobile.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2CloudRulesTest {
    @Test
    fun screenStateStaysOnThePhoneButRecordsAndPlansSync() {
        listOf("current_tab", "selected_plan", "running_active_id", "rest_timer_end_at", "sport_x20_selected_address")
            .forEach { assertFalse(it, Mo2CloudRules.isSynced(it)) }
        listOf("set_logs", "run_logs", "custom_workout_plans", "planned_sets_2026-12-26_a_0", "running_plan_race_day", "rest_timer_duration_secs")
            .forEach { assertTrue(it, Mo2CloudRules.isSynced(it)) }
    }

    @Test
    fun fingerprintIgnoresScreenStateAndOrder() {
        val first = mapOf("set_logs" to "[1]", "goal_week_sets" to "60", "current_tab" to "home")
        val second = mapOf("current_tab" to "more", "goal_week_sets" to "60", "set_logs" to "[1]")
        assertEquals(Mo2CloudRules.fingerprint(first), Mo2CloudRules.fingerprint(second))
        assertNotEquals(Mo2CloudRules.fingerprint(first), Mo2CloudRules.fingerprint(first + ("set_logs" to "[1,2]")))
    }

    @Test
    fun freshInstallDefaultsAreNotUserData() {
        assertFalse(Mo2CloudRules.hasUserData(mapOf("custom_workout_plans" to "[{}]", "run_distance" to "5.0", "set_logs" to "[]")))
        assertTrue(Mo2CloudRules.hasUserData(mapOf("set_logs" to "[{}]")))
        assertTrue(Mo2CloudRules.hasUserData(mapOf("custom_running_plan" to "[{}]")))
    }

    @Test
    fun decidesWithoutEverOverwritingAChangedSide() {
        val base = Mo2CloudBase("r1", "a")
        fun decide(local: String, remote: Mo2RemoteFile?, base: Mo2CloudBase?, hasData: Boolean = true) =
            Mo2CloudRules.decide(Mo2CloudLocal(hasData, local), base, remote)
        fun remote(revision: String, fingerprint: String) = Mo2RemoteFile("id", revision, fingerprint)

        assertEquals(Mo2CloudDecision.NewUser, decide("x", null, null, hasData = false))
        assertEquals(Mo2CloudDecision.Upload, decide("x", null, null))
        assertEquals(Mo2CloudDecision.OfferRestore, decide("x", remote("r1", "a"), null, hasData = false))
        assertEquals(Mo2CloudDecision.Conflict, decide("x", remote("r1", "a"), null))
        assertEquals(Mo2CloudDecision.UpToDate, decide("a", remote("r1", "a"), base))
        assertEquals(Mo2CloudDecision.Upload, decide("b", remote("r1", "a"), base))
        assertEquals(Mo2CloudDecision.Download, decide("a", remote("r2", "c"), base))
        assertEquals(Mo2CloudDecision.Conflict, decide("b", remote("r2", "c"), base))
        assertEquals("envio cuja resposta se perdeu", Mo2CloudDecision.UpToDate, decide("b", remote("r2", "b"), base))
    }
}
