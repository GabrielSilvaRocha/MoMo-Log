package br.com.mo2log.mobile

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

/** Um trecho de 1 km (ou o resto da prova) com o ritmo e o tempo que o relogio deve marcar no fim dele. */
data class Mo2RaceSplit(
    val endKm: Double,
    val distanceKm: Double,
    val paceSecondsPerKm: Long,
    val elapsedSeconds: Long,
)

/** Reparte o tempo alvo da prova: comeca um pouco mais lento, assenta no ritmo medio e acelera no fim. */
object Mo2RacePacePlan {
    private const val StartShare = 0.15
    private const val FinishShare = 0.25
    private const val StartSlowdown = 1.03
    private const val MinimumDistanceForPhases = 4.0

    fun splits(distanceKm: Double, targetSeconds: Long): List<Mo2RaceSplit> {
        if (distanceKm <= 0.0 || targetSeconds <= 0L) return emptyList()
        val ends = kilometers(distanceKm)
        val average = targetSeconds / distanceKm
        val phased = distanceKm >= MinimumDistanceForPhases
        val startKm = if (phased) ceil(distanceKm * StartShare) else 0.0
        val finishFrom = if (phased) floor(distanceKm * (1.0 - FinishShare)) else 0.0
        val startPace = (average * StartSlowdown).roundToLong().toDouble()
        val middlePace = average.roundToLong().toDouble()
        val beforeFinish = startKm * startPace + (finishFrom - startKm).coerceAtLeast(0.0) * middlePace
        // O trecho final absorve a folga, entao a soma fecha exatamente no tempo alvo.
        val finishPace = (targetSeconds - beforeFinish) / (distanceKm - finishFrom)

        fun elapsedAt(km: Double): Long = when {
            km >= distanceKm -> targetSeconds
            km <= startKm -> (km * startPace).roundToLong()
            km <= finishFrom -> (startKm * startPace + (km - startKm) * middlePace).roundToLong()
            else -> (beforeFinish + (km - finishFrom) * finishPace).roundToLong()
        }

        var previous = 0.0
        return ends.map { end ->
            val length = end - previous
            val elapsed = elapsedAt(end)
            val pace = ((elapsed - elapsedAt(previous)) / length).roundToLong()
            previous = end
            Mo2RaceSplit(end, length, pace, elapsed)
        }
    }

    private fun kilometers(distanceKm: Double): List<Double> {
        val whole = floor(distanceKm + 0.0001).toInt()
        val ends = (1..whole).map { it.toDouble() }
        return if (distanceKm - whole > 0.01) ends + distanceKm else ends.dropLast(1) + distanceKm
    }
}
