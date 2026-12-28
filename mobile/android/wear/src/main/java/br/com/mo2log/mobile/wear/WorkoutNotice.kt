package br.com.mo2log.mobile.wear

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import br.com.mo2log.mobile.watch.Mo2WatchState

/** Atalho do mostrador para voltar ao treino. Some quando o celular encerra o treino. */
object WorkoutNotice {
    private const val CHANNEL_ID = "treino"
    private const val NOTICE_ID = 1332

    /** Se o celular sumir no meio do treino, o atalho nao fica preso no mostrador. */
    private const val TIMEOUT_MS = 35L * 60L * 1000L

    fun allowed(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun sync(context: Context, state: Mo2WatchState) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val workout = state.workout?.takeIf { it.inProgress && state.day == WatchStore.today() }
        if (workout == null) {
            manager.cancel(NOTICE_ID)
            return
        }
        if (!allowed(context)) return
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Treino em andamento", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, WatchActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val exercise = workout.exercises[workout.current]
        val line = WatchRules.setLine(exercise)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mo2_strength)
            .setContentTitle(exercise.name)
            .setContentText(line)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setTimeoutAfter(TIMEOUT_MS)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        val rest = state.restEndAt - System.currentTimeMillis()
        val status = Status.Builder()
        if (rest > 0L) status.addTemplate("#rest#").addPart("rest", Status.TimerPart(SystemClock.elapsedRealtime() + rest))
        else status.addTemplate("#set#").addPart("set", Status.TextPart(line.substringBefore(" ·")))
        OngoingActivity.Builder(context, NOTICE_ID, builder)
            .setStaticIcon(R.drawable.ic_mo2_strength)
            .setTouchIntent(open)
            .setStatus(status.build())
            .build()
            .apply(context)
        manager.notify(NOTICE_ID, builder.build())
    }
}
