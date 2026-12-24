package br.com.mo2log.mobile

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2ExerciseMediaAssetsTest {
    private val assets = File("src/main/assets")
    private val catalog = File(assets, "exercise_catalog.json").readText(Charsets.UTF_8)
    private val links = Regex("\"links\":\\s*\\[([^\\]]*)]").findAll(catalog)
        .map { match -> Regex("\"([^\"]+)\"").findAll(match.groupValues[1]).map { it.groupValues[1] }.toList() }
        .toList()

    @Test
    fun everyExerciseHasOneBundledAnimation() {
        assertEquals(Regex("\"id\":\\s*\"EX\\d+\"").findAll(catalog).count(), links.size)
        links.forEach { exerciseLinks ->
            assertEquals(1, exerciseLinks.size)
            assertTrue(exerciseLinks.toString(), Mo2PersonalPlanRules.validateMediaLinks(exerciseLinks.first()).isValid)
            assertTrue(exerciseLinks.toString(), exerciseLinks.first().startsWith("asset://"))
            assertTrue(exerciseLinks.toString(), File(assets, exerciseLinks.first().removePrefix("asset://")).length() > 0L)
        }
    }

    @Test
    fun approximateAnimationsExplainTheDifference() {
        val forReview = Regex("\"review\":\\s*\"sim\"").findAll(catalog).count()
        val explained = Regex("\"review\":\\s*\"sim\",\\s*\"mediaNote\":\\s*\"[^\"]+\"").findAll(catalog).count()
        assertEquals(forReview, explained)
    }

    @Test
    fun noBundledAnimationIsUnused() {
        val used = links.flatten().map { it.substringAfterLast('/') }.toSet()
        assertEquals(used, File(assets, "exercise_media").list().orEmpty().toSet())
    }

    @Test
    fun retiredRemoteLinksFallBackToBundledAnimation() {
        val bundled = listOf("asset://exercise_media/plank.webp")
        val old = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/Plank/0.jpg"
        assertEquals(bundled, Mo2PersonalPlanRules.replaceRetiredMediaLinks(listOf(old), bundled))
        assertEquals(
            listOf("https://cdn.test/a.gif"),
            Mo2PersonalPlanRules.replaceRetiredMediaLinks(listOf(old, "https://cdn.test/a.gif"), bundled),
        )
        assertEquals(emptyList<String>(), Mo2PersonalPlanRules.replaceRetiredMediaLinks(emptyList(), bundled))
    }
}
