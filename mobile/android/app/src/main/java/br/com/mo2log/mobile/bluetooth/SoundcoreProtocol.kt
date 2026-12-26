package br.com.mo2log.mobile.bluetooth

import java.util.UUID

/** Nivel de 0 a 5 informado pelo fone; nulo quando a parte esta fora de alcance (255) ou o valor e invalido. */
data class SoundcoreBatteryReading(
    val leftLevel: Int?,
    val rightLevel: Int?,
    val caseLevel: Int?,
    val leftCharging: Boolean,
    val rightCharging: Boolean,
) {
    val leftPercent: Int? get() = leftLevel?.let(::percentOf)
    val rightPercent: Int? get() = rightLevel?.let(::percentOf)
    val casePercent: Int? get() = caseLevel?.let(::percentOf)

    fun hasData(): Boolean = leftLevel != null || rightLevel != null || caseLevel != null

    private fun percentOf(level: Int): Int = level * 100 / SoundcoreProtocol.MAX_LEVEL
}

class SoundcorePacket(val command: Int, val body: ByteArray)

/**
 * Leitura do estado do Sport X20 (A3968) pelo canal RFCOMM proprio da Soundcore.
 * O unico pacote que o app envia e [STATE_REQUEST], que consulta o estado e nao muda configuracoes.
 */
object SoundcoreProtocol {
    const val MAX_LEVEL = 5
    const val STATE_COMMAND = 0x0101

    private const val HEADER_SIZE = 9
    private const val MIN_PACKET_SIZE = HEADER_SIZE + 1
    private const val MAX_PACKET_SIZE = 1_024
    private const val SERIAL_START = 16
    private const val SERIAL_END = 32
    private const val CASE_LEVEL_INDEX = 37
    private const val MODEL = "3968"
    private const val VENDOR_UUID_PREFIX = "0cf12d31-fac3-4553-bd80-d6832e7"
    private val inboundPrefix = byteArrayOf(0x09, 0xff.toByte(), 0x00, 0x00, 0x01)

    val STATE_REQUEST: ByteArray
        get() = byteArrayOf(0x08, 0xee.toByte(), 0x00, 0x00, 0x00, 0x01, 0x01, 0x0a, 0x00, 0x02)

    fun findService(uuids: List<UUID>): UUID? =
        uuids.firstOrNull { it.toString().startsWith(VENDOR_UUID_PREFIX, ignoreCase = true) }

    /** Pacotes completos e com soma correta; o que chegou pela metade fica para a proxima leitura. */
    fun parsePackets(stream: ByteArray): List<SoundcorePacket> {
        val packets = mutableListOf<SoundcorePacket>()
        var index = 0
        while (index + MIN_PACKET_SIZE <= stream.size) {
            if (!inboundPrefix.indices.all { stream[index + it] == inboundPrefix[it] }) {
                index += 1
                continue
            }
            val size = unsigned(stream, index + 7) or (unsigned(stream, index + 8) shl 8)
            if (size !in MIN_PACKET_SIZE..MAX_PACKET_SIZE) {
                index += 1
                continue
            }
            val end = index + size
            if (end > stream.size) {
                index += 1
                continue
            }
            val checksum = (index until end - 1).sumOf { unsigned(stream, it) } and 0xff
            if (checksum != unsigned(stream, end - 1)) {
                index += 1
                continue
            }
            packets += SoundcorePacket(
                command = (unsigned(stream, index + 5) shl 8) or unsigned(stream, index + 6),
                body = stream.copyOfRange(index + HEADER_SIZE, end - 1),
            )
            index = end
        }
        return packets
    }

    /** Nulo se o pacote nao for o estado de um Sport X20, para nao interpretar bytes de outro modelo. */
    fun parseBattery(packet: SoundcorePacket): SoundcoreBatteryReading? {
        val body = packet.body
        if (packet.command != STATE_COMMAND || body.size <= CASE_LEVEL_INDEX) return null
        val model = String(body, SERIAL_START, MODEL.length, Charsets.US_ASCII)
        if (model != MODEL) return null
        return SoundcoreBatteryReading(
            leftLevel = level(body, 2),
            rightLevel = level(body, 3),
            caseLevel = level(body, CASE_LEVEL_INDEX),
            leftCharging = unsigned(body, 4) == 1,
            rightCharging = unsigned(body, 5) == 1,
        ).takeIf { it.hasData() }
    }

    /** O numero de serie contem o endereco Bluetooth, por isso nunca aparece no relatorio. */
    fun redactedHex(packet: SoundcorePacket): String = packet.body.indices.joinToString(" ") { index ->
        if (packet.command == STATE_COMMAND && index in SERIAL_START until SERIAL_END) {
            "**"
        } else {
            unsigned(packet.body, index).toString(16).uppercase().padStart(2, '0')
        }
    }

    private fun level(body: ByteArray, index: Int): Int? = unsigned(body, index).takeIf { it in 0..MAX_LEVEL }

    private fun unsigned(bytes: ByteArray, index: Int): Int = bytes[index].toInt() and 0xff
}
