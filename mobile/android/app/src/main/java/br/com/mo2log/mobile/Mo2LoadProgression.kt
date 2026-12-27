package br.com.mo2log.mobile

import kotlin.math.abs
import kotlin.math.roundToInt

data class Mo2LoadSet(
    val load: Double,
    val reps: Int,
    /** Esforco de 1 a 10; nulo quando a pessoa nao informou. */
    val rpe: Double?,
)

enum class Mo2LoadMove { NoLoad, NoEffort, Up, TopWeight, Hold, HoldHard, Down }

data class Mo2LoadDecision(
    val move: Mo2LoadMove,
    val currentLoad: Double,
    val nextLoad: Double,
    val averageRpe: Double?,
)

/** Decide a proxima carga pelas series mais recentes de um exercicio. */
object Mo2LoadProgression {
    const val ChecklistNote = "Checklist do treino"
    const val MaxReserveReps = 4

    /** Folga que o plano pede ao chegar no topo da faixa. */
    private const val TargetReserveReps = 2.0
    private const val SameLoad = 0.001

    fun rpeForReserve(reserveReps: Int): Double = 10.0 - reserveReps.coerceIn(0, MaxReserveReps)

    /**
     * Ate a v13.0.0 o checklist gravava RIR 2 e RPE 8 em toda serie. Esse par, sem a marca de esforco informado,
     * nao diz nada sobre o treino. Se um dos dois foi corrigido no historico, vale o corrigido.
     */
    fun reportedRpe(notes: String, reserveReps: Int?, rpe: Double?, informed: Boolean): Double? {
        val known = rpe?.takeIf { it.isFinite() && it in 1.0..10.0 }
        if (informed || notes != ChecklistNote || known == null || abs(known - 8.0) > SameLoad) {
            return known ?: reserveReps?.let(::rpeForReserve)
        }
        return reserveReps?.takeIf { it != 2 }?.let(::rpeForReserve)
    }

    /**
     * @param sets series do ultimo dia em que o exercicio foi feito
     * @param available pesos que a pessoa cadastrou, ou nulo para usar [step]
     */
    fun decide(
        sets: List<Mo2LoadSet>,
        lowReps: Int,
        highReps: Int,
        available: List<Double>?,
        step: (Double) -> Double,
    ): Mo2LoadDecision {
        val load = sets.maxOfOrNull { it.load } ?: 0.0
        // Aquecimento e series com carga reduzida nao contam para a decisao.
        val working = sets.filter { abs(it.load - load) < SameLoad }
        val rpe = working.mapNotNull { it.rpe }.takeIf { it.isNotEmpty() }?.average()
        if (load <= 0.0) return Mo2LoadDecision(Mo2LoadMove.NoLoad, 0.0, 0.0, rpe)

        val reps = working.map { it.reps }.average()
        val reserve = rpe?.let { 10.0 - it }
        fun decision(move: Mo2LoadMove, next: Double = load) = Mo2LoadDecision(move, load, next, rpe)
        return when {
            reps < lowReps || (reserve != null && reserve < 0.5) -> decision(Mo2LoadMove.Down, lower(load, available, step))
            reserve == null -> decision(Mo2LoadMove.NoEffort)
            reps + reserve >= highReps + TargetReserveReps -> {
                val next = higher(load, available, step)
                decision(if (next > load) Mo2LoadMove.Up else Mo2LoadMove.TopWeight, next)
            }
            reserve < 1.5 -> decision(Mo2LoadMove.HoldHard)
            else -> decision(Mo2LoadMove.Hold)
        }
    }

    private fun higher(load: Double, available: List<Double>?, step: (Double) -> Double): Double =
        if (available == null) half(load + step(load))
        else available.filter { it > load + SameLoad }.minOrNull() ?: load

    private fun lower(load: Double, available: List<Double>?, step: (Double) -> Double): Double =
        if (available == null) half((load - step(load)).coerceAtLeast(0.0))
        else available.filter { it < load - SameLoad }.maxOrNull() ?: load

    private fun half(value: Double): Double = (value * 2.0).roundToInt() / 2.0
}
