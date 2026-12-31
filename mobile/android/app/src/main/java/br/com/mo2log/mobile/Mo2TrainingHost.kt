package br.com.mo2log.mobile

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import br.com.mo2log.mobile.watch.Mo2WatchCommand
import com.google.android.gms.tasks.Task

/** Tela que acompanha o treino em andamento. */
interface Mo2TrainingScreen {
    /** Passou um segundo: atualizar os numeros. */
    fun onTrainingTick()

    /** Algo terminou ou mudou por fora da tela: refazer a tela. */
    fun onTrainingChanged()
}

/**
 * Dona do treino em andamento no processo do app. Mantem o cronometro, a voz e o servico enquanto ha treino,
 * com a tela do app aberta, apagada ou fechada. Uso so na thread principal.
 */
class Mo2TrainingHost private constructor(private val app: Context) {
    private val prefs = app.getSharedPreferences("mo2log_native", Context.MODE_PRIVATE)
    val voice = Mo2VoiceCoach(app) { prefs.getBoolean("running_voice_enabled", true) }
    val session = Mo2TrainingSession(
        prefs,
        { app.assets.open("exercise_catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() } },
        voice,
    )

    private val watch = Mo2WatchBridge(session)
    private val watchLink = Mo2WatchLink(app)

    private val handler = Handler(Looper.getMainLooper())
    private var screen: Mo2TrainingScreen? = null
    private var screens = 0
    private var changedWhileHidden = false
    private val ticker = object : Runnable {
        override fun run() {
            val stage = runStage()
            val changed = session.tick()
            refreshSession()
            // O relogio conta sozinho dentro da etapa; so a troca precisa de envio.
            if (changed || runStage() != stage) publishSoon()
            if (changed) notifyChanged() else screen?.onTrainingTick()
        }
    }

    /** Sem cronometro andando, confere se a musculacao parada ja passou do limite. */
    private val idleCheck = Runnable { refresh() }

    /** Uma tela refeita chama [refresh] varias vezes seguidas; o relogio recebe um envio so. */
    private val publish = Runnable { publishToWatch() }

    init {
        session.pauseInterruptedRun()
        // O relogio pode abrir antes do app no dia em que o ciclo novo comeca.
        session.cycles.startDue()
        session.restoreSelection()
        watchLink.findWatch { if (it) publishSoon() }
    }

    fun screenCreated() {
        screens += 1
        // Depois do primeiro quadro, para nao atrasar a abertura.
        handler.post { if (screens > 0) voice.start() }
    }

    fun screenDestroyed() {
        screens -= 1
        shutdownIfIdle()
    }

    /** Devolve true se o treino mudou enquanto nenhuma tela olhava. */
    fun attach(visible: Mo2TrainingScreen): Boolean {
        screen = visible
        Mo2TrainingService.allowRetry()
        refresh()
        return changedWhileHidden.also { changedWhileHidden = false }
    }

    fun detach(hidden: Mo2TrainingScreen) {
        if (screen === hidden) screen = null
    }

    /** Aplica um toque do relogio e envia o novo estado. Devolve null se o texto nao e um toque valido. */
    fun handleWatchCommand(text: String): Task<*>? {
        val command = Mo2WatchCommand.fromJson(text) ?: return null
        watchLink.watchSeen()
        // Com o app fechado o Android pode recusar o servico; nesse caso ele liga por um alarme, segundos depois.
        Mo2TrainingService.allowRetry()
        voice.start()
        val changed = watch.apply(command)
        refreshSession()
        if (changed) notifyChanged()
        handler.removeCallbacks(publish)
        return publishToWatch().also { shutdownIfIdle() }
    }

    private fun runStage(): Int = session.activeRunningWorkout()?.let(session::activeRunStageIndex) ?: -1

    private fun publishSoon() {
        if (!watchLink.hasWatch) return
        handler.removeCallbacks(publish)
        handler.postDelayed(publish, PUBLISH_DELAY_MS)
    }

    private fun publishToWatch(): Task<*>? = watchLink.publish(watch.state().toJson())

    /** Chamar depois de qualquer mudanca no treino: acerta o cronometro, a notificacao e o relogio. */
    fun refresh() {
        refreshSession()
        publishSoon()
    }

    private fun refreshSession() {
        handler.removeCallbacks(ticker)
        handler.removeCallbacks(idleCheck)
        val ticking = session.needsTicking()
        val notice = session.sessionNotice()
        val finishedRun = session.pendingRunSummary
        when {
            notice != null -> Mo2TrainingService.show(app, notice, ticking)
            finishedRun != null -> Mo2TrainingService.finish(
                Mo2SessionNotice(
                    "Corrida encerrada",
                    session.formatKm(finishedRun.optDouble("distance")) + " em " + finishedRun.optString("duration"),
                ),
            )
            else -> Mo2TrainingService.stop()
        }
        if (ticking) handler.postDelayed(ticker, TICK_MS) else if (notice != null) handler.postDelayed(idleCheck, IDLE_CHECK_MS)
    }

    /** Segunda chance de ligar o servico que o Android recusou com o app fechado. */
    fun onServiceAlarm() {
        Mo2TrainingService.allowRetry(fromAlarm = true)
        voice.start()
        refresh()
        shutdownIfIdle()
    }

    /** O servico terminou. Se um treino comecou nesse meio-tempo, ele e religado. */
    fun onServiceGone() {
        handler.post {
            refresh()
            shutdownIfIdle()
        }
    }

    private fun shutdownIfIdle() {
        if (screens <= 0 && session.sessionNotice() == null && !Mo2TrainingService.isRunning) voice.shutdown()
    }

    private fun notifyChanged() {
        val visible = screen
        if (visible == null) changedWhileHidden = true else visible.onTrainingChanged()
    }

    companion object {
        private const val TICK_MS = 1_000L
        private const val IDLE_CHECK_MS = 60_000L
        private const val PUBLISH_DELAY_MS = 400L

        // Guarda so o contexto do aplicativo.
        @SuppressLint("StaticFieldLeak")
        private var instance: Mo2TrainingHost? = null

        fun get(context: Context): Mo2TrainingHost =
            instance ?: Mo2TrainingHost(context.applicationContext).also { instance = it }
    }
}
