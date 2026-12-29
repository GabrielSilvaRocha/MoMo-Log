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

    /**
     * Meta de repeticoes de cada serie de hoje, a partir do ultimo treino. Com a mesma carga repete a ultima vez e
     * pede uma a mais quando sobraram pelo menos duas; com carga maior recomeca no minimo da faixa.
     */
    fun repGoals(previous: List<Mo2LoadSet>, load: Double, count: Int, lowReps: Int, highReps: Int): List<Int> {
        val rpe = previous.mapNotNull { it.rpe }.takeIf { it.isNotEmpty() }?.average()
        val extra = if (rpe != null && 10.0 - rpe >= TargetReserveReps) 1 else 0
        return List(count) { index ->
            val last = previous.getOrNull(index) ?: previous.lastOrNull()
            when {
                last == null || load > last.load + SameLoad -> lowReps
                load < last.load - SameLoad -> last.reps.coerceIn(lowReps, highReps)
                else -> (last.reps + extra).coerceIn(lowReps, highReps)
            }
        }
    }

    /** "10, 10 e 8 com 20 kg"; a carga so aparece uma vez quando nao muda. */
    fun setsLabel(sets: List<Mo2LoadSet>, formatLoad: (Double) -> String): String {
        fun joined(items: List<String>) =
            if (items.size < 2) items.joinToString() else items.dropLast(1).joinToString(", ") + " e " + items.last()
        val sameLoad = sets.all { abs(it.load - sets.first().load) < SameLoad }
        if (!sameLoad) return joined(sets.map { it.reps.toString() + " com " + formatLoad(it.load) })
        val reps = joined(sets.map { it.reps.toString() })
        return if (sets.first().load > 0.0) reps + " com " + formatLoad(sets.first().load) else "$reps repetições"
    }

    private fun higher(load: Double, available: List<Double>?, step: (Double) -> Double): Double =
        if (available == null) half(load + step(load))
        else available.filter { it > load + SameLoad }.minOrNull() ?: load

    private fun lower(load: Double, available: List<Double>?, step: (Double) -> Double): Double =
        if (available == null) half((load - step(load)).coerceAtLeast(0.0))
        else available.filter { it < load - SameLoad }.maxOrNull() ?: load

    private fun half(value: Double): Double = (value * 2.0).roundToInt() / 2.0
}
