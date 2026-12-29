package br.com.mo2log.mobile

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log

/**
 * Mantem o processo vivo enquanto ha treino, para o tempo e a voz seguirem com a tela bloqueada ou o app fechado.
 * Quem conduz o treino e a [Mo2TrainingHost]; aqui ficam so a notificacao e a trava de energia.
 */
class Mo2TrainingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var leaving = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        instance = this
        try {
            startForeground(NOTIFICATION_ID, notification(this, notice))
        } catch (error: RuntimeException) {
            // Sem a notificacao fixa o treino continua com a tela ligada, como antes.
            Log.w(LOG_TAG, "Servico do treino recusado", error)
            wanted = false
            onRefused(this)
        }
        if (!wanted) {
            stopSelf()
            return START_NOT_STICKY
        }
        updateWakeLock()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        instance = null
        wanted = false
        Mo2TrainingHost.get(this).onServiceGone()
        super.onDestroy()
    }

    /** O processador so precisa ficar acordado enquanto um cronometro anda. */
    private fun updateWakeLock() {
        val lock = wakeLock ?: getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mo2log:treino")
            .apply { setReferenceCounted(false) }
            .also { wakeLock = it }
        // Ao parar, solta um pouco depois, para a voz terminar o aviso.
        if (keepAwake) lock.acquire(MAXIMUM_SESSION_MS) else if (lock.isHeld) lock.acquire(FAREWELL_MS)
    }

    private fun update(notice: Mo2SessionNotice) =
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(this, notice))

    /** Todas as chamadas sao da thread principal. */
    companion object {
        private const val LOG_TAG = "Mo2Training"
        private const val CHANNEL_ID = "corrida"
        private const val NOTIFICATION_ID = 1330
        private const val MAXIMUM_SESSION_MS = 6L * 60L * 60L * 1000L

        /** Tempo para a voz terminar de falar o resumo com a tela apagada. */
        private const val FAREWELL_MS = 15_000L
        private const val ALARM_DELAY_MS = 5_000L
        private var instance: Mo2TrainingService? = null
        private var wanted = false
        private var keepAwake = false

        /** O Android recusou; so vale tentar de novo com o app visivel, com outro toque do relogio ou pelo alarme. */
        private var refused = false
        private var alarmTried = false
        private var notice = Mo2SessionNotice("", "")

        val isRunning: Boolean get() = instance != null || wanted

        fun allowRetry(fromAlarm: Boolean = false) {
            refused = false
            if (!fromAlarm) alarmTried = false
        }

        /**
         * Um treino iniciado no relogio com o app do celular fechado nao pode ligar o servico na hora.
         * O Android aceita que um alarme exato conclua o que a pessoa pediu; o prazo minimo dele e o da contagem da corrida.
         */
        private fun onRefused(context: Context) {
            refused = true
            if (alarmTried) return
            alarmTried = true
            val intent = PendingIntent.getBroadcast(
                context, 0, Intent(context, Mo2ServiceAlarmReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            try {
                context.getSystemService(AlarmManager::class.java)
                    .setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + ALARM_DELAY_MS, intent)
            } catch (error: SecurityException) {
                Log.w(LOG_TAG, "Alarme do treino recusado", error)
            }
        }

        /** Liga o servico, se o Android permitir, ou troca o texto da notificacao. */
        fun show(context: Context, next: Mo2SessionNotice, awake: Boolean) {
            val service = instance
            val sameWake = awake == keepAwake
            val sameText = next == notice
            keepAwake = awake
            notice = next
            if (service != null) {
                val wasLeaving = service.leaving
                service.leaving = false
                service.handler.removeCallbacksAndMessages(null)
                if (!sameText || wasLeaving) service.update(next)
                if (!sameWake || wasLeaving) service.updateWakeLock()
            } else if (!wanted && !refused) {
                wanted = true
                try {
                    context.startForegroundService(Intent(context, Mo2TrainingService::class.java))
                } catch (error: RuntimeException) {
                    Log.w(LOG_TAG, "Servico do treino nao iniciou", error)
                    wanted = false
                    onRefused(context)
                }
            }
        }

        /** A notificacao publicada antes da permissao fica escondida ate ser publicada de novo. */
        fun repost() {
            instance?.takeIf { !it.leaving }?.update(notice)
        }

        fun finish(farewell: Mo2SessionNotice) {
            val service = instance ?: return stop()
            if (service.leaving) return
            service.leaving = true
            service.update(farewell)
            service.handler.postDelayed({ service.stopSelf() }, FAREWELL_MS)
        }

        /** Nao interrompe a despedida: ela termina sozinha. Se o servico ainda esta ligando, ele para ao ligar. */
        fun stop() {
            val service = instance
            if (service == null) wanted = false else if (!service.leaving) service.stopSelf()
        }

        private fun notification(context: Context, notice: Mo2SessionNotice): Notification {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Treino em andamento", NotificationManager.IMPORTANCE_LOW),
            )
            val open = PendingIntent.getActivity(
                context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(if (notice.title.startsWith("Corrida")) R.drawable.ic_mo2_running else R.drawable.ic_mo2_strength)
                .setContentTitle(notice.title)
                .setContentText(notice.text)
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_WORKOUT)
                .apply {
                    // Sem isso o Android segura a notificacao por ate 10 segundos no comeco do treino.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                    }
                }
                .build()
        }
    }
}

class Mo2ServiceAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Mo2TrainingHost.get(context).onServiceAlarm()
}
