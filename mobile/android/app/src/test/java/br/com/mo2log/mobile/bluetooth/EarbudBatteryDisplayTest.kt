package br.com.mo2log.mobile.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EarbudBatteryDisplayTest {
    @Test
    fun hiddenUnlessConnectedWithReadingFromThisConnection() {
        assertNull(EarbudBatteryDisplay.from(null))
        assertNull(EarbudBatteryDisplay.from(state(status = BluetoothConnectionStatus.PAIRED_DISCONNECTED)))
        assertNull(EarbudBatteryDisplay.from(state(stale = true)))
        assertNull(EarbudBatteryDisplay.from(state(left = null, right = null, case = null)))
    }

    @Test
    fun showsBothSidesAndCase() {
        val display = checkNotNull(EarbudBatteryDisplay.from(state()))

        assertEquals("100%", display.left)
        assertEquals("80%", display.right)
        assertEquals("40%", display.case)
        assertFalse(display.low)
        assertEquals("Bateria do fone: esquerdo 100%, direito 80%, estojo 40%", display.description())
    }

    @Test
    fun warnsWhenOneSideReachesTwentyPercentButNotForTheCase() {
        assertTrue(checkNotNull(EarbudBatteryDisplay.from(state(right = 20))).low)
        assertFalse(checkNotNull(EarbudBatteryDisplay.from(state(right = 40, case = 0))).low)
    }

    @Test
    fun missingSideHasNoNumberAndMissingCaseIsOmitted() {
        val display = checkNotNull(EarbudBatteryDisplay.from(state(left = null, case = null)))

        assertEquals("\u2013", display.left)
        assertNull(display.case)
        assertEquals("Bateria do fone: esquerdo sem leitura, direito 80%", display.description())
    }

    private fun state(
        status: BluetoothConnectionStatus = BluetoothConnectionStatus.CONNECTED,
        left: Int? = 100,
        right: Int? = 80,
        case: Int? = 40,
        stale: Boolean = false,
    ) = SportX20BatteryState.create(
        connectionStatus = status,
        leftBatteryPercent = left,
        rightBatteryPercent = right,
        caseBatteryPercent = case,
        lastUpdatedAt = 1L,
        dataSource = BluetoothBatteryDataSourceType.SPORT_X20_PROPRIETARY_PROTOCOL,
        isStale = stale,
    )
}
