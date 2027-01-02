package br.com.mo2log.mobile

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** O que a pessoa informa para montar um ciclo. Dias de 1 (segunda) a 7 (domingo). */
data class Mo2CycleRequest(
    val id: String,
    val startDay: String,
    val raceDay: String,
    val distanceKm: Double,
    val targetSeconds: Long,
    val runDays: Set<Int>,
    val longDay: Int,
    /** Maior corrida dos ultimos 30 dias. */
    val longestKm: Double,
    val weeklyKm: Double,
    /** Tempo atual em 5 km; dele saem todos os ritmos. */
    val fiveKmSeconds: Long,
    val previousRaceDay: String? = null,
    val previousRaceKm: Double = 0.0,
    /** Prova principal seguinte. Quando e mais longa, a base ja cresce pensando nela. */
    val laterRaceDay: String? = null,
    val laterRaceKm: Double = 0.0,
    /** Testes de 5 km nas semanas leves. */
    val tests: Boolean = false,
    /** Sem resultado recente: o primeiro teste entra cedo. */
    val testSoon: Boolean = false,
    /** Dia em que os ritmos foram decididos. So um resultado depois dele pede ritmos novos. */
    val paceDay: String? = null,
)

enum class Mo2CyclePhase(val label: String) {
    Recovery("Recuperação"),
    Base("Base"),
    Build("Construção"),
    Specific("Específico"),
    Taper("Redução"),
    Race("Prova"),
}

data class Mo2CycleWeek(
    val monday: String,
    val phase: Mo2CyclePhase,
    val light: Boolean,
    val distanceKm: Double,
    val longKm: Double,
)

enum class Mo2CycleFit {
    /** O prazo comporta a preparacao inteira. */
    Enough,

    /** Prazo curto, mas a pessoa ja corre perto do que a prova pede. */
    Sharpen,

    /** Nao da para chegar ao longao da prova sem aumentar rapido demais. */
    Short,
}

data class Mo2CyclePlan(
    val request: Mo2CycleRequest,
    val workouts: List<RunningWorkout>,
    val weeks: List<Mo2CycleWeek>,
    val strengthDays: Map<String, Int>,
    val fit: Mo2CycleFit,
    val minimumWeeks: Int,
) {
    val longestKm: Double get() = weeks.maxOfOrNull { it.longKm } ?: 0.0
    val peakKm: Double get() = weeks.filter { it.phase != Mo2CyclePhase.Race }.maxOfOrNull { it.distanceKm } ?: 0.0
}

/** Monta um ciclo de corrida para uma prova de 5 a 42,2 km. Regras e fontes em docs/product/ciclos-de-corrida.md. */
object Mo2CyclePlanner {
    const val MarathonKm = 42.2
    const val HalfKm = 21.1
    val distances = 5.0..MarathonKm
    const val MinimumDays = 14L
    const val MinimumRunDays = 3
    const val MostRunDays = 6

    private const val LongGrowth = 1.10
    private const val MostLongGrowthKm = 2.0
    private const val WeekGrowth = 1.10
    private const val RecentWeeks = 4
    private const val LightEvery = 4
    private const val LightShare = 0.75
    private const val MinimumRunKm = 3.0

    /** O que cada distancia pede. As intermediarias ficam em proporcao. */
    private data class Profile(
        val distanceKm: Double, val longKm: Double, val weekKm: Double,
        val taperDays: Double, val recoveryWeeks: Double, val leastWeeks: Double,
    )

    private val profiles = listOf(
        Profile(5.0, 9.0, 30.0, 7.0, 1.0, 6.0),
        Profile(10.0, 13.0, 36.0, 10.0, 1.0, 8.0),
        Profile(13.0, 15.0, 38.0, 10.0, 1.0, 8.0),
        Profile(HalfKm, 19.0, 44.0, 14.0, 2.0, 10.0),
        Profile(MarathonKm, 30.0, 58.0, 21.0, 3.0, 16.0),
    )

    private fun profile(distanceKm: Double): Profile {
        val km = distanceKm.coerceIn(distances)
        val above = profiles.first { it.distanceKm >= km }
        val below = profiles.last { it.distanceKm <= km }
        if (above == below) return above
        val share = (km - below.distanceKm) / (above.distanceKm - below.distanceKm)
        fun mix(value: (Profile) -> Double) = value(below) + share * (value(above) - value(below))
        return Profile(km, mix { it.longKm }, mix { it.weekKm }, mix { it.taperDays }, mix { it.recoveryWeeks }, mix { it.leastWeeks })
    }

    fun recoveryWeeks(distanceKm: Double): Int = ceil(profile(distanceKm).recoveryWeeks - 0.01).toInt()

    /** Semanas para chegar ao longao da prova sem passar do aumento seguro, mais a reducao final. */
    fun minimumWeeks(distanceKm: Double, longestKm: Double): Int {
        val profile = profile(distanceKm)
        val longs = MutableList(RecentWeeks) { longestKm.coerceAtLeast(MinimumRunKm) }
        var weeks = 0
        while (longs.takeLast(RecentWeeks).max() < profile.longKm - 0.01 && weeks < 100) {
            weeks += 1
            longs += if (weeks % LightEvery == 0) half(longs.last() * LightShare) else minOf(profile.longKm, nextLong(longs))
        }
        return maxOf(weeks + ceil(profile.taperDays / 7.0).toInt(), ceil(profile.leastWeeks - 0.01).toInt())
    }

    fun predictedSeconds(fiveKmSeconds: Long, distanceKm: Double): Long =
        Mo2RaceForecastRules.equivalentSeconds(fiveKmSeconds, 5.0, distanceKm)

    /** Um ritmo leve de treino fica perto de 80% da velocidade de 5 km. */
    fun fiveKmSecondsFromEasySpeed(speedKmh: Double): Long = (5.0 / (speedKmh / EasyShare) * 3600.0).roundToLong()

    fun build(request: Mo2CycleRequest, strength: List<Mo2StrengthSlot>): Mo2CyclePlan {
        val race = LocalDate.parse(request.raceDay)
        val start = LocalDate.parse(request.startDay)
        val profile = profile(request.distanceKm)
        val template = weekTemplate(request, strength)
        val paces = Paces(request)
        val monday = start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val lastMonday = race.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val count = (ChronoUnit.WEEKS.between(monday, lastMonday) + 1L).toInt()

        val targets = weekTargets(request, profile, monday, count, race)
        val quality = QualitySessions(request.distanceKm, paces)
        val workouts = mutableListOf<RunningWorkout>()
        val weeks = targets.mapIndexed { index, target ->
            val runs = weekRuns(request, target, template, quality, paces, start, race).map { (day, run) ->
                run.copy(
                    id = "${request.id}-w${index + 1}-$day",
                    week = index + 1,
                    dayName = dayNames[day - 1],
                    dayIndex = day,
                    scheduledDate = target.monday.plusDays(day - 1L).toString(),
                    cycleId = request.id,
                )
            }
            workouts += runs
            val training = runs.filterNot { it.isRace }
            Mo2CycleWeek(
                target.monday.toString(), target.phase, target.light,
                hundredths(runs.sumOf(::distance)), training.maxOfOrNull(::distance) ?: 0.0,
            )
        }
        val needed = minimumWeeks(request.distanceKm, request.longestKm) + targets.count { it.phase == Mo2CyclePhase.Recovery }
        val fit = when {
            count >= needed -> Mo2CycleFit.Enough
            maxOf(request.longestKm, targets.maxOf { it.longKm }) >= profile.longKm * 0.9 -> Mo2CycleFit.Sharpen
            else -> Mo2CycleFit.Short
        }
        return Mo2CyclePlan(request, workouts, weeks, template.strengthDays, fit, needed)
    }

    /** Que tipo de corrida cai em cada dia, e os dias da musculacao em volta delas. */
    private data class Template(val kinds: Map<Int, Mo2RunKind>, val strengthDays: Map<String, Int>)

    /** O segundo treino forte so entra com cinco dias ou mais, e longe de outro forte, do longao e da musculacao. */
    private fun weekTemplate(request: Mo2CycleRequest, strength: List<Mo2StrengthSlot>): Template {
        val single = template(request, strength, 1)
        if (request.runDays.size < 5) return single
        val double = template(request, strength, 2)
        val hard = double.kinds.filterValues { it == Mo2RunKind.Hard }.keys
        val demanding = double.kinds.filterValues { it != Mo2RunKind.Easy }.keys
        val fits = demanding.all { first -> demanding.all { first == it || circular(first, it) > 1 } } &&
            hard.none { it in double.strengthDays.values } && double.strengthDays.size == single.strengthDays.size
        return if (fits) double else single
    }

    private fun template(request: Mo2CycleRequest, strength: List<Mo2StrengthSlot>, hardCount: Int): Template {
        val days = request.runDays.sorted()
        val others = days.filter { it != request.longDay }
        // O treino forte comeca o mais longe possivel do longao; o arranjo ajusta pela musculacao.
        val hardDays = others.sortedByDescending { day -> circular(day, request.longDay) * 10 + day }.take(hardCount)
        val slots = days.map { day ->
            Mo2RunSlot("run-$day", day, when (day) {
                request.longDay -> Mo2RunKind.Long
                in hardDays -> Mo2RunKind.Hard
                else -> Mo2RunKind.Easy
            })
        }
        val nextMonday = slots.firstOrNull { it.day == 1 }?.kind
        val week = Mo2WeekArranger.arrange(slots, strength, moveRuns = true, nextMonday = nextMonday)
        return Template(slots.associate { week.runs.getValue(it.id) to it.kind }, week.strength)
    }

    private fun circular(first: Int, second: Int): Int = Math.floorMod(first - second, 7).let { minOf(it, 7 - it) }

    private data class Target(
        val monday: LocalDate, val phase: Mo2CyclePhase, val light: Boolean, val longKm: Double, val weekKm: Double,
    )

    private fun weekTargets(request: Mo2CycleRequest, profile: Profile, first: LocalDate, count: Int, race: LocalDate): List<Target> {
        val longs = MutableList(RecentWeeks) { request.longestKm.coerceAtLeast(MinimumRunKm) }
        val volumes = MutableList(RecentWeeks) { request.weeklyKm.coerceAtMost(profile.weekKm * 1.3).coerceAtLeast(request.longestKm.coerceAtLeast(MinimumRunKm)) }
        val recovery = recoveryLeft(request, first)
        val longShare = if (request.distanceKm > 30.0) 0.56 else 0.46
        val later = request.laterRaceDay?.takeIf { request.laterRaceKm > request.distanceKm }?.let(LocalDate::parse)
        val laterProfile = profile(request.laterRaceKm)
        val result = mutableListOf<Target>()
        for (index in 0 until count) {
            val monday = first.plusWeeks(index.toLong())
            val daysLeft = ChronoUnit.DAYS.between(monday.plusDays(6L), race)
            val recentLong = longs.takeLast(RecentWeeks).max()
            val recentWeek = volumes.takeLast(RecentWeeks).max()
            // Semanas de treino ate a reducao: 1 e a ultima antes dela.
            val left = ceil((daysLeft - profile.taperDays + 1.0) / 7.0).toInt()
            val target = when {
                index == count - 1 -> Target(monday, Mo2CyclePhase.Race, false, 0.0, recentWeek * 0.35)
                index < recovery -> {
                    val step = (recovery - index).coerceAtMost(3)
                    val share = if (recovery == 1) 0.6 else listOf(0.75, 0.6, 0.4)[step - 1]
                    // Uma prova longa enche a semana dela; a recuperacao segue o que a proxima prova pede.
                    val volume = minOf(recentWeek, profile.weekKm)
                    val long = half(minOf(profile.longKm, 10.0, recentLong) * listOf(1.0, 0.8, 0.6)[step - 1] * if (recovery == 1) 0.7 else 1.0)
                    Target(monday, Mo2CyclePhase.Recovery, false, long, volume * share)
                }
                daysLeft < profile.taperDays -> {
                    val share = when (ceil(daysLeft / 7.0).toInt().coerceAtLeast(1)) { 1 -> 0.6; 2 -> 0.75; else -> 0.85 }
                    Target(monday, Mo2CyclePhase.Taper, false, half(recentLong * share * 0.9), recentWeek * share)
                }
                else -> {
                    val phase = when {
                        left <= 4 -> Mo2CyclePhase.Specific
                        left <= 9 -> Mo2CyclePhase.Build
                        else -> Mo2CyclePhase.Base
                    }
                    val afterRest = result.lastOrNull()?.phase == Mo2CyclePhase.Recovery
                    if (left % LightEvery == 0 && index > recovery) {
                        Target(monday, phase, true, half(longs.last() * LightShare), volumes.last() * LightShare)
                    } else {
                        // Longe da prova o longao espera, para o pico chegar na hora certa.
                        val ramp = maxOf(0.6, 1.0 - 0.045 * (left - 1))
                        val laterLeft = later?.let { ceil((ChronoUnit.DAYS.between(monday.plusDays(6L), it) - laterProfile.taperDays + 1.0) / 7.0).toInt() }
                        val laterLong = if (laterLeft == null) 0.0 else laterProfile.longKm * maxOf(0.5, 1.0 - 0.045 * (laterLeft - 1))
                        val laterWeek = if (laterLeft == null) 0.0 else laterProfile.weekKm * maxOf(0.6, 1.0 - 0.035 * (laterLeft - 1))
                        val goal = maxOf(profile.longKm * ramp, minOf(profile.longKm, 12.0), laterLong)
                        var long = half(minOf(goal, nextLong(longs)))
                        var week = minOf(maxOf(profile.weekKm * maxOf(0.7, 1.0 - 0.035 * (left - 1)), laterWeek), recentWeek * WeekGrowth)
                        if (afterRest) {
                            long = minOf(long, maxOf(12.0, half(longs.last() * 1.6)))
                            week = minOf(week, volumes.last() * 1.3)
                        }
                        Target(monday, phase, false, long, week)
                    }
                }
            }
            val volume = if (target.phase == Mo2CyclePhase.Race) target.weekKm else maxOf(
                target.weekKm, minOf(target.longKm / longShare, maxOf(recentWeek * 1.15, target.longKm + 2 * MinimumRunKm)),
            )
            // Um longao que cai antes do inicio do ciclo nao e corrido, entao nao serve de base para o proximo.
            val longRun = !monday.plusDays(request.longDay - 1L).isBefore(LocalDate.parse(request.startDay))
            longs += if (longRun) target.longKm else longs.last()
            volumes += volume
            result += target.copy(weekKm = volume)
        }
        return result
    }

    private fun recoveryLeft(request: Mo2CycleRequest, first: LocalDate): Int {
        val previous = request.previousRaceDay?.let(LocalDate::parse) ?: return 0
        val since = ChronoUnit.DAYS.between(previous, first)
        if (request.previousRaceKm <= 0.0 || since < 0L) return 0
        return (recoveryWeeks(request.previousRaceKm) - (since / 7L).toInt()).coerceAtLeast(0)
    }

    private fun nextLong(longs: List<Double>): Double {
        return nextLong(longs.takeLast(RecentWeeks).max())
    }

    /** Maior corrida segura depois de ja ter corrido [recentKm]. */
    fun nextLong(recentKm: Double): Double = half(minOf(recentKm * LongGrowth, recentKm + MostLongGrowthKm))

    private fun weekRuns(
        request: Mo2CycleRequest,
        week: Target,
        template: Template,
        quality: QualitySessions,
        paces: Paces,
        start: LocalDate,
        race: LocalDate,
    ): List<Pair<Int, RunningWorkout>> {
        // Semana ja comecada: os dias que sobram levam so a parte deles.
        val ahead = template.kinds.keys.count { !week.monday.plusDays(it - 1L).isBefore(start) }
        val target = week.copy(weekKm = week.weekKm * ahead / template.kinds.size)
        val rested = request.previousRaceDay?.let(LocalDate::parse)?.plusDays(restDaysAfter(request.previousRaceKm))
        val days = template.kinds.keys.sorted().filter { day ->
            val date = target.monday.plusDays(day - 1L)
            !date.isBefore(start) && date.isBefore(race.minusDays(1L)) && (rested == null || date.isAfter(rested))
        }
        val result = mutableListOf<Pair<Int, RunningWorkout>>()
        var hardIndex = 0
        var used = 0.0
        val easyDays = mutableListOf<Int>()
        for (day in days) {
            val toRace = ChronoUnit.DAYS.between(target.monday.plusDays(day - 1L), race)
            val kind = template.kinds.getValue(day)
            val easyOnly = target.phase == Mo2CyclePhase.Recovery || toRace <= 3L ||
                ChronoUnit.DAYS.between(start, target.monday.plusDays(day - 1L)) < 2L
            when {
                kind == Mo2RunKind.Long && toRace > 6L && target.longKm >= MinimumRunKm -> {
                    val run = longRun(target, paces, request.distanceKm)
                    used += distance(run)
                    result += day to run
                }
                kind == Mo2RunKind.Hard && !easyOnly -> {
                    val session = quality.next(target, second = hardIndex > 0)
                    hardIndex += 1
                    if (session == null) easyDays += day
                    else {
                        used += distance(session)
                        result += day to session
                    }
                }
                else -> easyDays += day
            }
        }
        // Quem corre pouco por semana comeca com menos dias, em vez de somar corridas curtas demais.
        val busy = result.map { it.first }
        val fitting = floor((target.weekKm - used) / MinimumRunKm + 0.2).toInt().coerceAtLeast(if (busy.size < 2) 2 - busy.size else 0)
        while (easyDays.size > fitting) {
            easyDays.remove(easyDays.minBy { day -> busy.minOfOrNull { circular(day, it) } ?: day })
        }
        if (easyDays.isNotEmpty()) {
            val raceWeek = target.phase == Mo2CyclePhase.Race
            val most = when {
                raceWeek -> 6.0
                target.longKm > 0.0 -> maxOf(MinimumRunKm, target.longKm * 0.75)
                else -> 8.0
            }
            val each = half((target.weekKm - used) / easyDays.size).coerceIn(MinimumRunKm, most.coerceAtMost(14.0))
            easyDays.forEachIndexed { index, day ->
                val last = raceWeek && index == easyDays.lastIndex
                result += day to if (last) shakeout(paces) else easyRun(each, paces, target.phase)
            }
        }
        if (target.phase == Mo2CyclePhase.Race) result += race.dayOfWeek.value to raceRun(request)
        return result.sortedBy { it.first }
    }

    /** Dias sem correr logo depois da prova anterior. */
    fun restDaysAfter(distanceKm: Double): Long = when {
        distanceKm > 30.0 -> 6L
        distanceKm > 16.0 -> 3L
        else -> 1L
    }

    private const val EasyShare = 0.80

    /** Velocidades em km/h, todas a partir do tempo atual em 5 km. */
    class Paces(request: Mo2CycleRequest) {
        val fiveKm = 5.0 / (request.fiveKmSeconds / 3600.0)
        val fiveKmRounded = tenths(fiveKm)
        val easy = tenths(fiveKm * EasyShare)
        val long = tenths(fiveKm * 0.78)
        val threshold = tenths(fiveKm * 0.93)
        val interval = tenths(fiveKm * 1.0)
        val short = tenths(fiveKm * 1.04)
        val jog = tenths(fiveKm * 0.76)

        /** Ritmo da meta; o previsto quando a meta pede mais do que a forma atual mostra. */
        val race = tenths(request.distanceKm / (maxOf(request.targetSeconds, predictedSeconds(request.fiveKmSeconds, request.distanceKm)) / 3600.0))
    }

    /**
     * Troca os ritmos de uma corrida do ciclo, sem mexer em distancias nem etapas. Cada etapa vai do ritmo antigo para o
     * mesmo tipo de ritmo novo; uma velocidade digitada pela pessoa muda na mesma proporcao.
     */
    fun repace(run: RunningWorkout, from: Paces, to: Paces): RunningWorkout {
        if (run.isAnyRace) return run
        val known = listOf(
            from.easy to to.easy, from.long to to.long, from.jog to to.jog, from.threshold to to.threshold,
            from.interval to to.interval, from.short to to.short,
        )
        return run.copy(stages = run.stages.map { stage ->
            val racePace = stage.title == Mo2RacePaceLongRuns.StageTitle || (run.focus == RaceFocus && stage.title.startsWith("Bloco"))
            val (old, new) = if (racePace) from.race to to.race else known.minBy { abs(it.first - stage.speedKmh) }
            stage.copy(speedKmh = if (abs(old - stage.speedKmh) < 0.05) new else tenths(stage.speedKmh * to.fiveKm / from.fiveKm))
        })
    }

    private fun run(title: String, focus: String, description: String, stages: List<RunningStage>, isRace: Boolean = false) =
        RunningWorkout("", 1, "", 1, title, focus, description, stages, isRace = isRace)

    private fun easyRun(km: Double, paces: Paces, phase: Mo2CyclePhase): RunningWorkout = run(
        "Corrida leve",
        if (phase == Mo2CyclePhase.Recovery) "Recuperação" else "Base aeróbica",
        "Ritmo em que dá para conversar.",
        listOf(RunningStage("Leve", km, paces.easy, "Esforço 3 a 4 de 10.")),
    )

    private fun shakeout(paces: Paces): RunningWorkout = run(
        "Soltura antes da prova", "Chegar descansado", "Curta e leve, com quatro acelerações sem forçar.",
        listOf(RunningStage("Leve", 3.0, paces.easy, "Esforço 3 de 10.")) + (1..4).flatMap { index ->
            listOf(
                RunningStage("Aceleração $index", 0.1, paces.interval, "Solta, sem sprint."),
                RunningStage("Recuperação $index", 0.15, paces.jog, "Trote leve."),
            )
        },
    )

    private fun longRun(target: Target, paces: Paces, raceKm: Double): RunningWorkout {
        val racePace = raceKm >= 17.0 && !target.light && target.phase == Mo2CyclePhase.Specific && paces.race >= paces.long * 1.05
        val km = target.longKm
        if (!racePace) return run(
            "Longão", if (target.phase == Mo2CyclePhase.Recovery) "Voltar aos poucos" else "Resistência",
            "Confortável do começo ao fim.",
            listOf(RunningStage("Longão leve", km, paces.long, "Esforço 4 de 10. Dá para conversar.")),
        )
        val fast = half(km * 0.3).coerceAtMost(10.0)
        return run(
            "Longão com ritmo de prova", "Resistência no ritmo da prova", "Comece leve e termine no ritmo da prova.",
            listOf(
                RunningStage("Longão leve", hundredths(km - fast), paces.long, "Esforço 4 de 10."),
                RunningStage(Mo2RacePaceLongRuns.StageTitle, fast, paces.race, "Termine no ritmo da prova. Se pesar, volte ao ritmo leve."),
            ),
        )
    }

    private fun raceRun(request: Mo2CycleRequest): RunningWorkout {
        return run(
            "Prova de " + Mo2RaceForecastRules.distanceLabel(request.distanceKm), "Completar bem",
            "Comece controlado, estabilize no ritmo da meta e aumente no fim se sobrar.",
            raceStages(request.distanceKm, request.targetSeconds),
            isRace = true,
        )
    }

    /** Comeco segurado, meio no ritmo da meta e fim um pouco mais rapido. */
    fun raceStages(km: Double, targetSeconds: Long): List<RunningStage> {
        val average = km / (targetSeconds / 3600.0)
        val first = half(km * 0.15).coerceAtLeast(1.0)
        val last = half(km * 0.25)
        val middle = hundredths(km - first - last)
        val lastHours = targetSeconds / 3600.0 - first / (average / 1.03) - middle / average
        return listOf(
            RunningStage("Início controlado", first, tenths(average / 1.03), "Segure o ritmo."),
            RunningStage(Mo2RacePaceLongRuns.StageTitle, middle, tenths(average), "Respiração sob controle."),
            RunningStage("Final", last, tenths(last / lastHours), "Aumente só se houver reserva."),
        )
    }

    /** Treinos fortes, alternados conforme a prova e a fase. */
    private class QualitySessions(private val raceKm: Double, private val paces: Paces) {
        private var turn = 0
        private var mostKm = 0.0

        fun next(target: Target, second: Boolean): RunningWorkout? {
            val phase = target.phase
            val light = target.light
            // O segundo treino forte da semana so entra quando a base ja esta feita.
            if (second && (light || target.weekKm < TwoHardWeekKm || phase !in listOf(Mo2CyclePhase.Build, Mo2CyclePhase.Specific))) return null
            // O treino forte inteiro nao passa do longao da semana.
            mostKm = target.longKm.coerceAtLeast(6.0) - 2.5
            val hardKm = (target.weekKm * 0.16).coerceIn(2.0, 8.0) * if (light || phase == Mo2CyclePhase.Taper) 0.6 else 1.0
            val index = turn++
            if (phase == Mo2CyclePhase.Taper || phase == Mo2CyclePhase.Race) return blocks(minOf(hardKm, 3.0), 1.0, paces.race, "Ritmo de prova", RaceFocus)
            if (phase == Mo2CyclePhase.Base) return when (index % 3) {
                0 -> tempo(hardKm)
                1 -> hills(hardKm)
                else -> repeats(hardKm, 0.4, paces.short, 0.2)
            }
            return when {
                raceKm < 7.5 -> when (index % 3) {
                    0 -> repeats(hardKm, 0.4, paces.short, 0.2)
                    1 -> repeats(hardKm, 1.0, paces.interval, 0.4)
                    else -> tempo(hardKm)
                }
                raceKm < 12.0 -> when (index % 3) {
                    0 -> repeats(hardKm, 1.0, paces.interval, 0.4)
                    1 -> blocks(hardKm, 2.0, paces.threshold, "Limiar", ThresholdFocus)
                    else -> tempo(hardKm)
                }
                raceKm < 25.0 -> when (index % 3) {
                    0 -> blocks(hardKm, 2.0, paces.threshold, "Limiar", ThresholdFocus)
                    1 -> repeats(hardKm, 1.0, paces.interval, 0.4)
                    else -> blocks(hardKm, 3.0, paces.race, "Ritmo de prova", RaceFocus)
                }
                else -> when (index % 3) {
                    0 -> blocks(hardKm * 1.1, 3.0, paces.race, "Ritmo de prova", RaceFocus)
                    1 -> blocks(hardKm, 2.0, paces.threshold, "Limiar", ThresholdFocus)
                    else -> tempo(hardKm)
                }
            }
        }

        /** Quantas repeticoes, com trote entre elas, cabem no treino. */
        private fun fitting(eachKm: Double, restKm: Double): Int = floor((mostKm + restKm) / (eachKm + restKm) + 0.000001).toInt()

        private fun warm() = RunningStage("Aquecimento", 1.5, paces.easy, "Comece leve e solte aos poucos.")
        private fun cool() = RunningStage("Desaquecimento", 1.0, paces.jog, "Reduza até caminhar.")

        private fun tempo(hardKm: Double): RunningWorkout {
            val km = half(minOf(hardKm, mostKm)).coerceIn(2.0, 6.0)
            return run("Limiar contínuo de " + Mo2RaceForecastRules.distanceLabel(km), ThresholdFocus, "Firme e constante, sem virar prova.",
                listOf(warm(), RunningStage("Limiar", km, paces.threshold, "Esforço 7 de 10."), cool()))
        }

        private fun repeats(hardKm: Double, eachKm: Double, speed: Double, restKm: Double): RunningWorkout {
            val count = (hardKm / eachKm).roundToInt().coerceIn(3, if (eachKm < 0.5) 10 else 6)
                .coerceAtMost(fitting(eachKm, restKm)).coerceAtLeast(2)
            val meters = (eachKm * 1000.0).roundToInt().let { if (it >= 1000) "1.000" else it.toString() }
            return run("Tiros $count × $meters m", "Velocidade", "Tiros iguais, sem sprint. Trote entre eles.",
                series(count, eachKm, speed, restKm, "Tiro", "Esforço 8 de 10."))
        }

        private fun hills(hardKm: Double): RunningWorkout {
            val count = (hardKm / 0.3).roundToInt().coerceIn(6, 10)
            return run("Subidas $count × 150 m", "Força para correr", "Na esteira, incline de 4% a 6%. Na rua, use uma ladeira curta.",
                series(count, 0.15, paces.threshold, 0.2, "Subida", "Inclinação de 4% a 6%. Esforço 7 a 8 de 10."))
        }

        private fun blocks(hardKm: Double, eachKm: Double, speed: Double, title: String, focus: String): RunningWorkout {
            var block = eachKm
            while (block > 1.0 && fitting(block, BlockRestKm) < 2) block -= 1.0
            val count = (hardKm / block).roundToInt().coerceIn(2, 4).coerceAtMost(fitting(block, BlockRestKm)).coerceAtLeast(2)
            val note = if (focus == RaceFocus) "Ritmo da meta, sem passar dele." else "Esforço 7 de 10."
            return run("$title $count × " + Mo2RaceForecastRules.distanceLabel(block), focus, "Blocos no mesmo ritmo, com trote entre eles.",
                series(count, block, speed, BlockRestKm, "Bloco", note))
        }

        private fun series(count: Int, eachKm: Double, speed: Double, restKm: Double, name: String, note: String): List<RunningStage> =
            listOf(warm()) + (1..count).flatMap { index ->
                listOfNotNull(
                    RunningStage("$name $index", eachKm, speed, note),
                    RunningStage("Recuperação $index", restKm, paces.jog, "Trote leve.").takeIf { index < count },
                )
            } + cool()
    }

    private const val TwoHardWeekKm = 32.0
    private const val BlockRestKm = 0.4
    private const val ThresholdFocus = "Sustentar ritmo forte"
    private const val RaceFocus = "Reconhecer o ritmo da prova"
    val dayNames = listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo")

    private fun distance(run: RunningWorkout): Double = hundredths(run.stages.sumOf { it.distanceKm })
    private fun half(value: Double): Double = floor(value * 2.0 + 0.000001) / 2.0
    private fun tenths(value: Double): Double = (value * 10.0).roundToInt() / 10.0
    private fun hundredths(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
