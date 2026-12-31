package br.com.mo2log.mobile

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Uma corrida que mostra do que a pessoa e capaz. */
data class Mo2RaceEvidence(
    val title: String,
    val day: String,
    val distanceKm: Double,
    val paceSecondsPerKm: Long,
    /** Prova ou corrida continua com esforco 9 ou 10. Os outros sao treinos fortes, abaixo do limite. */
    val maximal: Boolean,
)

data class Mo2RaceForecast(
    val fastestSeconds: Long,
    val slowestSeconds: Long,
    val evidence: Mo2RaceEvidence,
    val confidence: String,
) {
    val middleSeconds: Long get() = (fastestSeconds + slowestSeconds) / 2L
}

/** Projecao de tempo e textos para a distancia da prova configurada. */
object Mo2RaceForecastRules {
    /** Aceleracoes curtas no fim de uma corrida leve nao fazem dela um treino forte. */
    const val MinimumHardKm = 1.5
    private const val ReferenceDistanceKm = 5.0
    private const val RiegelExponent = 1.06
    private const val LongExponent = 1.08
    private const val HalfKm = 21.1
    private const val EvidenceDays = 56L
    private const val FreshTestDays = 28L
    private const val MinimumEvidenceKm = 3.0
    private const val TrainingReserve = 0.08
    private const val CloseTestMargin = 0.03
    private const val ShortTestMargin = 0.05

    /** Uma corrida so entra nas estimativas quando o equivalente em 5 km fica entre 15 min e 2 h. */
    fun isPlausibleRun(distanceKm: Double, paceSecondsPerKm: Long): Boolean {
        if (distanceKm !in 1.0..45.0 || paceSecondsPerKm <= 0L) return false
        return riegel(distanceKm, paceSecondsPerKm, ReferenceDistanceKm).roundToLong() in 900L..7200L
    }

    fun projectedSeconds(distanceKm: Double, paceSecondsPerKm: Long, targetDistanceKm: Double): Long? {
        if (targetDistanceKm <= 0.0 || !isPlausibleRun(distanceKm, paceSecondsPerKm)) return null
        return riegel(distanceKm, paceSecondsPerKm, targetDistanceKm).roundToLong()
    }

    fun paceSeconds(totalSeconds: Long, distanceKm: Double): Long =
        (totalSeconds.toDouble() / distanceKm).roundToLong().coerceAtLeast(1L)

    /**
     * Um teste vale por ele mesmo. Um treino forte tem aquecimento e pausas, entao a media dele e o pior caso, e a
     * prova pode sair ate [TrainingReserve] mais rapida. Treino leve nao entra: mede o plano, nao a forma.
     */
    fun forecast(evidence: List<Mo2RaceEvidence>, today: String, targetDistanceKm: Double): Mo2RaceForecast? {
        data class Candidate(val run: Mo2RaceEvidence, val seconds: Long, val age: Long)
        val candidates = evidence.mapNotNull { run ->
            val age = daysBetween(run.day, today)?.takeIf { it in 0L..EvidenceDays } ?: return@mapNotNull null
            if (run.distanceKm < MinimumEvidenceKm) return@mapNotNull null
            projectedSeconds(run.distanceKm, run.paceSecondsPerKm, targetDistanceKm)?.let { Candidate(run, it, age) }
        }
        val test = candidates.filter { it.run.maximal }.minByOrNull { it.age }
        val training = candidates.filterNot { it.run.maximal }
        val best = training.minByOrNull { it.seconds }
        // Um treino mais rapido que o ultimo teste mostra que a pessoa ja passou dele.
        if (test != null && (best == null || test.seconds <= best.seconds)) {
            val close = test.run.distanceKm >= targetDistanceKm / 2.0
            val margin = if (close) CloseTestMargin else ShortTestMargin
            val solid = test.age <= FreshTestDays && test.run.distanceKm >= targetDistanceKm / 3.0
            return Mo2RaceForecast(
                (test.seconds * (1.0 - margin)).roundToLong(),
                (test.seconds * (1.0 + margin)).roundToLong(),
                test.run,
                if (solid) "Alta" else "Média",
            )
        }
        if (best == null) return null
        return Mo2RaceForecast(
            (best.seconds * (1.0 - TrainingReserve)).roundToLong(),
            best.seconds,
            best.run,
            if (training.size >= 3) "Média" else "Baixa",
        )
    }

    /** "81 a 88 min" */
    fun rangeLabel(forecast: Mo2RaceForecast): String {
        val fastest = (forecast.fastestSeconds / 60.0).roundToLong()
        val slowest = (forecast.slowestSeconds / 60.0).roundToLong()
        return if (fastest == slowest) "$fastest min" else "$fastest a $slowest min"
    }

    /** Tempo em [distanceKm] que equivale a meta da prova. */
    fun equivalentSeconds(targetSeconds: Long, targetDistanceKm: Double, distanceKm: Double): Long =
        (targetSeconds * effort(distanceKm) / effort(targetDistanceKm)).roundToLong()

    fun distanceLabel(distanceKm: Double): String {
        val hundredths = (distanceKm * 100.0).roundToInt()
        val pattern = when {
            hundredths % 100 == 0 -> "%.0f km"
            hundredths % 10 == 0 -> "%.1f km"
            else -> "%.2f km"
        }
        return String.format(Locale("pt", "BR"), pattern, hundredths / 100.0)
    }

    private fun daysBetween(from: String, to: String): Long? =
        runCatching { ChronoUnit.DAYS.between(LocalDate.parse(from), LocalDate.parse(to)) }.getOrNull()

    private fun riegel(distanceKm: Double, paceSecondsPerKm: Long, targetDistanceKm: Double): Double =
        paceSecondsPerKm * distanceKm * effort(targetDistanceKm) / effort(distanceKm)

    /** Depois da meia maratona o ritmo cai mais do que a formula comum preve. */
    private fun effort(distanceKm: Double): Double =
        if (distanceKm <= HalfKm) distanceKm.pow(RiegelExponent)
        else HalfKm.pow(RiegelExponent) * (distanceKm / HalfKm).pow(LongExponent)
}
