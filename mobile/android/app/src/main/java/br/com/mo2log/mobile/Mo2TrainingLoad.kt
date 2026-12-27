package br.com.mo2log.mobile

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

/** Quanto do treino planejado vale hoje, do mais leve ajuste ao maior. */
enum class Mo2LoadLevel(val loadShare: Double) {
    Normal(1.0),

    /** Check-in amarelo: uma serie a menos e a mesma carga. */
    Tired(1.0),
    LightWeek(0.9),
    RaceWeek(0.9),

    /** Check-in vermelho: duas series por exercicio e carga 20% menor. */
    Exhausted(0.8),
}

/** Reduz o treino do dia sem tocar no plano salvo. */
object Mo2TrainingLoad {
    const val Green = "green"
    const val Yellow = "yellow"
    const val Red = "red"

    private const val RaceWeekDays = 6L
    private const val MinimumSets = 2
    private const val SameLoad = 0.001
    private val leadingSets = Regex("^(\\s*)(\\d+)(?=\\s*[xX×])")

    /** A semana da prova sao os 6 dias anteriores e o proprio dia, qualquer que seja o dia da semana. */
    fun weekLevel(day: String, raceDay: String?, lightWeeks: Set<String>): Mo2LoadLevel {
        val date = parse(day) ?: return Mo2LoadLevel.Normal
        val daysToRace = raceDay?.let(::parse)?.let { ChronoUnit.DAYS.between(date, it) }
        return when {
            daysToRace != null && daysToRace in 0L..RaceWeekDays -> Mo2LoadLevel.RaceWeek
            mondayOf(day) in lightWeeks -> Mo2LoadLevel.LightWeek
            else -> Mo2LoadLevel.Normal
        }
    }

    fun dayLevel(week: Mo2LoadLevel, readiness: String): Mo2LoadLevel = when {
        readiness == Red -> Mo2LoadLevel.Exhausted
        week != Mo2LoadLevel.Normal -> week
        readiness == Yellow -> Mo2LoadLevel.Tired
        else -> Mo2LoadLevel.Normal
    }

    fun sets(planned: Int, level: Mo2LoadLevel): Int {
        val reduced = when (level) {
            Mo2LoadLevel.Normal -> planned
            Mo2LoadLevel.Tired -> planned - 1
            Mo2LoadLevel.LightWeek -> (planned * 0.6).roundToInt()
            Mo2LoadLevel.RaceWeek, Mo2LoadLevel.Exhausted -> MinimumSets
        }
        return reduced.coerceAtLeast(MinimumSets).coerceAtMost(planned)
    }

    /** "4 x 8-10" vira "2 x 8-10". Alvos sem series, como "10 min", ficam iguais. */
    fun target(planned: String, level: Mo2LoadLevel): String = leadingSets.replace(planned) { match ->
        match.groupValues[1] + sets(match.groupValues[2].toInt(), level)
    }

    fun plan(planned: WorkoutPlan, level: Mo2LoadLevel): WorkoutPlan =
        if (level == Mo2LoadLevel.Normal) planned
        else planned.copy(exercises = planned.exercises.map { it.copy(target = target(it.target, level)) })

    /**
     * Carga do dia a partir da ultima carga normal.
     * @param available pesos que a pessoa cadastrou, ou nulo para usar multiplos de [step]
     */
    fun load(base: Double, level: Mo2LoadLevel, available: List<Double>?, step: Double): Double {
        if (base <= 0.0 || level.loadShare >= 1.0) return base
        val goal = base * level.loadShare
        if (available != null) {
            return available.filter { it > 0.0 && it < base - SameLoad }.minByOrNull { abs(it - goal) } ?: base
        }
        if (step <= 0.0) return base
        val rounded = (goal / step).roundToInt() * step
        val lower = if (rounded < base - SameLoad) rounded else base - step
        return if (lower > 0.0) lower else base
    }

    /** So o check-in mexe na corrida: as semanas leves e a da prova ja estao no proprio plano de corrida. */
    fun run(planned: RunningWorkout, readiness: String): RunningWorkout {
        if (planned.isRace) return planned
        val (distanceShare, speedShare) = when (readiness) {
            Yellow -> 1.0 to 0.95
            Red -> 0.6 to 0.9
            else -> return planned
        }
        return planned.copy(stages = planned.stages.map { stage ->
            stage.copy(
                distanceKm = ((stage.distanceKm * distanceShare * 100.0).roundToInt() / 100.0).coerceAtLeast(0.05),
                speedKmh = ((stage.speedKmh * speedShare * 10.0).roundToInt() / 10.0).coerceAtLeast(minOf(4.0, stage.speedKmh)),
            )
        })
    }

    fun mondayOf(day: String): String? =
        parse(day)?.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))?.toString()

    /** Quando a prova muda de data, as semanas marcadas acompanham o ciclo. */
    fun shiftWeeks(weeks: Set<String>, days: Long): Set<String> =
        weeks.mapNotNull { week -> parse(week)?.plusDays(days)?.let { mondayOf(it.plusDays(3L).toString()) } }.toSet()

    private fun parse(day: String): LocalDate? = runCatching { LocalDate.parse(day) }.getOrNull()
}
