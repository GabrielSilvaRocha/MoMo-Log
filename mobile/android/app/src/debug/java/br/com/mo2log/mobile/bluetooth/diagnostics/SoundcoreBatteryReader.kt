package br.com.mo2log.mobile.bluetooth.diagnostics

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.os.Handler
import android.os.Looper
import br.com.mo2log.mobile.bluetooth.SoundcoreBatteryReading
import br.com.mo2log.mobile.bluetooth.SoundcorePacket
import br.com.mo2log.mobile.bluetooth.SoundcoreProtocol
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class SoundcoreReadResult(
    val battery: SoundcoreBatteryReading?,
    val packet: SoundcorePacket?,
    val errorMessage: String?,
)

/** Abre o canal, pede o estado uma vez e fecha. O resultado volta na thread principal. */
class SoundcoreBatteryReader(private val eventSink: (String) -> Unit) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var active: Read? = null

    fun isRunning(): Boolean = active != null

    fun read(device: BluetoothDevice, service: UUID, callback: (SoundcoreReadResult) -> Unit) {
        cancel()
        active = Read(device, service, callback).also { it.start() }
    }

    fun cancel() {
        active?.cancel()
        active = null
    }

    private inner class Read(
        private val device: BluetoothDevice,
        private val service: UUID,
        private val callback: (SoundcoreReadResult) -> Unit,
    ) {
        private val finished = AtomicBoolean(false)

        @Volatile
        private var socket: BluetoothSocket? = null
        private val timeout = Runnable {
            finish(SoundcoreReadResult(null, null, "O fone nao respondeu a tempo. Feche o app da Soundcore e tente de novo"))
        }

        fun start() {
            mainHandler.postDelayed(timeout, TIMEOUT_MILLIS)
            Thread(::run, "SoundcoreBatteryReader").start()
        }

        fun cancel() {
            if (!finished.compareAndSet(false, true)) return
            mainHandler.removeCallbacks(timeout)
            closeSocket()
        }

        private fun run() {
            val result = try {
                exchange()
            } catch (_: SecurityException) {
                SoundcoreReadResult(null, null, "Permissao Bluetooth indisponivel")
            } catch (error: IOException) {
                SoundcoreReadResult(null, null, "Falha no canal Soundcore: ${error.message}")
            }
            mainHandler.post { finish(result) }
        }

        private fun exchange(): SoundcoreReadResult {
            log("Abrindo canal $service")
            val opened = device.createRfcommSocketToServiceRecord(service)
            socket = opened
            // Cancelado antes de o socket existir: ninguem mais o fecharia.
            if (finished.get()) {
                closeSocket()
                throw IOException("leitura cancelada")
            }
            opened.connect()
            log("Canal aberto; enviando pedido de estado")
            opened.outputStream.write(SoundcoreProtocol.STATE_REQUEST)
            opened.outputStream.flush()

            val received = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_SIZE)
            while (received.size() < MAX_RECEIVED) {
                val count = opened.inputStream.read(buffer)
                if (count < 0) break
                received.write(buffer, 0, count)
                val state = SoundcoreProtocol.parsePackets(received.toByteArray())
                    .firstOrNull { it.command == SoundcoreProtocol.STATE_COMMAND } ?: continue
                log("Resposta recebida com ${state.body.size} bytes")
                val battery = SoundcoreProtocol.parseBattery(state)
                return SoundcoreReadResult(
                    battery,
                    state,
                    if (battery == null) "Resposta do fone em formato desconhecido" else null,
                )
            }
            return SoundcoreReadResult(null, null, "O fone encerrou o canal sem informar a bateria")
        }

        private fun finish(result: SoundcoreReadResult) {
            if (!finished.compareAndSet(false, true)) return
            mainHandler.removeCallbacks(timeout)
            closeSocket()
            if (active === this) active = null
            callback(result)
        }

        private fun log(message: String) {
            mainHandler.post { if (!finished.get()) eventSink(message) }
        }

        private fun closeSocket() {
            try {
                socket?.close()
            } catch (_: IOException) {
                // O canal ja caiu; nao ha mais o que liberar.
            }
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        const val BUFFER_SIZE = 1_024
        const val MAX_RECEIVED = 16_384
    }
}
