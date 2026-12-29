package br.com.mo2log.mobile.wear

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import br.com.mo2log.mobile.watch.Mo2WatchState

enum class CueKind { RestEnd, RunStart, Stage, RunEnd }

/** Um aviso no pulso. A [key] garante que o alarme, a tela e o celular nao vibrem duas vezes pelo mesmo motivo. */
data class WatchCue(val key: String, val kind: CueKind)

/** Vibra no fim do descanso e nas trocas de etapa, com a tela apagada ou o celular longe. */
object WatchCues {
    /** [offset] leva a hora do celular para a do relogio. */
    fun schedule(context: Context, state: Mo2WatchState, offset: Long) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, WatchCueReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val at = WatchRules.nextCueAt(state, System.currentTimeMillis() - offset)?.plus(offset)
        if (at == null) {
            alarms.cancel(intent)
            return
        }
        try {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } catch (error: SecurityException) {
            Log.w(WatchLink.LOG_TAG, "Alarme exato recusado", error)
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    fun vibrate(context: Context, kind: CueKind) {
        val pattern = when (kind) {
            CueKind.RestEnd -> longArrayOf(0L, 350L, 180L, 350L, 180L, 500L)
            CueKind.RunStart -> longArrayOf(0L, 700L)
            CueKind.Stage -> longArrayOf(0L, 400L, 200L, 400L)
            CueKind.RunEnd -> longArrayOf(0L, 300L, 150L, 300L, 150L, 800L)
        }
        // Uso de alarme: o Android descarta outras vibracoes de apps em segundo plano.
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(pattern, -1), attributes)
    }
}

class WatchCueReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = WatchStore.get(context).signal()
}
