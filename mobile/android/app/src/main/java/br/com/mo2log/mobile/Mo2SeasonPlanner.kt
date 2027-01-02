package br.com.mo2log.mobile

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Uma prova do ciclo. A de preparo ([main] falso) entra no lugar do treino forte da semana. */
data class Mo2CycleRace(
    val day: String,
    val distanceKm: Double,
    val targetSeconds: Long,
    val name: String = "",
    val main: Boolean = true,
) {
    val label: String get() = name.ifBlank { "Prova de " + Mo2RaceForecastRules.distanceLabel(distanceKm) }
}

/** Preparacao de uma prova principal, com as provas de preparo dela. */
data class Mo2SeasonPart(val race: Mo2CycleRace, val plan: Mo2CyclePlan, val tuneUps: List<Mo2TuneUp>)

enum class Mo2SeasonIssue {
    NoMain, SameDay, FirstTooSoon, TooFar, TuneUpTooSoon,
    /** Duas principais em menos de uma semana: uma delas precisa ser leve. */
    MainsTooClose,
    /** A de preparo cai entre uma prova principal e o comeco da preparacao seguinte. */
    TuneUpAfterMain,
    /** Depois da ultima principal nao ha ciclo para uma prova de preparo. */
    TuneUpLast,
}

/** O que impede montar o ciclo, com a prova que causa e a outra envolvida. */
data class Mo2SeasonProblem(val issue: Mo2SeasonIssue, val race: Mo2CycleRace? = null, val other: Mo2CycleRace? = null)

/** Ciclo com varias provas: uma preparacao por prova principal, cada uma partindo do que a anterior deixou. */
object Mo2SeasonPlanner {
    const val MostRaces = 8
    const val MainGapDays = 7L

    fun problem(races: List<Mo2CycleRace>, startDay: String): Mo2SeasonProblem? {
        val sorted = races.sortedBy { it.day }
        val start = LocalDate.parse(startDay)
        sorted.zipWithNext().firstOrNull { (first, second) -> first.day == second.day }
            ?.let { (first, second) -> return Mo2SeasonProblem(Mo2SeasonIssue.SameDay, second, first) }
        val mains = sorted.filter { it.main }
        val firstMain = mains.firstOrNull() ?: return Mo2SeasonProblem(Mo2SeasonIssue.NoMain)
        if (between(start, date(firstMain)) < Mo2CyclePlanner.MinimumDays) return Mo2SeasonProblem(Mo2SeasonIssue.FirstTooSoon, firstMain)
        sorted.firstOrNull { between(start, date(it)) > (Mo2PersonalPlanRules.MaxRunningPlanWeeks - 1) * 7L }
            ?.let { return Mo2SeasonProblem(Mo2SeasonIssue.TooFar, it) }
        mains.zipWithNext().firstOrNull { (first, second) -> between(date(first), date(second)) < MainGapDays }
            ?.let { (first, second) -> return Mo2SeasonProblem(Mo2SeasonIssue.MainsTooClose, second, first) }
        for (tuneUp in sorted.filterNot { it.main }) {
            if (between(start, date(tuneUp)) < 1L) return Mo2SeasonProblem(Mo2SeasonIssue.TuneUpTooSoon, tuneUp)
            if (tuneUp.day > mains.last().day) return Mo2SeasonProblem(Mo2SeasonIssue.TuneUpLast, tuneUp, mains.last())
            val before = mains.lastOrNull { it.day < tuneUp.day } ?: continue
            if (date(tuneUp).isBefore(startAfter(date(before)))) return Mo2SeasonProblem(Mo2SeasonIssue.TuneUpAfterMain, tuneUp, before)
        }
        return null
    }

    /**
     * @param base dias de corrida, ritmo e ponto de partida; a prova dele e trocada pelas de [races]
     * @param races sem nenhum problema apontado por [problem]
     */
    fun build(base: Mo2CycleRequest, races: List<Mo2CycleRace>, strength: List<Mo2StrengthSlot>): List<Mo2SeasonPart> {
        val sorted = races.sortedBy { it.day }
        val mains = sorted.filter { it.main }
        val parts = mutableListOf<Mo2SeasonPart>()
        mains.forEachIndexed { index, race ->
            val later = mains.getOrNull(index + 1)
            val last = parts.lastOrNull()
            val own = base.copy(
                raceDay = race.day, distanceKm = race.distanceKm, targetSeconds = race.targetSeconds,
                laterRaceDay = later?.day ?: base.laterRaceDay, laterRaceKm = later?.distanceKm ?: base.laterRaceKm,
            )
            val request = if (last == null) own else {
                val start = startAfter(date(last.race))
                val recent = last.plan.workouts.filter { !LocalDate.parse(it.scheduledDate).isBefore(start.minusDays(30L)) }
                own.copy(
                    id = base.id + "-p" + (index + 1),
                    startDay = start.toString(),
                    longestKm = recent.maxOf(::distance),
                    weeklyKm = recent.groupBy { Mo2TrainingLoad.mondayOf(it.scheduledDate) }.values.maxOf { week -> week.sumOf(::distance) },
                    previousRaceDay = last.race.day,
                    previousRaceKm = last.race.distanceKm,
                    // Ate la ja houve prova; o teste espera a semana leve.
                    testSoon = false,
                )
            }
            val from = last?.race?.day.orEmpty()
            val tuneUps = sorted.filter { !it.main && it.day > from && it.day < race.day }
            val plain = Mo2CyclePlanner.build(request, strength)
            val paces = Mo2CyclePlanner.Paces(request)
            val plan = if (!request.tests) plain
            else Mo2FiveKmTests.place(plain, tuneUps.map { it.day }, request.testSoon && last == null, paces.easy, paces.fiveKmRounded)
            parts += withTuneUps(race, plan, tuneUps)
        }
        return parts
    }

    private fun withTuneUps(race: Mo2CycleRace, plan: Mo2CyclePlan, races: List<Mo2CycleRace>): Mo2SeasonPart {
        if (races.isEmpty()) return Mo2SeasonPart(race, plan, emptyList())
        val request = plan.request
        val (runs, tuneUps) = Mo2TuneUps.addAll(
            plan.workouts, races, listOfNotNull(request.previousRaceDay, request.raceDay), request.id, RunningWorkout::scheduledDate,
        )
        val weeks = plan.weeks.mapIndexed { index, week ->
            val own = runs.filter { it.week == index + 1 }
            week.copy(distanceKm = own.sumOf(::distance), longKm = own.filterNot { it.isRace }.maxOfOrNull(::distance) ?: 0.0)
        }
        return Mo2SeasonPart(race, plan.copy(workouts = runs, weeks = weeks), tuneUps)
    }

    /** A preparacao seguinte comeca na segunda-feira depois da prova. */
    private fun startAfter(race: LocalDate): LocalDate = race.with(TemporalAdjusters.next(DayOfWeek.MONDAY))

    private fun date(race: Mo2CycleRace): LocalDate = LocalDate.parse(race.day)
    private fun between(first: LocalDate, second: LocalDate): Long = ChronoUnit.DAYS.between(first, second)
    private fun distance(run: RunningWorkout): Double = run.stages.sumOf { it.distanceKm }
}
