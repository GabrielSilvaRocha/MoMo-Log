package br.com.mo2log.mobile

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Protege a auditoria do catalogo: sem duplicados e com trocas so para o mesmo musculo. */
class Mo2ExerciseCatalogAuditTest {
    private data class Entry(val profile: Mo2ExerciseProfile, val identity: Mo2CatalogExerciseIdentity)

    private val entries = File("src/main/assets/exercise_catalog.json").readText(Charsets.UTF_8)
        .replace("\r\n", "\n")
        .split("\n  {\n").drop(1).map(::entry)
    private val profiles = entries.map(Entry::profile)
    private val identities = entries.map(Entry::identity)
    private val byId = profiles.associateBy(Mo2ExerciseProfile::id)

    @Test
    fun everyOriginalExerciseIsStillReachable() {
        (1..324).map { "EX%04d".format(it) }.forEach { id ->
            assertTrue(id, Mo2ExercisePlanLinker.resolve(id, "", identities) != null)
        }
        val merged = identities.flatMap(Mo2CatalogExerciseIdentity::mergedIds)
        assertEquals(merged.size, merged.toSet().size)
        assertTrue(merged.none(byId::containsKey))
        assertEquals(324, merged.size + profiles.size)
    }

    @Test
    fun namesAndOldNamesNeverPointToTwoExercises() {
        val names = identities.map(Mo2CatalogExerciseIdentity::name)
        val aliases = identities.flatMap(Mo2CatalogExerciseIdentity::aliases)
        assertEquals(names.size, names.toSet().size)
        assertEquals(aliases.size, aliases.toSet().size)
        assertTrue(aliases.none(names::contains))
    }

    @Test
    fun swapsAlwaysShareTheTargetMuscleAndWorkBothWays() {
        val swaps = profiles.associate { it.id to swapIds(it.id).toSet() }
        profiles.forEach { current ->
            assertTrue(current.name, current.targets.isNotEmpty())
            assertTrue(current.name, current.equipment.isNotBlank() && '/' !in current.equipment)
            swaps.getValue(current.id).forEach { id ->
                assertTrue(current.name, byId.getValue(id).targets.any(current.targets::contains))
                assertTrue(current.name, current.id in swaps.getValue(id))
            }
        }
    }

    @Test
    fun onlyExercisesWithoutAnEquivalentHaveNoSwap() {
        val without = profiles.filter { swapIds(it.id).isEmpty() }.map(Mo2ExerciseProfile::id)
        assertEquals(listOf("EX0048", "EX0050", "EX0196", "EX0242", "EX0243", "EX0244"), without)
    }

    @Test
    fun knownWrongSwapsDoNotComeBack() {
        listOf(
            "EX0227" to "EX0229", // flexao com pes elevados x supino declinado
            "EX0250" to "EX0258", // mesa flexora x stiff
            "EX0113" to "EX0120", // levantamento terra x puxada
            "EX0195" to "EX0196", // rotacao externa x interna
            "EX0041" to "EX0039", // flexao x extensao de punho
            "EX0145" to "EX0163", // abdutora x hip thrust
        ).forEach { (current, wrong) -> assertFalse(current, wrong in swapIds(current)) }
    }

    @Test
    fun closestExercisesComeFirst() {
        assertEquals(
            setOf("EX0223", "EX0224", "EX0225"),
            swapIds("EX0222").take(3).toSet(),
        )
        assertTrue(swapIds("EX0222").size > 8)
    }

    private fun swapIds(id: String): List<String> =
        Mo2ExerciseAlternativeEngine.rank(byId.getValue(id), profiles).map(Mo2RankedExerciseAlternative::id)

    private fun entry(block: String): Entry {
        fun text(key: String) = Regex("\"$key\": \"([^\"]*)\"").find(block)?.groupValues?.get(1).orEmpty()
        fun list(key: String) = Regex("\"$key\": \\[([^\\]]*)]").find(block)?.groupValues?.get(1).orEmpty()
            .let { Regex("\"([^\"]+)\"").findAll(it).map { match -> match.groupValues[1] }.toList() }
        return Entry(
            Mo2ExerciseProfile(
                id = text("id"),
                name = text("name"),
                slug = text("slug"),
                muscle = text("muscle"),
                subgroup = text("subgroup"),
                movement = text("movement"),
                type = text("type"),
                level = text("level"),
                primary = text("primary"),
                equipment = text("equipment"),
                targets = list("targets"),
            ),
            Mo2CatalogExerciseIdentity(text("id"), text("name"), list("aliases"), list("mergedIds")),
        )
    }
}
