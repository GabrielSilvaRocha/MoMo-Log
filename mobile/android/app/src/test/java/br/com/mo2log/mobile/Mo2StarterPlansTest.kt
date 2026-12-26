package br.com.mo2log.mobile

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mo2StarterPlansTest {
    @Test
    fun everyStarterExerciseExistsInTheCatalogWithTheSameName() {
        val raw = File("src/main/assets/exercise_catalog.json").readText().trim()
        val items = if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw).let { root ->
            root.keys().asSequence().map(root::get).filterIsInstance<JSONArray>().first()
        }
        val names = (0 until items.length()).map(items::getJSONObject).associate { it.getString("id") to it.getString("name") }
        (Mo2StarterPlans.abcStrength() + Mo2StarterPlans.blankStrength()).flatMap { it.exercises }.forEach { exercise ->
            assertEquals(exercise.name, names[exercise.catalogExerciseId])
        }
    }

    @Test
    fun starterRunsHaveNoRaceAndUniqueIds() {
        val runs = Mo2StarterPlans.running(2)
        assertEquals(16, runs.size)
        assertEquals(16, runs.map { it.id }.toSet().size)
        assertFalse(runs.any { it.isRace })
        assertTrue(runs.none { it.cycleId == Mo2FiveKmPlan.CycleId })
    }
}
