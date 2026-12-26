package br.com.mo2log.mobile.bluetooth

import java.util.UUID
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundcoreProtocolTest {
    @Test
    fun requestHasValidChecksum() {
        val request = SoundcoreProtocol.STATE_REQUEST
        assertEquals(request.size, request[7].toInt())
        assertEquals(request.last(), request.dropLast(1).sumOf { it.toInt() and 0xff }.toByte())
    }

    @Test
    fun findsVendorServiceAmongOthers() {
        val vendor = UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b3968")
        val serial = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
        assertEquals(vendor, SoundcoreProtocol.findService(listOf(serial, vendor)))
        assertNull(SoundcoreProtocol.findService(listOf(serial)))
    }

    @Test
    fun readsBothSidesAndCase() {
        val battery = SoundcoreProtocol.parseBattery(SoundcoreProtocol.parsePackets(packet(body())).single())!!
        assertEquals(80, battery.leftPercent)
        assertEquals(60, battery.rightPercent)
        assertEquals(40, battery.casePercent)
        assertFalse(battery.leftCharging)
        assertTrue(battery.rightCharging)
    }

    @Test
    fun missingSideIsNotShownAsPercent() {
        val packet = SoundcorePacket(0x0101, body(left = 255, case = 9))
        val battery = SoundcoreProtocol.parseBattery(packet)!!
        assertNull(battery.leftPercent)
        assertNull(battery.casePercent)
        assertEquals(60, battery.rightPercent)
    }

    @Test
    fun waitsForTheRestOfASplitPacket() {
        val bytes = packet(body())
        assertTrue(SoundcoreProtocol.parsePackets(bytes.copyOf(60)).isEmpty())
        assertEquals(1, SoundcoreProtocol.parsePackets(bytes).size)
    }

    @Test
    fun skipsNoiseAndOtherPackets() {
        val stream = byteArrayOf(1, 9, 2) + packet(byteArrayOf(4, 5), 0x0103) + packet(body())
        val packets = SoundcoreProtocol.parsePackets(stream)
        assertEquals(listOf(0x0103, 0x0101), packets.map { it.command })
        assertArrayEquals(byteArrayOf(4, 5), packets.first().body)
        assertNull(SoundcoreProtocol.parseBattery(packets.first()))
    }

    @Test
    fun rejectsCorruptedPacket() {
        val bytes = packet(body())
        bytes[20] = (bytes[20] + 1).toByte()
        assertTrue(SoundcoreProtocol.parsePackets(bytes).isEmpty())
    }

    @Test
    fun rejectsAnotherModelAndShortBody() {
        assertNull(SoundcoreProtocol.parseBattery(SoundcorePacket(0x0101, body(model = "3959"))))
        assertNull(SoundcoreProtocol.parseBattery(SoundcorePacket(0x0101, body().copyOf(30))))
    }

    @Test
    fun hidesSerialNumber() {
        val hex = SoundcoreProtocol.redactedHex(SoundcorePacket(0x0101, body())).split(" ")
        assertEquals(143, hex.size)
        assertTrue(hex.subList(16, 32).all { it == "**" })
        assertEquals("04", hex[2])
    }

    private fun body(left: Int = 4, right: Int = 3, case: Int = 2, model: String = "3968"): ByteArray {
        val body = ByteArray(143)
        body[2] = left.toByte()
        body[3] = right.toByte()
        body[5] = 1
        "01.6501.65${model}aabbccddeeff".toByteArray().copyInto(body, 6)
        body[37] = case.toByte()
        return body
    }

    private fun packet(body: ByteArray, command: Int = 0x0101): ByteArray {
        val size = body.size + 10
        val head = intArrayOf(0x09, 0xff, 0, 0, 1, command shr 8, command and 0xff, size and 0xff, size shr 8)
        val bytes = head.map { it.toByte() }.toByteArray() + body
        return bytes + bytes.sumOf { it.toInt() and 0xff }.toByte()
    }
}
