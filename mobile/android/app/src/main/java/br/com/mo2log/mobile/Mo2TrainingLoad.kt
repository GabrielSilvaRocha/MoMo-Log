package br.com.mo2log.mobile

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.floor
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

    /** Series que um exercicio do plano tem, no minimo. So os dias reduzidos ficam abaixo disso. */
    const val PlanMinimumSets = 3

    private const val RaceWeekDays = 6L
    private const val MinimumSets = 2
    private const val SameLoad = 0.001
    private const val LightDrop = 0.9
    private const val SmallDrop = 0.95
    private const val MostWeeksApart = 4L
    private const val ReturnTolerance = 1.15
    private const val ReturnGrowth = 1.10
    private val titleDistance = Regex("(\\d+(?:[.,]\\d+)?) km")
    private val minutes = Regex("\\d\\s*min", RegexOption.IGNORE_CASE)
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

    /** "2 x 8-10" vira "3 x 8-10". Alvos sem series ou em minutos ficam iguais. */
    fun planTarget(saved: String): String =
        if (minutes.containsMatchIn(saved)) saved
        else leadingSets.replace(saved) { match ->
            match.groupValues[1] + match.groupValues[2].toInt().coerceAtLeast(PlanMinimumSets)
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
        if (planned.isAnyRace) return planned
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

    /**
     * Distancia segura para a proxima corrida quando faltaram treinos: ate 10% acima da maior dos ultimos 30 dias, e
     * nunca menos que metade do plano. Uma semana normal do plano passa um pouco disso e fica como esta.
     * @param longestKm zero quando nao houve corrida no periodo
     */
    fun returnDistance(plannedKm: Double, longestKm: Double): Double {
        if (plannedKm <= longestKm * ReturnTolerance) return plannedKm
        val limit = floor(longestKm * ReturnGrowth * 10.0 + SameLoad) / 10.0
        return limit.coerceAtLeast(plannedKm / 2.0).coerceAtMost(plannedKm)
    }

    /** Encurta as etapas por igual e acerta a distancia que o titulo mostra. */
    fun shorten(planned: RunningWorkout, share: Double): RunningWorkout {
        if (planned.isAnyRace || share >= 1.0 || share <= 0.0) return planned
        val stages = planned.stages.map { it.copy(distanceKm = ((it.distanceKm * share * 100.0).roundToInt() / 100.0).coerceAtLeast(0.05)) }
        val before = planned.stages.sumOf { it.distanceKm }
        val title = titleDistance.replace(planned.title) { match ->
            val shown = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (shown == null || abs(shown - before) > 0.05) match.value
            else Mo2RaceForecastRules.distanceLabel(stages.sumOf { it.distanceKm })
        }
        return planned.copy(title = title, stages = stages)
    }

    /**
     * Semanas que combinam com um treino de forca mais leve: aquelas em que a corrida ja cai mais de 10%. Quando duas
     * ficam longe demais, entra a semana do meio com a maior queda.
     * @param kilometers quilometros de corrida de cada semana, pela segunda-feira
     * @param raceDay a semana da prova ja e leve por conta propria
     */
    fun suggestLightWeeks(kilometers: Map<String, Double>, raceDay: String?, today: String): List<String> {
        val race = raceDay?.let(::parse) ?: return emptyList()
        val current = mondayOf(today) ?: return emptyList()
        val raceMonday = mondayOf(race.toString()) ?: return emptyList()
        fun change(week: String): Double? {
            val before = parse(week)?.minusDays(7L)?.let { kilometers[it.toString()] }?.takeIf { it > 0.0 } ?: return null
            return kilometers.getValue(week) / before
        }
        // A semana atual ja comecou e as que vem depois da prova nao contam.
        val changes = kilometers.keys.filter { it > current && it < raceMonday }
            .mapNotNull { week -> change(week)?.let { week to it } }.toMap()
        val light = changes.filterValues { it < LightDrop }.keys.sorted()
        val between = light.zipWithNext().mapNotNull { (first, second) ->
            if (weeksBetween(first, second) <= MostWeeksApart) return@mapNotNull null
            changes.filter { (week, value) ->
                value < SmallDrop && weeksBetween(first, week) >= 2L && weeksBetween(week, second) >= 2L
            }.minByOrNull { it.value }?.key
        }
        return (light + between).sorted()
    }

    private fun weeksBetween(from: String, to: String): Long = ChronoUnit.WEEKS.between(parse(from), parse(to))

    fun mondayOf(day: String): String? =
        parse(day)?.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))?.toString()

    /** Quando a prova muda de data, as semanas marcadas acompanham o ciclo. */
    fun shiftWeeks(weeks: Set<String>, days: Long): Set<String> =
        weeks.mapNotNull { week -> parse(week)?.plusDays(days)?.let { mondayOf(it.plusDays(3L).toString()) } }.toSet()

    private fun parse(day: String): LocalDate? = runCatching { LocalDate.parse(day) }.getOrNull()
}
