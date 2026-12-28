package br.com.mo2log.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log

/**
 * Mantem o app acordado enquanto ha uma corrida guiada, para o tempo e a voz seguirem com a tela bloqueada.
 * A corrida em si continua na MainActivity; aqui ficam so a notificacao e a trava de energia.
 */
class Mo2RunSessionService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var leaving = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        instance = this
        try {
            startForeground(NOTIFICATION_ID, notification(this, "Corrida em andamento", notice))
        } catch (error: RuntimeException) {
            // Sem a notificacao fixa a corrida continua com a tela ligada, como antes.
            Log.w(LOG_TAG, "Servico da corrida recusado", error)
            wanted = false
        }
        if (!wanted) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (wakeLock == null) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mo2log:corrida")
                .apply { acquire(MAXIMUM_RUN_MS) }
        }
        return START_NOT_STICKY
    }

    /** O app foi fechado na lista de recentes: a tela que conduz a corrida nao existe mais. */
    override fun onTaskRemoved(rootIntent: Intent?) = stopSelf()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        instance = null
        wanted = false
        super.onDestroy()
    }

    private fun update(title: String, text: String) =
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(this, title, text))

    /** Todas as chamadas sao da thread principal. */
    companion object {
        private const val LOG_TAG = "Mo2Run"
        private const val CHANNEL_ID = "corrida"
        private const val NOTIFICATION_ID = 1330
        private const val MAXIMUM_RUN_MS = 6L * 60L * 60L * 1000L

        /** Tempo para a voz terminar de falar o resumo com a tela apagada. */
        private const val FAREWELL_MS = 15_000L
        private var instance: Mo2RunSessionService? = null
        private var wanted = false
        private var notice = ""

        /** Liga o servico, se o app estiver visivel, ou troca o texto da notificacao. */
        fun show(context: Context, text: String) {
            val service = instance
            if (wanted && service?.leaving != true && text == notice) return
            notice = text
            if (service != null) {
                service.leaving = false
                service.handler.removeCallbacksAndMessages(null)
                service.update("Corrida em andamento", text)
            } else if (!wanted) {
                wanted = true
                try {
                    context.startForegroundService(Intent(context, Mo2RunSessionService::class.java))
                } catch (error: RuntimeException) {
                    Log.w(LOG_TAG, "Servico da corrida nao iniciou", error)
                    wanted = false
                }
            }
        }

        fun finish(text: String) {
            val service = instance ?: return stop()
            if (service.leaving) return
            service.leaving = true
            service.update("Corrida encerrada", text)
            service.handler.postDelayed({ service.stopSelf() }, FAREWELL_MS)
        }

        /** Nao interrompe a despedida: ela termina sozinha. Se o servico ainda esta ligando, ele para ao ligar. */
        fun stop() {
            val service = instance
            if (service == null) wanted = false else if (!service.leaving) service.stopSelf()
        }

        private fun notification(context: Context, title: String, text: String): Notification {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Corrida em andamento", NotificationManager.IMPORTANCE_LOW),
            )
            val open = PendingIntent.getActivity(
                context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_mo2_running)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_WORKOUT)
                .build()
        }
    }
}
