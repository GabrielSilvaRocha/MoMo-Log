package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2PersonalPlanRulesTest {
    @Test
    fun configuredWorkoutDayWinsOverLegacyText() {
        assertEquals(5, Mo2PersonalPlanRules.resolveWorkoutDay(5, "Terca - Peito", 0))
    }

    @Test
    fun legacyWorkoutDayIsRecoveredFromPortugueseFocus() {
        assertEquals(2, Mo2PersonalPlanRules.resolveWorkoutDay(0, "Terca - Peito", 0))
        assertEquals(6, Mo2PersonalPlanRules.resolveWorkoutDay(0, "Sabado - Costas", 0))
    }

    @Test
    fun legacyWorkoutDayFallsBackToOriginalSchedule() {
        assertEquals(2, Mo2PersonalPlanRules.resolveWorkoutDay(0, "Sem dia", 0))
        assertEquals(4, Mo2PersonalPlanRules.resolveWorkoutDay(0, "Sem dia", 1))
        assertEquals(6, Mo2PersonalPlanRules.resolveWorkoutDay(0, "Sem dia", 2))
    }

    @Test
    fun mediaLinksAcceptHttpsDeduplicateAndPreserveOrder() {
        val result = Mo2PersonalPlanRules.validateMediaLinks(
            "https://cdn.test/a.gif\nhttps://cdn.test/b.jpg; https://cdn.test/a.gif",
        )

        assertTrue(result.isValid)
        assertEquals(listOf("https://cdn.test/a.gif", "https://cdn.test/b.jpg"), result.links)
    }

    @Test
    fun mediaLinksRejectClearTextUrls() {
        val result = Mo2PersonalPlanRules.validateMediaLinks("http://cdn.test/a.gif")

        assertFalse(result.isValid)
        assertEquals(listOf("http://cdn.test/a.gif"), result.invalidLinks)
    }

    @Test
    fun mediaLinksAcceptBundledExerciseMedia() {
        val result = Mo2PersonalPlanRules.validateMediaLinks(
            "asset://exercise_media/agachamento_no_smith.gif",
        )

        assertTrue(result.isValid)
        assertEquals(
            listOf("asset://exercise_media/agachamento_no_smith.gif"),
            result.links,
        )
    }

    @Test
    fun guidedSquatIsMigratedToTheUnambiguousSmithName() {
        assertEquals(
            "Agachamento no Smith",
            Mo2PersonalPlanRules.canonicalWorkoutExerciseName("Agachamento guiado"),
        )
        assertEquals(
            "Agachamento livre",
            Mo2PersonalPlanRules.canonicalWorkoutExerciseName("Agachamento livre"),
        )
    }

    @Test
    fun effectiveRunningValuesAreConvertedBackToBasePlan() {
        assertEquals(2.0, Mo2PersonalPlanRules.baseRunningDistance(1.8, 0.9), 0.001)
        assertEquals(8.0, Mo2PersonalPlanRules.baseRunningSpeed(8.3, 0.3), 0.001)
    }

    @Test
    fun collapsedWeeksAreRestoredFromDatesInSeventeenWeekCycle() {
        val start = java.time.LocalDate.parse("2026-11-30")
        val collapsed = (1..17).map { week ->
            Mo2RunningWeekSlot(minOf(week, 12), start.plusWeeks(week - 1L).toString())
        } + Mo2RunningWeekSlot(12, "2027-03-27")

        val restored = Mo2PersonalPlanRules.restoreCollapsedRunningWeeks(collapsed)

        assertEquals((1..17).toList() + 17, restored)
        assertEquals(
            restored,
            Mo2PersonalPlanRules.restoreCollapsedRunningWeeks(
                collapsed.mapIndexed { index, slot -> slot.copy(week = restored[index]) },
            ),
        )
    }

    @Test
    fun weeksWithoutUsableDatesOrReferenceAreKept() {
        val undated = listOf(Mo2RunningWeekSlot(1, "2026-11-30"), Mo2RunningWeekSlot(12, ""))
        val withoutReference = listOf(Mo2RunningWeekSlot(12, "2027-02-15"), Mo2RunningWeekSlot(12, "2027-02-22"))

        assertEquals(listOf(1, 12), Mo2PersonalPlanRules.restoreCollapsedRunningWeeks(undated))
        assertEquals(listOf(12, 12), Mo2PersonalPlanRules.restoreCollapsedRunningWeeks(withoutReference))
    }

    @Test
    fun raceEveIsOnlyTheDayBeforeTheRace() {
        assertTrue(Mo2PersonalPlanRules.isRaceEve("2027-03-26", "2027-03-27"))
        assertFalse(Mo2PersonalPlanRules.isRaceEve("2027-03-19", "2027-03-27"))
        assertFalse(Mo2PersonalPlanRules.isRaceEve("2027-03-27", "2027-03-27"))
        assertTrue(Mo2PersonalPlanRules.isRaceEve("2027-02-28", "2027-03-01"))
        assertFalse(Mo2PersonalPlanRules.isRaceEve("", "2027-03-27"))
    }
}
