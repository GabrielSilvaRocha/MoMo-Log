package br.com.mo2log.mobile.wear

import android.content.Context
import br.com.mo2log.mobile.watch.Mo2WatchState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ultimo estado recebido do celular. Nada aqui e registro: serve para redesenhar e vibrar na hora certa. */
class WatchStore private constructor(private val app: Context) {
    private val prefs = app.getSharedPreferences("mo2log_watch", Context.MODE_PRIVATE)
    private var text = prefs.getString(STATE, "").orEmpty()

    var state: Mo2WatchState? = Mo2WatchState.fromJson(text)
        private set
    var listener: (() -> Unit)? = null

    val clock = PhoneClock(prefs.getLong(OFFSET, 0L))

    /** Agora, na hora do celular: e com ela que se comparam os horarios do treino. */
    fun now(): Long = System.currentTimeMillis() - clock.offset

    /** So na thread principal. */
    fun accept(next: String, sentAt: Long, receivedAt: Long = System.currentTimeMillis()) {
        val parsed = Mo2WatchState.fromJson(next) ?: return
        val offset = clock.offset
        clock.received(parsed.ack, sentAt, receivedAt)
        if (clock.offset != offset) prefs.edit().putLong(OFFSET, clock.offset).apply()
        if (next == text) {
            if (clock.offset != offset) signal()
            return
        }
        val ended = state?.let { WatchRules.endedCue(it, parsed, now()) }
        text = next
        state = parsed
        prefs.edit().putString(STATE, next).apply()
        ended?.let(::vibrateOnce)
        signal()
    }

    /** Vibra se algo acabou de terminar ou comecar, marca o proximo aviso e redesenha. */
    fun signal() {
        val current = state ?: return
        WatchRules.cue(current, now())?.let(::vibrateOnce)
        WatchCues.schedule(app, current, clock.offset)
        WorkoutNotice.sync(app, current, now())
        listener?.invoke()
    }

    private fun vibrateOnce(cue: WatchCue) {
        if (prefs.getString(LAST_CUE, "") == cue.key) return
        prefs.edit().putString(LAST_CUE, cue.key).apply()
        WatchCues.vibrate(app, cue.kind)
    }

    companion object {
        private const val STATE = "state"
        private const val LAST_CUE = "last_cue"
        private const val OFFSET = "clock_offset"
        private var instance: WatchStore? = null

        fun get(context: Context): WatchStore =
            instance ?: WatchStore(context.applicationContext).also { instance = it }

        fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
