package br.com.mo2log.mobile

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import br.com.mo2log.mobile.watch.Mo2WatchChannel
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

/** Envia o estado do treino ao relogio pelo canal do Wear OS. Sem relogio, nao faz nada. */
class Mo2WatchLink(private val context: Context) {
    private var lastSent = ""

    var hasWatch = false
        private set

    fun watchSeen() {
        hasWatch = true
    }

    fun findWatch(found: (Boolean) -> Unit) {
        runCatching {
            Wearable.getCapabilityClient(context)
                .getCapability(Mo2WatchChannel.WATCH_CAPABILITY, CapabilityClient.FILTER_ALL)
                .addOnSuccessListener { info ->
                    if (info.nodes.isNotEmpty()) hasWatch = true
                    found(hasWatch)
                }
                .addOnFailureListener { Log.w(LOG_TAG, "Relogio nao encontrado", it) }
        }.onFailure { Log.w(LOG_TAG, "Canal do relogio indisponivel", it) }
    }

    fun publish(state: String): Task<*>? {
        if (state == lastSent) return null
        lastSent = state
        val request = PutDataMapRequest.create(Mo2WatchChannel.STATE_PATH)
        request.dataMap.putString(Mo2WatchChannel.STATE_KEY, state)
        request.dataMap.putLong(Mo2WatchChannel.SENT_AT_KEY, System.currentTimeMillis())
        return runCatching {
            Wearable.getDataClient(context).putDataItem(request.asPutDataRequest().setUrgent()).addOnFailureListener { error ->
                lastSent = ""
                Log.w(LOG_TAG, "Estado nao enviado ao relogio", error)
            }
        }.getOrElse { error ->
            lastSent = ""
            Log.w(LOG_TAG, "Canal do relogio indisponivel", error)
            null
        }
    }

    companion object {
        const val LOG_TAG = "Mo2Watch"
    }
}

/** Recebe os toques do relogio, mesmo com o app fechado. */
class Mo2WatchCommandService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != Mo2WatchChannel.COMMAND_PATH) return
        val text = String(event.data, Charsets.UTF_8)
        // O treino vive na thread principal. Este metodo so volta depois do envio, para o Android nao suspender o app antes.
        val work = FutureTask { Mo2TrainingHost.get(this).handleWatchCommand(text) }
        Handler(Looper.getMainLooper()).post(work)
        try {
            work.get(WAIT_SECONDS, TimeUnit.SECONDS)?.let { Tasks.await(it, WAIT_SECONDS, TimeUnit.SECONDS) }
        } catch (error: Exception) {
            Log.w(Mo2WatchLink.LOG_TAG, "Toque do relogio nao confirmado", error)
        }
    }

    private companion object {
        const val WAIT_SECONDS = 8L
    }
}
