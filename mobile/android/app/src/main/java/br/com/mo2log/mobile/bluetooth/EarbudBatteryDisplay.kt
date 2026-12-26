package br.com.mo2log.mobile.bluetooth

/** O que o pop-up de bateria mostra. So existe com o fone conectado e uma leitura desta conexao. */
data class EarbudBatteryDisplay(
    val left: String,
    val right: String,
    val single: String?,
    val case: String?,
    val leftCharging: Boolean,
    val rightCharging: Boolean,
    val low: Boolean,
) {
    fun description(): String {
        val parts = if (single != null) {
            listOf(single)
        } else {
            listOf(sideDescription("esquerdo", left, leftCharging), sideDescription("direito", right, rightCharging))
        }
        val all = parts + listOfNotNull(case?.let { "estojo $it" })
        return "Bateria do fone: " + all.joinToString(", ") + if (low) ". Bateria baixa" else ""
    }

    private fun sideDescription(side: String, value: String, charging: Boolean): String = when {
        value == NO_READING -> "$side sem leitura"
        charging -> "$side $value carregando"
        else -> "$side $value"
    }

    companion object {
        const val LOW_PERCENT = 20
        private const val NO_READING = "\u2013"

        fun from(state: SportX20BatteryState?): EarbudBatteryDisplay? {
            if (state == null || state.isStale || !state.hasBatteryData()) return null
            if (state.connectionStatus != BluetoothConnectionStatus.CONNECTED) return null
            val sides = listOfNotNull(state.leftBatteryPercent, state.rightBatteryPercent)
            val single = state.combinedBatteryPercent.takeIf { sides.isEmpty() }
            return EarbudBatteryDisplay(
                left = percent(state.leftBatteryPercent) ?: NO_READING,
                right = percent(state.rightBatteryPercent) ?: NO_READING,
                single = percent(single),
                case = percent(state.caseBatteryPercent) ?: state.caseBatteryRange,
                leftCharging = state.leftCharging,
                rightCharging = state.rightCharging,
                low = (sides + listOfNotNull(single)).any { it <= LOW_PERCENT },
            )
        }

        private fun percent(value: Int?): String? = value?.let { "$it%" }
    }
}
