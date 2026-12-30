package br.com.mo2log.mobile

/** Contas do Desfazer: o que uma mudanca alterou e se ainda da para voltar sem apagar algo mais novo. */
object Mo2UndoRules {
    fun changedKeys(before: Map<String, Any?>, after: Map<String, Any?>): Set<String> =
        (before.keys + after.keys).filterTo(mutableSetOf()) { before[it] != after[it] }

    fun canUndo(keys: Set<String>, after: Map<String, Any?>, now: Map<String, Any?>): Boolean =
        keys.isNotEmpty() && keys.all { after[it] == now[it] }
}
