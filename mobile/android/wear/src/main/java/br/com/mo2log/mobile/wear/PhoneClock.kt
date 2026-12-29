package br.com.mo2log.mobile.wear

/**
 * Diferenca entre a hora do relogio e a do celular, em milissegundos. O treino usa horarios do celular.
 * Cada envio prova um limite: ele nao chegou antes de sair, nem saiu antes do toque que respondeu.
 * So corrige o que os limites provam; dentro deles, considera as horas iguais.
 */
class PhoneClock(offset: Long = 0L) {
    var offset = offset
        private set
    private var lower = Long.MIN_VALUE
    private var upper = Long.MAX_VALUE
    private val asked = LinkedHashMap<String, Long>()

    fun asked(id: String, at: Long) {
        asked[id] = at
        while (asked.size > MAX_ASKED) asked.remove(asked.keys.first())
    }

    fun received(ack: String, sentAt: Long, receivedAt: Long) {
        if (sentAt <= 0L) return
        val latest = receivedAt - sentAt
        val earliest = asked.remove(ack)?.let { it - sentAt }
        when {
            earliest != null -> {
                lower = earliest
                upper = latest
            }
            // A hora de um dos dois foi acertada.
            latest < lower -> {
                lower = Long.MIN_VALUE
                upper = latest
            }
            else -> upper = minOf(upper, latest)
        }
        offset = when {
            earliest != null || upper < offset -> if (0L in lower..upper) 0L else if (upper < 0L) upper else lower
            else -> offset
        }
    }

    private companion object {
        const val MAX_ASKED = 10
    }
}
