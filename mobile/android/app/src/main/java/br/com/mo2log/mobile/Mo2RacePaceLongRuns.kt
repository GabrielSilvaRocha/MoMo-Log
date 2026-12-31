package br.com.mo2log.mobile

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor
import kotlin.math.roundToInt

/** Escolha da pessoa: terminar alguns longoes em ritmo de prova, a partir de um dia. */
data class Mo2RacePaceChoice(val speedKmh: Double, val fromDay: String) {
    fun encode(): String = "$speedKmh|$fromDay"

    companion object {
        fun decode(value: String?): Mo2RacePaceChoice? {
            val (speed, day) = value?.split('|')?.takeIf { it.size == 2 } ?: return null
            return speed.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { Mo2RacePaceChoice(it, day) }
        }
    }
}

/** Troca o fim de alguns longoes por ritmo de prova, sem mudar a distancia total. */
object Mo2RacePaceLongRuns {
    const val StageTitle = "Ritmo de prova"
    private const val MinimumLongKm = 8.0
    private const val FirstKm = 2.0
    private const val MostKm = 5.0
    private const val MostShare = 0.4

    /** Um longao bem menor que o anterior e de descanso e fica leve. */
    private const val RecoveryShare = 0.9

    /** As duas ultimas semanas antes da prova sao de descanso. */
    private const val TaperDays = 14L

    /** O ritmo precisa ser claramente mais rapido que o do longao. */
    private const val MinimumGain = 1.05

    /**
     * Velocidade para os trechos: a da meta, ou a da previsao quando o teste mostrou menos que isso. Nulo sem um teste,
     * porque treino forte nao diz o suficiente para mirar um ritmo.
     */
    fun speedFor(forecast: Mo2RaceForecast?, goalSeconds: Long, distanceKm: Double): Double? {
        if (forecast == null || !forecast.evidence.maximal || goalSeconds <= 0L) return null
        val seconds = maxOf(goalSeconds, forecast.middleSeconds)
        return floor(distanceKm / (seconds / 3600.0) * 10.0 + 0.0001) / 10.0
    }

    /** Quilometros em ritmo de prova de cada longao escolhido, pelo id. */
    fun segments(plan: List<RunningWorkout>, choice: Mo2RacePaceChoice, dayOf: (RunningWorkout) -> String): Map<String, Double> {
        val race = plan.firstOrNull { it.isRace }?.let(dayOf)?.let(::parse) ?: return emptyMap()
        val start = parse(choice.fromDay) ?: return emptyMap()
        val longRuns = plan.filterNot { it.isAnyRace }
            .mapNotNull { run -> parse(dayOf(run))?.let { it to run } }
            .filter { it.first.isBefore(race) }
            .groupBy { Mo2TrainingLoad.mondayOf(it.first.toString()) }
            .values.map { week -> week.maxBy { distance(it.second) } }
            .sortedBy { it.first }
        val result = linkedMapOf<String, Double>()
        longRuns.forEachIndexed { index, (day, run) ->
            val km = distance(run)
            val previous = longRuns.getOrNull(index - 1)?.second?.let(::distance) ?: 0.0
            val fits = !day.isBefore(start) && ChronoUnit.DAYS.between(day, race) > TaperDays &&
                km >= MinimumLongKm && km >= previous * RecoveryShare &&
                run.stages.size == 1 && choice.speedKmh >= run.stages.single().speedKmh * MinimumGain
            if (fits) result[run.id] = minOf(FirstKm + result.size, MostKm, floor(km * MostShare * 2.0) / 2.0)
        }
        return result
    }

    fun apply(plan: List<RunningWorkout>, choice: Mo2RacePaceChoice, dayOf: (RunningWorkout) -> String): List<RunningWorkout> {
        val segments = segments(plan, choice, dayOf)
        return plan.map { run ->
            val km = segments[run.id] ?: return@map run
            val easy = run.stages.single()
            run.copy(stages = listOf(
                easy.copy(distanceKm = ((easy.distanceKm - km) * 100.0).roundToInt() / 100.0),
                RunningStage(StageTitle, km, choice.speedKmh, "Termine no ritmo da prova. Se pesar, volte ao ritmo leve."),
            ))
        }
    }

    /** Junta de novo os trechos, para o plano salvo nunca guardar a escolha. Um trecho que a pessoa editou fica. */
    fun undo(plan: List<RunningWorkout>, choice: Mo2RacePaceChoice, ids: Set<String>): List<RunningWorkout> = plan.map { run ->
        val last = run.stages.lastOrNull()
        if (run.id !in ids || run.stages.size != 2 || last?.title != StageTitle || last.speedKmh != choice.speedKmh) return@map run
        val easy = run.stages.first()
        run.copy(stages = listOf(easy.copy(distanceKm = ((easy.distanceKm + last.distanceKm) * 100.0).roundToInt() / 100.0)))
    }

    private fun distance(run: RunningWorkout): Double = run.stages.sumOf { it.distanceKm }

    private fun parse(day: String): LocalDate? = runCatching { LocalDate.parse(day) }.getOrNull()
}
