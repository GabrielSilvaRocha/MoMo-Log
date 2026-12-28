package br.com.mo2log.mobile.cloud

import java.security.MessageDigest

enum class Mo2CloudDecision {
    /** O celular e o Drive ja tem o mesmo conteudo. */
    UpToDate,
    Upload,
    Download,

    /** Os dois lados mudaram desde o ultimo salvamento: quem decide e a pessoa. */
    Conflict,

    /** Conta com dados no Drive e celular ainda vazio. */
    OfferRestore,

    /** Nada no Drive e nada no celular. */
    NewUser,
}

data class Mo2CloudLocal(val hasData: Boolean, val fingerprint: String)

/** Ultima versao que o celular e o Drive tiveram em comum. */
data class Mo2CloudBase(val revision: String, val fingerprint: String)

object Mo2CloudRules {
    /** Estado de tela e de sessao em andamento: pertence a este aparelho e nao vai para o Drive. */
    private val localKeys = setOf(
        "current_tab", "pre_import_backup_snapshot", "last_backup_day", "last_restore_at", "last_restore_version",
        "home_week_slide", "plan_editor_mode", "swap_reason_filter",
        "running_10_announced_key", "running_30_announced_key", "running_start_announced",
        "running_session_started_at", "running_countdown_end_at", "running_detail_open", "running_full_plan_open",
        "running_settings_open", "running_plan_expanded_week",
        "strength_session_identity", "strength_session_started_at_ms", "strength_last_action_at_ms",
        "strength_effort_pending",
        "catalog_query", "catalog_muscle", "catalog_selected", "catalog_compact_result_limit", "catalog_source_version",
    )
    private val localPrefixes = listOf(
        "selected_", "editor_", "history_", "running_active_", "rest_timer_", "sport_x20_", "health_local_",
    )

    private val recordKeys = listOf("set_logs", "strength_session_logs", "run_logs")

    /** O tempo de descanso escolhido e preferencia, nao cronometro em andamento. */
    fun isSynced(key: String): Boolean =
        key == "rest_timer_duration_secs" || (key !in localKeys && localPrefixes.none(key::startsWith))

    /** Uma instalacao nova ja grava valores padrao; so contam registros ou um plano montado. */
    fun hasUserData(values: Map<String, *>): Boolean =
        recordKeys.any { key -> (values[key] as? String).orEmpty().trim().let { it.isNotEmpty() && it != "[]" } } ||
            values.containsKey("custom_running_plan")

    fun fingerprint(values: Map<String, *>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        fun add(text: String) {
            val bytes = text.toByteArray(Charsets.UTF_8)
            digest.update("${bytes.size}:".toByteArray(Charsets.UTF_8))
            digest.update(bytes)
        }
        values.filterKeys(::isSynced).toSortedMap().forEach { (key, value) ->
            add(key)
            add(if (value is Set<*>) value.map { it.toString() }.sorted().joinToString("\n") else value.toString())
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun decide(local: Mo2CloudLocal, base: Mo2CloudBase?, remote: Mo2RemoteFile?): Mo2CloudDecision {
        if (remote == null) return if (local.hasData || base != null) Mo2CloudDecision.Upload else Mo2CloudDecision.NewUser
        // Cobre o envio que chegou ao Drive, mas cuja resposta se perdeu.
        if (remote.fingerprint == local.fingerprint) return Mo2CloudDecision.UpToDate
        if (base == null) return if (local.hasData) Mo2CloudDecision.Conflict else Mo2CloudDecision.OfferRestore
        val localChanged = local.fingerprint != base.fingerprint
        val remoteChanged = remote.revision != base.revision
        return when {
            localChanged && remoteChanged -> Mo2CloudDecision.Conflict
            localChanged -> Mo2CloudDecision.Upload
            remoteChanged -> Mo2CloudDecision.Download
            else -> Mo2CloudDecision.UpToDate
        }
    }
}
