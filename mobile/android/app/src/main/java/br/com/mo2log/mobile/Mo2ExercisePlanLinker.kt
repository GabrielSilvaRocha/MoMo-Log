package br.com.mo2log.mobile

import java.text.Normalizer
import java.util.Locale

data class Mo2CatalogExerciseIdentity(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val mergedIds: List<String> = emptyList(),
)

object Mo2ExercisePlanLinker {
    fun resolve(
        catalogExerciseId: String?,
        legacyName: String,
        catalog: List<Mo2CatalogExerciseIdentity>,
    ): Mo2CatalogExerciseIdentity? {
        catalogExerciseId?.let { id ->
            catalog.firstOrNull { it.id == id }?.let { return it }
            catalog.firstOrNull { id in it.mergedIds }?.let { return it }
        }
        val normalizedLegacyName = normalize(legacyName)
        return catalog.firstOrNull { normalize(it.name) == normalizedLegacyName }
            ?: catalog.firstOrNull { identity -> identity.aliases.any { normalize(it) == normalizedLegacyName } }
    }

    /** Nomes antigos (renomeados ou unidos) apontando para o nome atual, para manter historico e recordes. */
    fun currentNamesByAlias(catalog: List<Mo2CatalogExerciseIdentity>): Map<String, String> {
        val currentNames = catalog.map(Mo2CatalogExerciseIdentity::name).toSet()
        return catalog.flatMap { identity -> identity.aliases.map { alias -> alias to identity.name } }
            .filterNot { (alias, _) -> alias in currentNames }
            .toMap()
    }

    fun currentIdsByMergedId(catalog: List<Mo2CatalogExerciseIdentity>): Map<String, String> =
        catalog.flatMap { identity -> identity.mergedIds.map { mergedId -> mergedId to identity.id } }.toMap()

    private fun normalize(value: String): String {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
            .lowercase(Locale.ROOT)
            .replace("[^a-z0-9]+".toRegex(), " ")
            .trim()
    }
}
