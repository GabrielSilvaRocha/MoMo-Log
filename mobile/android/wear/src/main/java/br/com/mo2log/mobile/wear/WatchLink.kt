package br.com.mo2log.mobile.wear

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import br.com.mo2log.mobile.watch.Mo2WatchChannel
import br.com.mo2log.mobile.watch.Mo2WatchCommand
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService

/** Canal com o celular enquanto a tela do relogio esta aberta. */
class WatchLink(
    private val context: Context,
    private val onReachable: (Boolean) -> Unit,
) {
    private val capability = Wearable.getCapabilityClient(context)
    private val data = Wearable.getDataClient(context)
    private val store = WatchStore.get(context)
    private var phoneNode: String? = null
    private val dataListener = DataClient.OnDataChangedListener { events -> receiveState(context, events) }
    private val capabilityListener = CapabilityClient.OnCapabilityChangedListener(::onPhone)

    fun start() {
        data.addListener(dataListener)
        capability.addListener(capabilityListener, Mo2WatchChannel.PHONE_CAPABILITY)
        capability.getCapability(Mo2WatchChannel.PHONE_CAPABILITY, CapabilityClient.FILTER_REACHABLE)
            .addOnSuccessListener(::onPhone)
            .addOnFailureListener {
                Log.w(LOG_TAG, "Celular nao encontrado", it)
                onReachable(false)
            }
        data.getDataItems(Uri.parse("wear://*" + Mo2WatchChannel.STATE_PATH)).addOnSuccessListener { items ->
            items.mapNotNull(::stateOf).lastOrNull()?.let(store::accept)
            items.release()
        }
    }

    fun stop() {
        data.removeListener(dataListener)
        capability.removeListener(capabilityListener)
    }

    fun send(command: Mo2WatchCommand, onFailure: () -> Unit) {
        val node = phoneNode ?: return onFailure()
        Wearable.getMessageClient(context)
            .sendMessage(node, Mo2WatchChannel.COMMAND_PATH, command.toJson().toByteArray(Charsets.UTF_8))
            .addOnFailureListener {
                Log.w(LOG_TAG, "Toque nao enviado", it)
                onFailure()
            }
    }

    private fun onPhone(info: CapabilityInfo) {
        phoneNode = (info.nodes.firstOrNull { it.isNearby } ?: info.nodes.firstOrNull())?.id
        onReachable(phoneNode != null)
    }

    companion object {
        const val LOG_TAG = "Mo2Watch"

        private fun stateOf(item: DataItem): String? = DataMapItem.fromDataItem(item).dataMap.getString(Mo2WatchChannel.STATE_KEY)

        /** Os eventos so valem durante a chamada, entao o texto e lido antes de mudar de thread. */
        fun receiveState(context: Context, events: DataEventBuffer) {
            val latest = events.filter { it.type == DataEvent.TYPE_CHANGED && it.dataItem.uri.path == Mo2WatchChannel.STATE_PATH }
                .mapNotNull { stateOf(it.dataItem) }
                .lastOrNull() ?: return
            Handler(Looper.getMainLooper()).post { WatchStore.get(context).accept(latest) }
        }
    }
}

class WatchStateService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) = WatchLink.receiveState(this, events)
}
