package br.com.mo2log.mobile

import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Projecao de tempo e textos para a distancia da prova configurada. */
object Mo2RaceForecastRules {
    private const val ReferenceDistanceKm = 5.0
    private const val RiegelExponent = 1.06
    private const val MinPaceSeconds = 180.0
    private const val MaxPaceSeconds = 1440.0

    /** Uma corrida so entra nas estimativas quando o equivalente em 5 km fica entre 15 min e 2 h. */
    fun isPlausibleRun(distanceKm: Double, paceSecondsPerKm: Long): Boolean {
        if (distanceKm !in 1.0..20.0 || paceSecondsPerKm <= 0L) return false
        return riegel(distanceKm, paceSecondsPerKm, ReferenceDistanceKm).roundToLong() in 900L..7200L
    }

    fun projectedSeconds(distanceKm: Double, paceSecondsPerKm: Long, targetDistanceKm: Double): Long? {
        if (targetDistanceKm <= 0.0 || !isPlausibleRun(distanceKm, paceSecondsPerKm)) return null
        return riegel(distanceKm, paceSecondsPerKm, targetDistanceKm).roundToLong()
    }

    fun secondsAtSpeed(targetDistanceKm: Double, speedKmh: Double): Long {
        val pace = (3600.0 / speedKmh).coerceIn(MinPaceSeconds, MaxPaceSeconds)
        return (targetDistanceKm * pace).roundToLong()
    }

    fun paceSeconds(totalSeconds: Long, distanceKm: Double): Long =
        (totalSeconds.toDouble() / distanceKm).roundToLong().coerceAtLeast(1L)

    /** Provas mais longas exigem mais volume recente para a mesma confianca. */
    fun confidence(sampleCount: Int, totalDistanceKm: Double, targetDistanceKm: Double): String {
        val reference = targetDistanceKm.coerceAtLeast(ReferenceDistanceKm)
        return when {
            sampleCount >= 5 && totalDistanceKm >= reference * 4.0 -> "Alta"
            sampleCount >= 2 && totalDistanceKm >= reference * 1.2 -> "Média"
            else -> "Baixa"
        }
    }

    /** Converte uma tolerancia definida para 5 km para a escala da prova atual. */
    fun scaledTolerance(secondsForFiveKm: Long, targetDistanceKm: Double): Long =
        (secondsForFiveKm * (targetDistanceKm / ReferenceDistanceKm).pow(RiegelExponent)).roundToLong().coerceAtLeast(1L)

    fun distanceLabel(distanceKm: Double): String {
        val hundredths = (distanceKm * 100.0).roundToInt()
        val pattern = when {
            hundredths % 100 == 0 -> "%.0f km"
            hundredths % 10 == 0 -> "%.1f km"
            else -> "%.2f km"
        }
        return String.format(Locale("pt", "BR"), pattern, hundredths / 100.0)
    }

    private fun riegel(distanceKm: Double, paceSecondsPerKm: Long, targetDistanceKm: Double): Double =
        paceSecondsPerKm * distanceKm * (targetDistanceKm / distanceKm).pow(RiegelExponent)
}
