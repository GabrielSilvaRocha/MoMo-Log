package br.com.mo2log.mobile.cloud

import java.io.IOException
import java.util.concurrent.Executor

/** Conta e ultimo salvamento, guardados fora dos dados de treino e do backup. */
interface Mo2CloudState {
    var account: String?
    var user: Mo2CloudUser?
    var base: Mo2CloudBase?
    var savedAt: Long
    fun clear()
}

sealed interface Mo2TokenResult {
    data class Ok(val token: String) : Mo2TokenResult

    /** A pessoa precisa autorizar de novo na tela do Google. */
    data object NeedsConsent : Mo2TokenResult
    data class Failed(val offline: Boolean) : Mo2TokenResult
}

interface Mo2TokenSource {
    fun token(account: String, onResult: (Mo2TokenResult) -> Unit)
    fun discard(token: String)
}

data class Mo2CloudSnapshot(val local: Mo2CloudLocal, val content: String)

enum class Mo2CloudProblem { Offline, NeedsConsent, DriveFull, UnreadableData, Other }

sealed interface Mo2CloudStatus {
    data object Idle : Mo2CloudStatus
    data object Working : Mo2CloudStatus
    data class Problem(val problem: Mo2CloudProblem) : Mo2CloudStatus
}

/** Tudo aqui e chamado na thread principal. */
interface Mo2CloudHost {
    fun snapshot(): Mo2CloudSnapshot

    /** So a comparacao, sem montar o arquivo que vai para o Drive. */
    fun local(): Mo2CloudLocal = snapshot().local

    /** Durante um treino os dados na tela nao podem ser trocados. */
    fun canReplaceData(): Boolean

    /** Troca os dados do celular. Lanca excecao, sem mudar nada, quando o conteudo nao serve. */
    fun replaceData(content: String)
    fun onStatus(status: Mo2CloudStatus)
    fun onNewUser()
    fun onRestoreAvailable(content: String)
    fun onConflict(content: String)
}

/**
 * Mantem o celular e o Drive com o mesmo conteudo. Nunca sobrescreve um lado que mudou sem perguntar.
 */
class Mo2CloudSync(
    private val state: Mo2CloudState,
    private val store: Mo2CloudStore,
    private val tokens: Mo2TokenSource,
    private val host: Mo2CloudHost,
    private val background: Executor,
    private val main: Executor,
    private val now: () -> Long = System::currentTimeMillis,
) {
    var status: Mo2CloudStatus = Mo2CloudStatus.Idle
        private set

    /** Escolha pendente da pessoa: enquanto existe, nada e enviado nem baixado. */
    private var awaiting: Mo2RemoteFile? = null
    private var awaitingContent = ""
    @Volatile
    private var generation = 0
    private var again = false
    @Volatile
    private var closed = false

    val signedIn: Boolean get() = state.account != null
    val hasPendingChanges: Boolean
        get() = signedIn && state.base?.fingerprint != host.local().fingerprint

    fun signIn(account: String) {
        reset()
        if (state.account != account) state.clear()
        state.account = account
        sync()
    }

    /** Esquece a conta neste celular. O que ja esta no Drive continua la. */
    fun forget() {
        reset()
        state.clear()
    }

    /**
     * A tela vai sumir, como ao girar o celular: respostas atrasadas do Google e do Drive deixam de valer.
     * O que nao foi enviado continua pendente e vai na proxima sincronizacao.
     */
    fun close() {
        closed = true
        reset()
    }

    /** Tambem usado para refazer a consulta quando a escolha pendente ficou para depois. */
    fun sync() {
        if (closed || !signedIn) return
        if (status == Mo2CloudStatus.Working) {
            again = true
            return
        }
        awaiting = null
        work { token, started ->
            if (state.user == null) store.user(token).let { user -> onMain(started) { state.user = user } }
            val remote = store.find(token)
            onMain(started) { act(token, remote) }
        }
    }

    fun restore() {
        val remote = awaiting ?: return
        awaiting = null
        replace(remote, awaitingContent)
    }

    fun keepPhone() {
        val remote = awaiting ?: return
        awaiting = null
        work { token, started -> onMain(started) { upload(token, remote) } }
    }

    fun startNewUser() = sync()

    private fun act(token: String, remote: Mo2RemoteFile?) {
        val local = host.local()
        when (val decision = Mo2CloudRules.decide(local, state.base, remote)) {
            Mo2CloudDecision.UpToDate -> saved(remote!!, local.fingerprint)
            Mo2CloudDecision.Upload -> upload(token, remote)
            Mo2CloudDecision.NewUser -> {
                finish(Mo2CloudStatus.Idle)
                host.onNewUser()
            }
            else -> {
                if (decision == Mo2CloudDecision.Download && !host.canReplaceData()) return finish(Mo2CloudStatus.Idle)
                download(token, remote!!, decision)
            }
        }
    }

    private fun download(token: String, remote: Mo2RemoteFile, decision: Mo2CloudDecision) = run(token) { started ->
        val content = store.download(token, remote)
        onMain(started) {
            // O treino pode ter comecado, ou mudado, enquanto o arquivo baixava.
            val changed = state.base != null && host.local().fingerprint != state.base?.fingerprint
            when {
                decision == Mo2CloudDecision.Download && !host.canReplaceData() -> finish(Mo2CloudStatus.Idle)
                decision == Mo2CloudDecision.Download && !changed -> replace(remote, content)
                else -> {
                    awaiting = remote
                    awaitingContent = content
                    finish(Mo2CloudStatus.Idle)
                    if (decision == Mo2CloudDecision.OfferRestore) host.onRestoreAvailable(content) else host.onConflict(content)
                }
            }
        }
    }

    private fun replace(remote: Mo2RemoteFile, content: String) {
        try {
            host.replaceData(content)
        } catch (_: Exception) {
            return finish(Mo2CloudStatus.Problem(Mo2CloudProblem.UnreadableData))
        }
        saved(remote, host.local().fingerprint)
    }

    private fun upload(token: String, remote: Mo2RemoteFile?) {
        val snapshot = host.snapshot()
        run(token) { started ->
            val result = store.upload(token, remote, snapshot.content, snapshot.local.fingerprint)
            onMain(started) { saved(result, snapshot.local.fingerprint) }
        }
    }

    private fun saved(remote: Mo2RemoteFile, fingerprint: String) {
        state.base = Mo2CloudBase(remote.revision, fingerprint)
        state.savedAt = now()
        finish(Mo2CloudStatus.Idle)
    }

    private fun work(block: (token: String, started: Int) -> Unit) {
        if (closed) return
        val account = state.account ?: return
        val started = generation
        setStatus(Mo2CloudStatus.Working)
        tokens.token(account) { result ->
            if (!current(started)) return@token
            when (result) {
                is Mo2TokenResult.Ok -> run(result.token) { block(result.token, it) }
                Mo2TokenResult.NeedsConsent -> finish(Mo2CloudStatus.Problem(Mo2CloudProblem.NeedsConsent))
                is Mo2TokenResult.Failed -> finish(Mo2CloudStatus.Problem(
                    if (result.offline) Mo2CloudProblem.Offline else Mo2CloudProblem.Other,
                ))
            }
        }
    }

    /**
     * Chamado na thread principal. O numero da geracao e lido aqui, e nao quando a resposta chega: se a tela fechar
     * ou a conta mudar durante a consulta, a resposta antiga nao pode passar por atual.
     */
    private fun run(token: String, block: (started: Int) -> Unit) {
        val started = generation
        background.execute {
            try {
                if (current(started)) block(started)
            } catch (error: Exception) {
                val problem = when {
                    error is Mo2DriveException && error.needsNewToken -> {
                        tokens.discard(token)
                        Mo2CloudProblem.Other
                    }
                    error is Mo2DriveException && error.reason == "storageQuotaExceeded" -> Mo2CloudProblem.DriveFull
                    error is Mo2DriveException && error.reason in setOf("insufficientPermissions", "insufficientFilePermissions") ->
                        Mo2CloudProblem.NeedsConsent
                    error is Mo2DriveException -> Mo2CloudProblem.Other
                    error is IOException -> Mo2CloudProblem.Offline
                    else -> Mo2CloudProblem.Other
                }
                main.execute { if (current(started)) finish(Mo2CloudStatus.Problem(problem)) }
            }
        }
    }

    /** Resultados de uma conta que ja saiu sao ignorados. */
    private fun onMain(started: Int, block: () -> Unit) = main.execute { if (current(started)) block() }

    private fun current(started: Int) = !closed && started == generation

    private fun finish(next: Mo2CloudStatus) {
        setStatus(next)
        val repeat = again && next == Mo2CloudStatus.Idle && awaiting == null
        again = false
        if (repeat) sync()
    }

    private fun setStatus(next: Mo2CloudStatus) {
        status = next
        host.onStatus(next)
    }

    private fun reset() {
        generation++
        awaiting = null
        awaitingContent = ""
        again = false
        status = Mo2CloudStatus.Idle
    }
}
