package br.com.mo2log.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Mo2ExercisePlanLinkerTest {
    private val catalog = listOf(
        Mo2CatalogExerciseIdentity("bench-press", "Supino reto com barra"),
        Mo2CatalogExerciseIdentity("smith-squat", "Agachamento no Smith"),
    )

    @Test
    fun stableIdKeepsPlanConnectedAfterCatalogRename() {
        val resolved = Mo2ExercisePlanLinker.resolve(
            catalogExerciseId = "bench-press",
            legacyName = "Nome antigo",
            catalog = catalog,
        )

        assertEquals("Supino reto com barra", resolved?.name)
    }

    @Test
    fun legacyPlanIsMigratedByNormalizedName() {
        val resolved = Mo2ExercisePlanLinker.resolve(
            catalogExerciseId = null,
            legacyName = "Agachamento no smith",
            catalog = catalog,
        )

        assertEquals("smith-squat", resolved?.id)
    }

    @Test
    fun mergedAndRenamedExercisesKeepPlanAndHistoryConnected() {
        val merged = listOf(
            Mo2CatalogExerciseIdentity("EX0059", "Rosca inclinada", listOf("Rosca unilateral"), listOf("EX0060")),
        )

        assertEquals("EX0059", Mo2ExercisePlanLinker.resolve("EX0060", "Rosca unilateral", merged)?.id)
        assertEquals("EX0059", Mo2ExercisePlanLinker.resolve(null, "rosca unilateral", merged)?.id)
        assertEquals(mapOf("Rosca unilateral" to "Rosca inclinada"), Mo2ExercisePlanLinker.currentNamesByAlias(merged))
        assertEquals(mapOf("EX0060" to "EX0059"), Mo2ExercisePlanLinker.currentIdsByMergedId(merged))
    }

    @Test
    fun unknownLegacyExerciseIsPreservedAsUnlinked() {
        assertNull(Mo2ExercisePlanLinker.resolve(null, "Exercicio pessoal", catalog))
    }
}
