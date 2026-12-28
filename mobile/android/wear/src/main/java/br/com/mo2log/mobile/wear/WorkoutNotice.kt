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
        val now = System.currentTimeMillis()
        val current = state.takeIf { WatchRules.isCurrent(it, WatchStore.today(), now) }
        val run = current?.activeRun
        val workout = current?.workout?.takeIf { it.inProgress }
        if (workout == null && run == null) {
            manager.cancel(NOTICE_ID)
            return
        }
        if (!allowed(context)) return
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Treino em andamento", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, WatchActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val status = Status.Builder()
        val icon: Int
        val title: String
        val line: String
        var timeout = TIMEOUT_MS
        if (run != null) {
            val at = WatchRules.runNow(run, now)
            icon = R.drawable.ic_mo2_running
            title = "Corrida em andamento"
            line = WatchRules.stageLine(run, at.stage)
            timeout += run.stages.drop(at.stage).sumOf { it.millis }
            if (run.paused) status.addTemplate("#fixo#").addPart("fixo", Status.TextPart("Pausada"))
            else status.addTemplate("#tempo#").addPart("tempo", Status.TimerPart(SystemClock.elapsedRealtime() + at.left))
        } else {
            val exercise = workout!!.exercises[workout.current]
            val rest = state.restEndAt - now
            icon = R.drawable.ic_mo2_strength
            title = exercise.name
            line = WatchRules.setLine(exercise)
            if (rest > 0L) status.addTemplate("#tempo#").addPart("tempo", Status.TimerPart(SystemClock.elapsedRealtime() + rest))
            else status.addTemplate("#fixo#").addPart("fixo", Status.TextPart(line.substringBefore(" ·")))
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(line)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setTimeoutAfter(timeout)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        OngoingActivity.Builder(context, NOTICE_ID, builder)
            .setStaticIcon(icon)
            .setTouchIntent(open)
            .setStatus(status.build())
            .build()
            .apply(context)
        manager.notify(NOTICE_ID, builder.build())
    }
}
