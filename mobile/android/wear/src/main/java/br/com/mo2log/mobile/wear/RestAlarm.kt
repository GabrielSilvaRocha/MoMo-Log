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

/** Vibra no fim do descanso, com a tela apagada ou o celular longe. */
object RestAlarm {
    fun sync(context: Context, state: Mo2WatchState) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, RestAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (state.restEndAt <= System.currentTimeMillis()) {
            alarms.cancel(intent)
            return
        }
        try {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, state.restEndAt, intent)
        } catch (error: SecurityException) {
            Log.w(WatchLink.LOG_TAG, "Alarme exato recusado", error)
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, state.restEndAt, intent)
        }
    }

    fun vibrate(context: Context) {
        // Uso de alarme: o Android descarta outras vibracoes de apps em segundo plano.
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
            .vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 350L, 180L, 350L, 180L, 500L), -1), attributes)
    }
}

class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val state = WatchStore.get(context).state ?: return
        // Um descanso pulado ou aumentado enquanto o alarme chegava nao vibra.
        val late = System.currentTimeMillis() - state.restEndAt
        if (state.restEndAt <= 0L || late !in 0L..60_000L) return
        RestAlarm.vibrate(context)
        WorkoutNotice.sync(context, state)
    }
}
