package br.com.mo2log.mobile

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.floor

/** Uma prova de preparo dentro do plano e os treinos que sairam por causa dela, para poder voltar atras. */
data class Mo2TuneUp(
    val race: Mo2CycleRace,
    val runId: String,
    val replaced: List<RunningWorkout>,
    /** Treinos que so existem por causa dela, como um longao mudado de dia. */
    val addedIds: List<String>,
)

/**
 * Encaixa uma prova de preparo em um plano pronto, mexendo so nos dias em volta:
 * 1. ela substitui o treino forte da semana;
 * 2. a vespera e os dias seguintes ficam sem corrida;
 * 3. treino forte a menos de tres dias vira corrida leve, e longao em dia de descanso anda ate tres dias, para nao
 *    encostar no seguinte; sem dia assim, ele sai;
 * 4. a menos de uma semana da prova principal, e corrida em ritmo leve;
 * 5. se um longao saiu, os seguintes encurtam para o aumento continuar seguro.
 */
object Mo2TuneUps {
    private const val LongRaceKm = 15.0
    private const val NearDays = 2L
    private const val MostLongMove = 3L
    private const val MostWeekGrowth = 1.3
    private const val WeeksAfter = 3L
    private const val LeastEasyKm = 3.0
    private const val MostEasyKm = 6.0
    private const val DefaultEasySpeed = 8.0

    /** Falso perto de uma prova principal, quando a de preparo precisa ser leve. */
    fun isRaced(race: Mo2CycleRace, mainDays: List<String>): Boolean = mainDays.all {
        abs(ChronoUnit.DAYS.between(LocalDate.parse(it), LocalDate.parse(race.day))) >= Mo2SeasonPlanner.MainGapDays
    }

    /** Corrida no limite, ao contrario da feita em ritmo leve. */
    fun isRacedRun(run: RunningWorkout): Boolean = run.isTuneUp && run.stages.size > 1

    fun addAll(
        plan: List<RunningWorkout>, races: List<Mo2CycleRace>, mainDays: List<String>, idPrefix: String,
        dayOf: (RunningWorkout) -> String, fixed: Set<String> = emptySet(),
    ): Pair<List<RunningWorkout>, List<Mo2TuneUp>> {
        var runs = plan
        val added = mutableSetOf<String>()
        val tuneUps = races.sortedBy { it.day }.map { race ->
            // O que entrou agora ja tem a data certa; o resto pode ter sido mudado de dia.
            val day = { run: RunningWorkout -> if (run.id in added) run.scheduledDate else dayOf(run) }
            val (next, tuneUp) = add(runs, race, mainDays, idPrefix, day, fixed)
            runs = next
            added += tuneUp.addedIds + tuneUp.runId
            tuneUp
        }
        return runs to tuneUps
    }

    /** Desfaz da ultima para a primeira. Treino que ficou no passado ou em um dia ocupado nao volta. */
    fun removeAll(
        plan: List<RunningWorkout>, tuneUps: List<Mo2TuneUp>, today: String, fixed: Set<String>, dayOf: (RunningWorkout) -> String,
    ): List<RunningWorkout> = tuneUps.asReversed().fold(plan) { runs, tuneUp ->
        val kept = runs.filterNot { it.id !in fixed && (it.id == tuneUp.runId || it.id in tuneUp.addedIds) }
        val busy = kept.mapTo(HashSet(), dayOf)
        kept + tuneUp.replaced.filter { run -> dayOf(run).let { it >= today && it !in busy } && kept.none { it.id == run.id } }
    }.sortedBy(dayOf)

    private fun add(
        plan: List<RunningWorkout>, race: Mo2CycleRace, mainDays: List<String>, idPrefix: String,
        dayOf: (RunningWorkout) -> String, fixed: Set<String>,
    ): Pair<List<RunningWorkout>, Mo2TuneUp> {
        val raceDay = LocalDate.parse(race.day)
        val raceWeek = monday(raceDay)
        val raced = isRaced(race, mainDays)
        val rest = if (raced) Mo2CyclePlanner.restDaysAfter(race.distanceKm) else 1L
        val easySpeed = easySpeed(plan)
        val replaced = mutableListOf<RunningWorkout>()
        val added = mutableListOf<RunningWorkout>()

        fun date(run: RunningWorkout) = LocalDate.parse(dayOf(run))
        fun away(date: LocalDate) = ChronoUnit.DAYS.between(raceDay, date)
        fun isFree(run: RunningWorkout) = !run.isRace && !run.isTuneUp && run.id !in fixed
        fun dropped(run: RunningWorkout) = away(date(run)) in -1L..rest

        for (week in listOf(raceWeek.minusWeeks(1L), raceWeek, raceWeek.plusWeeks(1L))) {
            val runs = plan.filter { monday(date(it)) == week }.sortedBy(dayOf)
            val kinds = Mo2WeekArranger.kinds(runs.map(Mo2RunIntervals::split))
            val kindOf = runs.indices.associate { runs[it].id to kinds[it] }
            var strandedLong: RunningWorkout? = null
            for (run in runs.filter(::isFree)) {
                val distance = away(date(run))
                val kind = kindOf.getValue(run.id)
                if (dropped(run)) {
                    replaced += run
                    if (kind == Mo2RunKind.Long && week != raceWeek) strandedLong = run
                } else if (week == raceWeek && kind == Mo2RunKind.Hard) {
                    replaced += run
                } else if ((kind == Mo2RunKind.Hard && abs(distance) <= NearDays) ||
                    (week == raceWeek && kind == Mo2RunKind.Long && race.distanceKm >= LongRaceKm)) {
                    replaced += run
                    added += easier(run, easySpeed)
                }
            }
            strandedLong?.let { long ->
                val seat = runs.filter { run ->
                    val day = date(run)
                    isFree(run) && run !in replaced && (away(day) >= rest + NearDays || away(day) <= -NearDays - 1L) &&
                        abs(ChronoUnit.DAYS.between(date(long), day)) <= MostLongMove &&
                        mainDays.none { abs(ChronoUnit.DAYS.between(LocalDate.parse(it), day)) < Mo2SeasonPlanner.MainGapDays }
                }.maxByOrNull { abs(away(date(it))) }
                if (seat != null) {
                    replaced += seat
                    val day = date(seat)
                    added += long.copy(id = long.id + "-dia", scheduledDate = day.toString(), dayIndex = day.dayOfWeek.value, dayName = seat.dayName)
                    // Prova e longao ja bastam para estes dias, e o dia livre serve para pernas.
                    replaced += runs.filter { isFree(it) && it !in replaced && kindOf[it.id] == Mo2RunKind.Hard }
                }
            }
        }

        val own = tuneUpRun(race, raced, easySpeed, "$idPrefix-preparo-${race.day}", weekOf(plan, raceWeek, dayOf), plan.firstOrNull()?.cycleId.orEmpty())
        val out = replaced.mapTo(HashSet()) { it.id }
        val dates = (added + own).associate { it.id to it.scheduledDate }
        val runs = (plan.filterNot { it.id in out } + added + own).sortedBy { dates[it.id] ?: dayOf(it) }
        val dayAfter = { run: RunningWorkout -> dates[run.id] ?: dayOf(run) }
        val longs = safeGrowth(plan, runs, race.day, dayOf, dayAfter, ::isFree)
        val shorter = longs + safeWeeks(
            plan, runs.map { run -> (longs[run.id] ?: run).copy(id = run.id, scheduledDate = dayAfter(run)) }, raceWeek, dayOf,
        ) { isFree(it) && it.id !in longs }
        val final = runs.map { run -> shorter[run.id] ?: run }
        // Um longao que ja tinha entrado por causa desta prova e so encurtou: o que volta e o original.
        val shortened = runs.filter { it.id in shorter && it.id !in dates }
        return final to Mo2TuneUp(race, own.id, replaced + shortened, added.map { shorter[it.id]?.id ?: it.id } + shortened.map { shorter.getValue(it.id).id })
    }

    /** Corridas depois da prova que passariam do aumento seguro so porque um longao saiu, ja encurtadas, pelo id antigo. */
    private fun safeGrowth(
        before: List<RunningWorkout>, after: List<RunningWorkout>, raceDay: String,
        dayBefore: (RunningWorkout) -> String, dayAfter: (RunningWorkout) -> String, isFree: (RunningWorkout) -> Boolean,
    ): Map<String, RunningWorkout> {
        fun km(run: RunningWorkout) = run.stages.sumOf { it.distanceKm }
        /** Quilometros seguros para cada corrida, pelas dos 30 dias anteriores a ela. */
        fun limit(done: List<Pair<LocalDate, Double>>, day: LocalDate): Double? =
            done.filter { it.first.isBefore(day) && ChronoUnit.DAYS.between(it.first, day) <= 30L }.maxOfOrNull { it.second }?.let(Mo2CyclePlanner::nextLong)
        val old = before.map { LocalDate.parse(dayBefore(it)) to km(it) }
        val done = mutableListOf<Pair<LocalDate, Double>>()
        val result = mutableMapOf<String, RunningWorkout>()
        for (run in after) {
            val day = LocalDate.parse(dayAfter(run))
            var kilometers = km(run)
            val safe = limit(done, day)
            val wasSafe = limit(old, day)?.let { kilometers <= it + 0.01 } ?: true
            if (dayAfter(run) > raceDay && isFree(run) && safe != null && wasSafe && kilometers > safe + 0.01) {
                val shorter = Mo2TrainingLoad.shorten(run, safe / kilometers)
                result[run.id] = shorter.copy(id = run.id + "-curto", scheduledDate = day.toString(), dayIndex = day.dayOfWeek.value)
                kilometers = km(shorter)
            }
            done += day to kilometers
        }
        return result
    }

    /**
     * Semanas depois da prova que saltariam demais porque os dias em volta dela ficaram mais leves: as corridas leves
     * encurtam. Uma semana normal do plano fica como esta.
     */
    private fun safeWeeks(
        before: List<RunningWorkout>, after: List<RunningWorkout>, raceWeek: LocalDate, dayBefore: (RunningWorkout) -> String, isFree: (RunningWorkout) -> Boolean,
    ): Map<String, RunningWorkout> {
        fun km(runs: List<RunningWorkout>) = runs.sumOf { run -> run.stages.sumOf { it.distanceKm } }
        fun weeks(runs: List<Pair<RunningWorkout, String>>) = runs.groupBy { monday(LocalDate.parse(it.second)) }.mapValues { week -> week.value.map { it.first } }
        val old = weeks(before.map { it to dayBefore(it) }).mapValues { km(it.value) }
        val new = weeks(after.map { it to it.scheduledDate }).toMutableMap()
        fun limit(kilometers: (LocalDate) -> Double?, week: LocalDate): Double? {
            val recent = listOfNotNull(kilometers(week.minusWeeks(1L)), kilometers(week.minusWeeks(2L)))
            return if (recent.size < 2) null else recent.average() * MostWeekGrowth
        }
        val result = mutableMapOf<String, RunningWorkout>()
        for (week in (1L..WeeksAfter).map(raceWeek::plusWeeks)) {
            val runs = new[week] ?: continue
            val most = limit({ day -> new[day]?.let(::km) }, week) ?: continue
            // O plano ja podia ter um salto igual sem a prova; ai ele nao e culpa dela.
            val planned = old[week] ?: 0.0
            val allowed = maxOf(most, limit({ day -> old[day] }, week)?.takeIf { planned > it }?.let { most * planned / it } ?: 0.0)
            val extra = km(runs) - allowed
            if (extra <= 0.5 || runs.any { it.isRace }) continue
            val kinds = Mo2WeekArranger.kinds(runs.map(Mo2RunIntervals::split))
            val changed = mutableMapOf<String, RunningWorkout>()
            val easy = runs.indices.filter { kinds[it] == Mo2RunKind.Easy && isFree(runs[it]) && runs[it].stages.size == 1 }.map { runs[it] }
            val spare = easy.sumOf { (km(listOf(it)) - LeastEasyKm).coerceAtLeast(0.0) }
            if (spare > 0.0) easy.forEach { run ->
                val own = km(listOf(run))
                val cut = (own - LeastEasyKm).coerceAtLeast(0.0) * minOf(1.0, extra / spare)
                val target = floor((own - cut) * 2.0 + 0.000001) / 2.0
                if (target < own - 0.01) changed[run.id] = Mo2TrainingLoad.shorten(run, target.coerceAtLeast(LeastEasyKm) / own)
            }
            new[week] = runs.map { changed[it.id] ?: it }
            changed.forEach { (id, run) -> result[id] = run.copy(id = "$id-curto", dayIndex = LocalDate.parse(run.scheduledDate).dayOfWeek.value) }
        }
        return result
    }

    private fun easier(run: RunningWorkout, speed: Double): RunningWorkout {
        val km = run.stages.sumOf { it.distanceKm }.coerceAtMost(MostEasyKm)
        return run.copy(
            id = run.id + "-leve", title = "Corrida leve", focus = "Chegar descansado na prova de preparo",
            description = "Ficou leve por causa da prova de preparo.",
            stages = listOf(RunningStage("Leve", km, speed, "Esforço 3 a 4 de 10.")),
        )
    }

    private fun tuneUpRun(race: Mo2CycleRace, raced: Boolean, easySpeed: Double, id: String, week: Int, cycleId: String): RunningWorkout {
        val day = LocalDate.parse(race.day).dayOfWeek.value
        return RunningWorkout(
            id, week, Mo2CyclePlanner.dayNames[day - 1], day,
            "Prova de preparo de " + Mo2RaceForecastRules.distanceLabel(race.distanceKm),
            if (raced) "Testar o ritmo" else "Rodar leve",
            listOf(race.name.takeIf(String::isNotBlank)?.let { "$it." }, if (raced) "Entra no lugar do treino forte da semana."
            else "Corra leve: a prova principal está a menos de uma semana.").filterNotNull().joinToString(" "),
            if (raced) Mo2CyclePlanner.raceStages(race.distanceKm, race.targetSeconds)
            else listOf(RunningStage("Leve", race.distanceKm, easySpeed, "Esforço 3 a 4 de 10, sem olhar o relógio.")),
            race.day, cycleId, isTuneUp = true,
        )
    }

    /** O ritmo leve do proprio plano: o do meio entre as corridas de uma etapa so. */
    private fun easySpeed(plan: List<RunningWorkout>): Double =
        plan.filterNot { it.isRace || it.isTuneUp }.map(Mo2RunIntervals::split).mapNotNull { it.stages.singleOrNull()?.speedKmh }.sorted()
            .let { it.getOrNull(it.size / 2) } ?: DefaultEasySpeed

    private fun weekOf(plan: List<RunningWorkout>, week: LocalDate, dayOf: (RunningWorkout) -> String): Int {
        val near = plan.minByOrNull { abs(ChronoUnit.WEEKS.between(week, monday(LocalDate.parse(dayOf(it))))) } ?: return 1
        return (near.week - ChronoUnit.WEEKS.between(week, monday(LocalDate.parse(dayOf(near)))).toInt()).coerceAtLeast(1)
    }

    private fun monday(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
