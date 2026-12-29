package br.com.mo2log.mobile

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Um treino planejado para a semana avaliada e como ele foi feito. */
data class Mo2PlannedRunResult(
    val plannedDistanceKm: Double,
    val plannedSpeedKmh: Double,
    /** Tem tiros, blocos fortes ou aceleracoes: esforco maior e esperado. */
    val quality: Boolean,
    val done: Boolean,
    /** Nulos quando a corrida so foi marcada como feita ou os numeros nao sao confiaveis. */
    val distanceKm: Double? = null,
    val speedKmh: Double? = null,
    /** Esforco de 1 a 10; nulo quando a pessoa nao informou. */
    val rpe: Double? = null,
)

enum class Mo2RunMove { AlreadyAdjusted, RaceNear, NoWeek, MissedWeek, Reduce, ReduceMore, NoEffort, Hold, Faster }

data class Mo2RunDecision(val move: Mo2RunMove, val speedOffset: Double, val distanceScale: Double)

/**
 * Ajusta o plano de corrida uma vez por semana, pela ultima semana completa.
 * Cada corrida e comparada com o proprio treino planejado: um longao lento nao e piora depois de um intervalado.
 */
object Mo2RunAdjustment {
    private const val RaceNearDays = 14L
    private const val WeeksBetweenIncreases = 2L
    private const val QualityStageShare = 1.08
    private const val SlowShare = 0.93
    private const val OnPaceShare = 0.97
    private const val ImplausibleShare = 1.25
    private const val ShortShare = 0.80
    private const val MinimumRunsToIncrease = 3
    private val offsetRange = -2.0..2.0
    private val scaleRange = 0.60..1.40

    fun isQuality(workout: RunningWorkout): Boolean = hardDistance(workout.stages) > 0.0

    /** Quilometros nas etapas claramente mais rapidas que a mais lenta do treino. */
    fun hardDistance(stages: List<RunningStage>): Double =
        stages.filter { isHardStage(stages, it) }.sumOf { it.distanceKm }

    fun isHardStage(stages: List<RunningStage>, stage: RunningStage): Boolean {
        val easiest = stages.map { it.speedKmh }.filter { it > 0.0 }.minOrNull() ?: return false
        return stage.speedKmh >= easiest * QualityStageShare
    }

    /**
     * @param monday segunda-feira da semana atual
     * @param lastWeek treinos planejados para a semana anterior, sem a prova
     * @param adjustedWeek segunda-feira da semana em que a ultima sugestao foi aplicada
     */
    fun decide(
        monday: String,
        lastWeek: List<Mo2PlannedRunResult>,
        speedOffset: Double,
        distanceScale: Double,
        adjustedWeek: String?,
        daysToRace: Long?,
    ): Mo2RunDecision {
        fun decision(move: Mo2RunMove, speedStep: Double = 0.0, scale: Double = distanceScale) = Mo2RunDecision(
            move,
            tenths((speedOffset + speedStep).coerceIn(offsetRange)),
            hundredths(scale.coerceIn(scaleRange)),
        )

        val weeksSinceAdjust = adjustedWeek?.let { weeksBetween(it, monday) }
        if (weeksSinceAdjust == 0L) return decision(Mo2RunMove.AlreadyAdjusted)
        if (lastWeek.isEmpty()) return decision(Mo2RunMove.NoWeek)

        val done = lastWeek.filter { it.done }
        val struggled = done.count(::isStruggle)
        if (struggled >= 3) return decision(Mo2RunMove.ReduceMore, -0.2, distanceScale - 0.04)
        if (struggled == 2) return decision(Mo2RunMove.Reduce, -0.1, distanceScale - 0.02)
        // Faltar nao prova que o plano esta rapido demais, entao nada muda no resto do ciclo.
        if (done.size * 2 < lastWeek.size) return decision(Mo2RunMove.MissedWeek)
        if (daysToRace != null && daysToRace in 0L..RaceNearDays) return decision(Mo2RunMove.RaceNear)
        if (struggled > 0) return decision(Mo2RunMove.Hold)

        val informed = done.filter { it.rpe != null }
        if (informed.size < 2) return decision(Mo2RunMove.NoEffort)
        val onPace = done.count { speedShare(it)?.let { share -> share >= OnPaceShare } == true }
        val easy = informed.all { it.rpe!! <= if (it.quality) 7.0 else 5.0 }
        val rested = weeksSinceAdjust == null || weeksSinceAdjust >= WeeksBetweenIncreases
        if (easy && rested && done.size >= lastWeek.size - 1 && onPace >= MinimumRunsToIncrease) {
            // A distancia so volta ao plano original; quem aumenta os quilometros e o proprio plano.
            val scale = if (distanceScale < 1.0) (distanceScale + 0.02).coerceAtMost(1.0) else distanceScale
            return decision(Mo2RunMove.Faster, 0.1, scale)
        }
        return decision(Mo2RunMove.Hold)
    }

    /** A corrida saiu bem pior que o proprio treino pedia. */
    private fun isStruggle(run: Mo2PlannedRunResult): Boolean {
        val hard = run.rpe != null && run.rpe >= if (run.quality) 9.0 else 8.0
        val slow = speedShare(run)?.let { it < SlowShare } == true
        val short = run.distanceKm != null && run.distanceKm < run.plannedDistanceKm * ShortShare
        return hard || slow || short
    }

    private fun speedShare(run: Mo2PlannedRunResult): Double? {
        if (run.speedKmh == null || run.plannedSpeedKmh <= 0.0) return null
        return (run.speedKmh / run.plannedSpeedKmh).takeIf { it <= ImplausibleShare }
    }

    private fun weeksBetween(from: String, to: String): Long? = runCatching {
        ChronoUnit.WEEKS.between(LocalDate.parse(from), LocalDate.parse(to))
    }.getOrNull()

    private fun tenths(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun hundredths(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
