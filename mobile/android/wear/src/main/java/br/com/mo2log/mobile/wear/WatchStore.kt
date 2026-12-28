package br.com.mo2log.mobile.wear

import android.content.Context
import br.com.mo2log.mobile.watch.Mo2WatchState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ultimo estado recebido do celular. Nada aqui e registro: serve para redesenhar e vibrar no fim do descanso. */
class WatchStore private constructor(private val app: Context) {
    private val prefs = app.getSharedPreferences("mo2log_watch", Context.MODE_PRIVATE)
    private var text = prefs.getString(STATE, "").orEmpty()

    var state: Mo2WatchState? = Mo2WatchState.fromJson(text)
        private set
    var listener: (() -> Unit)? = null

    /** So na thread principal. */
    fun accept(next: String) {
        if (next == text) return
        val parsed = Mo2WatchState.fromJson(next) ?: return
        text = next
        state = parsed
        prefs.edit().putString(STATE, next).apply()
        RestAlarm.sync(app, parsed)
        WorkoutNotice.sync(app, parsed)
        listener?.invoke()
    }

    companion object {
        private const val STATE = "state"
        private var instance: WatchStore? = null

        fun get(context: Context): WatchStore =
            instance ?: WatchStore(context.applicationContext).also { instance = it }

        fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
