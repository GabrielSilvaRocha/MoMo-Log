package br.com.mo2log.mobile

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper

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

    private val handler = Handler(Looper.getMainLooper())
    private var screen: Mo2TrainingScreen? = null
    private var screens = 0
    private var changedWhileHidden = false
    private val ticker = object : Runnable {
        override fun run() {
            val changed = session.tick()
            refresh()
            if (changed) notifyChanged() else screen?.onTrainingTick()
        }
    }

    /** Sem cronometro andando, confere se a musculacao parada ja passou do limite. */
    private val idleCheck = Runnable { refresh() }

    init {
        session.pauseInterruptedRun()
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

    /** Chamar depois de qualquer mudanca no treino: acerta o cronometro e a notificacao. */
    fun refresh() {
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

        // Guarda so o contexto do aplicativo.
        @SuppressLint("StaticFieldLeak")
        private var instance: Mo2TrainingHost? = null

        fun get(context: Context): Mo2TrainingHost =
            instance ?: Mo2TrainingHost(context.applicationContext).also { instance = it }
    }
}
