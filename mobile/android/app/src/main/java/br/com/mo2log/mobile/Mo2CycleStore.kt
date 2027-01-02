package br.com.mo2log.mobile

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** De onde o ciclo parte: o que a pessoa corre hoje, ou o que tera corrido ate a prova atual. */
data class Mo2CycleBaseline(val longestKm: Double, val weeklyKm: Double, val fiveKmSeconds: Long, val source: Mo2RaceEvidence?)

/** Preparacao pronta que espera a prova atual passar. */
data class Mo2NextCycle(
    val name: String, val request: Mo2CycleRequest, val workouts: List<RunningWorkout>, val tuneUps: List<Mo2TuneUp> = emptyList(),
) {
    val race: Mo2CycleRace get() = Mo2CycleRace(request.raceDay, request.distanceKm, request.targetSeconds, name)
}

/** Mudanca nos treinos futuros do ciclo em andamento, pronta para comparar e salvar. */
class Mo2CycleEdit(
    /** Primeiro dia refeito. */
    val from: String,
    /** Semanas que mudam: segunda-feira, corridas e musculacao de antes e de depois. */
    val weeks: List<Mo2EditedWeek>,
    val runsBefore: Int,
    val runsAfter: Int,
    val kilometersBefore: Double,
    val kilometersAfter: Double,
    /** Provas de preparo que nao cabem mais. */
    val droppedTuneUps: List<Mo2CycleRace>,
    internal val write: (SharedPreferences.Editor) -> Unit,
)

/** Ritmos novos pedidos por um teste ou prova mais recente que os do ciclo. */
data class Mo2PaceOffer(
    val evidence: Mo2RaceEvidence, val secondsBefore: Long, val secondsAfter: Long,
    val before: Mo2CyclePlanner.Paces, val after: Mo2CyclePlanner.Paces,
)

data class Mo2EditedWeek(
    val monday: String,
    val runsBefore: Map<Int, RunningWorkout>, val runsAfter: Map<Int, RunningWorkout>,
    val strengthBefore: Map<String, Int>, val strengthAfter: Map<String, Int>,
)

/** Ciclo que ja saiu do plano. */
data class Mo2PastCycle(
    val name: String, val distanceKm: Double, val raceDay: String, val targetSeconds: Long, val completed: Int, val total: Int,
)

/** Mudanca de dias proposta para o ciclo em andamento. */
data class Mo2CycleRearrangement(
    val firstMonday: String,
    /** Novo dia de cada corrida que troca de lugar, pelo id. */
    val runDays: Map<String, String>,
    val runsBefore: Map<Int, RunningWorkout>,
    val runsAfter: Map<Int, RunningWorkout>,
    /** Treinos de musculacao por id do plano. */
    val strengthBefore: Map<String, Int>,
    val strengthAfter: Map<String, Int>,
)

/** Guarda o proximo ciclo e os antigos, e decide os dias da musculacao em volta da corrida. */
class Mo2CycleStore(private val data: Mo2TrainingData) {
    private val prefs: SharedPreferences get() = data.prefs

    // --- Musculacao em volta da corrida ---

    val followsRuns: Boolean get() = prefs.getBoolean(FollowKey, false)

    private var weekCache: Pair<List<Any?>, Map<String, Int>>? = null

    /** Dia de cada treino na semana que comeca em [monday]. Fora do mapa: sem dia livre nesta semana. */
    fun strengthWeek(monday: String): Map<String, Int> {
        val key = listOf(
            monday, data.plans, data.runningPlan, followsRuns, prefs.getString(WeekDaysKey, null),
            prefs.getString("running_plan_race_day", null), prefs.getString(PreviousRaceKey, null),
        )
        weekCache?.let { (known, days) ->
            if (known.indices.all { known[it] === key[it] || (it != 1 && it != 2 && known[it] == key[it]) }) return days
        }
        val days = when {
            !followsRuns -> planDays()
            else -> savedWeek(monday) ?: arrange(monday, strengthSlots(), moveRuns = false).strength
        }
        weekCache = key to days
        return days
    }

    private fun planDays(): Map<String, Int> =
        data.plans.mapIndexed { index, plan -> plan.id to data.workoutPlanDayIndex(plan, index) }.toMap()

    private fun savedWeek(monday: String): Map<String, Int>? {
        val week = data.safeObject(WeekDaysKey).optJSONObject(monday) ?: return null
        return data.plans.mapIndexedNotNull { index, plan ->
            val day = week.optInt(plan.id, data.workoutPlanDayIndex(plan, index))
            if (day in 1..7) plan.id to day else null
        }.toMap()
    }

    fun strengthSlots(): List<Mo2StrengthSlot> {
        val legs = legPlans(data.plans)
        return data.plans.mapIndexed { index, plan -> Mo2StrengthSlot(plan.id, data.workoutPlanDayIndex(plan, index), index in legs) }
    }

    /** Corridas da semana, na ordem dos dias. [moved] simula uma corrida em outra data. */
    private fun runsOf(monday: String, moved: Map<String, String> = emptyMap()): List<Pair<RunningWorkout, String>> =
        runsOf(monday, data.runningPlan.map { it to (moved[it.id] ?: data.scheduledDayFor(it)) })

    private fun runsOf(monday: String, plan: List<Pair<RunningWorkout, String>>): List<Pair<RunningWorkout, String>> =
        plan.filter { Mo2TrainingLoad.mondayOf(it.second) == monday }.sortedBy { it.second }

    private fun slots(runs: List<Pair<RunningWorkout, String>>, fixed: (RunningWorkout) -> Boolean): List<Mo2RunSlot> {
        val kinds = Mo2WeekArranger.kinds(runs.map { it.first })
        return runs.mapIndexed { index, (run, day) -> Mo2RunSlot(run.id, weekday(day), kinds[index], fixed(run)) }
    }

    private fun arrange(
        monday: String,
        strength: List<Mo2StrengthSlot>,
        moveRuns: Boolean,
        moved: Map<String, String> = emptyMap(),
        firstDay: Int = 1,
        plan: List<Pair<RunningWorkout, String>> = data.runningPlan.map { it to (moved[it.id] ?: data.scheduledDayFor(it)) },
        raceDay: String? = if (data.hasRaceCycle()) data.goalRaceDay() else null,
    ): Mo2ArrangedWeek {
        val overrides = data.safeObject("running_schedule_overrides")
        val runs = slots(runsOf(monday, plan)) { run -> overrides.has(run.id) || data.isRunWorkoutCompleted(run) }
        val nextMonday = slots(runsOf(data.addDays(monday, 7), plan)) { true }.firstOrNull { it.day == 1 }?.kind
        fun near(day: String?) = day?.takeIf(data::isValidDayKey)?.let { data.signedDaysBetween(monday, it) }?.toInt()?.plus(1)?.takeIf { it in -1..10 }
        return Mo2WeekArranger.arrange(
            runs, strength, moveRuns, near(raceDay), nextMonday, firstDay, near(prefs.getString(PreviousRaceKey, null)),
            plan.filter { it.first.isTuneUp }.mapNotNull { near(it.second) },
        )
    }

    /**
     * Dias da musculacao nas semanas mexidas por uma corrida que muda de data, so com o que muda.
     * Treino feito ou de um dia que ja passou fica onde estava. Zero quer dizer sem dia livre.
     */
    fun strengthAfterMove(run: RunningWorkout, day: String): Map<String, Map<String, Int>> {
        if (!followsRuns) return emptyMap()
        return setOfNotNull(Mo2TrainingLoad.mondayOf(data.scheduledDayFor(run)), Mo2TrainingLoad.mondayOf(day))
            .filter { it >= data.currentMonday() }
            .associateWith { monday -> settledWeek(monday, mapOf(run.id to day)) }
            .filter { (monday, days) -> days != strengthWeek(monday).let { now -> data.plans.associate { it.id to (now[it.id] ?: 0) } } }
    }

    private fun settledWeek(
        monday: String,
        moved: Map<String, String> = emptyMap(),
        plan: List<Pair<RunningWorkout, String>> = data.runningPlan.map { it to (moved[it.id] ?: data.scheduledDayFor(it)) },
        raceDay: String? = if (data.hasRaceCycle()) data.goalRaceDay() else null,
    ): Map<String, Int> {
        val now = strengthWeek(monday)
        val firstDay = if (monday == data.currentMonday()) data.todayWeekday() else 1
        val slots = strengthSlots().map { slot ->
            val day = now[slot.id] ?: slot.day
            slot.copy(day = day, fixed = day < firstDay || (monday == data.currentMonday() && isDone(slot.id, monday)))
        }
        val days = arrange(monday, slots, moveRuns = false, firstDay = firstDay, plan = plan, raceDay = raceDay).strength
        return data.plans.associate { it.id to (days[it.id] ?: 0) }
    }

    private fun isDone(planId: String, monday: String): Boolean {
        val title = data.plans.firstOrNull { it.id == planId }?.title
        val sessions = data.readStrengthSessions()
        return (0 until sessions.length()).map(sessions::getJSONObject).any {
            it.optString("day") >= monday && it.optString("status", "completed") == "completed" &&
                (it.optString("plan_id") == planId || it.optString("plan_title") == title)
        }
    }

    fun saveStrengthWeeks(editor: SharedPreferences.Editor, weeks: Map<String, Map<String, Int>>) {
        if (weeks.isEmpty()) return
        val saved = data.safeObject(WeekDaysKey)
        saved.keys().asSequence().toList().filter { it < data.currentMonday() }.forEach(saved::remove)
        weeks.forEach { (monday, days) -> saved.put(monday, JSONObject(days)) }
        editor.putString(WeekDaysKey, saved.toString())
    }

    // --- Semana nova no ciclo atual ---

    /** Troca de dias para o ciclo em andamento, da proxima segunda-feira ate a prova. Nulo quando nada muda. */
    fun rearrangement(): Mo2CycleRearrangement? {
        if (followsRuns || !data.hasRaceCycle() || data.isRaceCycleCompleted() || data.customRunningPlan() == null) return null
        val first = data.addDays(data.currentMonday(), 7)
        val base = strengthSlots()
        val moves = mutableMapOf<String, String>()
        var sample: String? = null
        var monday = first
        while (monday <= data.goalRaceDay()) {
            val runs = runsOf(monday)
            if (runs.isNotEmpty()) {
                val week = arrange(monday, base, moveRuns = true)
                val changed = runs.mapNotNull { (run, day) ->
                    val next = data.addDays(monday, (week.runs[run.id] ?: weekday(day)) - 1)
                    if (next == day) null else run.id to next
                }
                moves += changed
                if (sample == null && (changed.isNotEmpty() || week.strength != planDays())) sample = monday
            }
            monday = data.addDays(monday, 7)
        }
        val shown = sample ?: return null
        fun byDay(moved: Map<String, String>) = runsOf(shown, moved).associate { (run, day) -> weekday(day) to run }
        return Mo2CycleRearrangement(
            first, moves, byDay(emptyMap()), byDay(moves), planDays(), arrange(shown, base, moveRuns = false, moved = moves).strength,
        )
    }

    /** Grava so as datas trocadas. Distancias, ritmos e a prova ficam como estao, e esta semana nao muda. */
    fun applyRearrangement(change: Mo2CycleRearrangement) {
        val races = takeOutTuneUps()
        moveRuns(if (races.isEmpty()) change else rearrangement() ?: change)
        putBackTuneUps(races)
    }

    private fun moveRuns(change: Mo2CycleRearrangement) {
        val shift = prefs.getInt("running_goal_schedule_shift_days", 0)
        val plan = JSONArray(prefs.getString("custom_running_plan", "[]"))
        val runs = (0 until plan.length()).map(plan::getJSONObject)
        runs.forEach { run ->
            val day = change.runDays[run.optString("id")] ?: return@forEach
            run.put("scheduledDate", data.addDays(day, -shift)).put("dayIndex", weekday(day))
        }
        val editor = prefs.edit()
            .putBoolean(FollowKey, true)
            .putString("custom_running_plan", JSONArray(runs.sortedBy { it.optString("scheduledDate") }).toString())
        saveStrengthWeeks(editor, mapOf(data.currentMonday() to planDays()))
        editor.apply()
    }

    // --- Ciclo novo ---

    /** Com uma prova pela frente, o ciclo novo so comeca na segunda-feira depois dela. */
    fun nextStartDay(): String {
        val race = data.goalRaceDay()
        if (!data.hasRaceCycle() || race < data.dayKey()) return data.dayKey()
        return data.addDays(Mo2TrainingLoad.mondayOf(race) ?: race, 7)
    }

    fun waitsForRace(): Boolean = nextStartDay() > data.dayKey()

    fun baseline(start: String = nextStartDay()): Mo2CycleBaseline {
        val today = data.dayKey()
        val logs = data.readRunLogs()
        val done = (0 until logs.length()).map(logs::getJSONObject)
            .map { it.optString("day") to (it.optDouble("distance", 0.0).takeIf(Double::isFinite) ?: 0.0) }
        // Ate a prova atual valem tambem os treinos que ainda vem pela frente.
        val ahead = if (start == today) emptyList() else data.runningPlan
            .filterNot(data::isRunWorkoutCompleted)
            .map { data.scheduledDayFor(it) to data.totalRunDistance(it) }
            .filter { it.first >= today && it.first < start }
        val recent = (done + ahead).filter { it.first >= data.addDays(start, -30) && it.first <= start }
        val longest = recent.maxOfOrNull { it.second } ?: 0.0
        val weekly = recent.groupBy { Mo2TrainingLoad.mondayOf(it.first) }.values.maxOfOrNull { week -> week.sumOf { it.second } } ?: 0.0
        val forecast = Mo2RaceForecastRules.forecast(data.raceEvidence(), today, 5.0)
        val easy = data.runningPlan.filterNot { it.isAnyRace }.mapNotNull { it.stages.singleOrNull()?.speedKmh }.sorted()
        val seconds = forecast?.middleSeconds
            ?: easy.getOrNull(easy.size / 2)?.let(Mo2CyclePlanner::fiveKmSecondsFromEasySpeed)
            ?: DefaultFiveKmSeconds
        return Mo2CycleBaseline(
            longest.coerceIn(3.0, 42.0), maxOf(weekly, longest).coerceIn(3.0, 120.0),
            (seconds / 5L * 5L).coerceIn(FiveKmRange), forecast?.evidence,
        )
    }

    /** Dias de corrida e do longao que a pessoa ja usa, para comecar o formulario preenchido. */
    fun usualDays(): Pair<Set<Int>, Int> {
        val runs = data.runningPlan.filterNot { it.isAnyRace }
        val days = runs.map { weekday(data.scheduledDayFor(it)) }.groupingBy { it }.eachCount()
            .filterValues { it * 3 >= data.runningPlanWeekCount() }.keys
        val longDay = runs.groupBy { it.week }.values.mapNotNull { week -> week.maxByOrNull(data::totalRunDistance) }
            .groupingBy { weekday(data.scheduledDayFor(it)) }.eachCount().maxByOrNull { it.value }?.key
        if (days.size !in Mo2CyclePlanner.MinimumRunDays..Mo2CyclePlanner.MostRunDays) return setOf(2, 4, 7) to 7
        return days.toSet() to (longDay?.takeIf { it in days } ?: days.max())
    }

    private var nextRead: Pair<String, List<Mo2NextCycle>>? = null

    fun next(): Mo2NextCycle? = upcoming().firstOrNull()

    /** As preparacoes guardadas, uma por prova principal, na ordem das datas. */
    fun upcoming(): List<Mo2NextCycle> {
        val raw = prefs.getString(NextKey, null) ?: return emptyList()
        nextRead?.let { (known, cycles) -> if (known == raw) return cycles }
        return runCatching {
            val first = JSONObject(raw)
            val later = first.optJSONArray("later") ?: JSONArray()
            (listOf(first) + (0 until later.length()).map(later::getJSONObject)).map { item ->
                Mo2NextCycle(
                    item.getString("name"), decode(item.getJSONObject("request")), data.runningPlanFrom(item.getJSONArray("plan")),
                    decodeTuneUps(item.optJSONArray("tuneUps") ?: JSONArray()),
                )
            }
        }.getOrDefault(emptyList()).also { nextRead = raw to it }
    }

    /** Todas as provas guardadas, principais e de preparo. */
    fun upcomingRaces(): List<Mo2CycleRace> =
        upcoming().flatMap { cycle -> cycle.tuneUps.map { it.race } + cycle.race }.sortedBy { it.day }

    private fun putUpcoming(editor: SharedPreferences.Editor, cycles: List<Mo2NextCycle>) {
        fun item(cycle: Mo2NextCycle) = JSONObject()
            .put("name", cycle.name).put("request", encode(cycle.request)).put("plan", planJson(cycle.workouts))
            .put("tuneUps", encodeTuneUps(cycle.tuneUps))
        if (cycles.isEmpty()) editor.remove(NextKey)
        else editor.putString(NextKey, item(cycles.first()).put("later", JSONArray(cycles.drop(1).map(::item))).toString())
    }

    /** Troca o plano ja, ou guarda o ciclo para depois da prova atual. As provas seguintes esperam a vez. */
    fun save(parts: List<Mo2SeasonPart>) {
        val cycles = parts.map { Mo2NextCycle(it.race.label, it.plan.request, it.plan.workouts, it.tuneUps) }
        val editor = prefs.edit()
        if (cycles.first().request.startDay > data.dayKey()) {
            putUpcoming(editor, cycles)
            editor.apply()
        } else {
            start(editor, cycles.first(), cycles.drop(1))
        }
    }

    fun dropNext() = prefs.edit().remove(NextKey).apply()

    /** Comeca o ciclo guardado quando o dia chega. Nunca durante uma corrida, nem antes de a prova atual passar. */
    fun startDue(): Boolean {
        if (!prefs.contains(NextKey) || prefs.getString("running_active_id", "").orEmpty().isNotBlank()) return false
        var started = false
        // Depois de muito tempo fechado, mais de uma prova pode ter passado.
        while (true) {
            val cycles = upcoming()
            val next = cycles.firstOrNull() ?: break
            if (next.request.startDay > data.dayKey() || waitsForRace()) break
            start(prefs.edit(), next, cycles.drop(1))
            started = true
        }
        if (started) startedNow = true
        return started
    }

    private var startedNow = false

    /** Verdadeiro uma vez depois da troca, mesmo que ela tenha acontecido antes de a tela abrir. */
    fun takeStarted(): Boolean = startedNow.also { startedNow = false }

    /** A prova atual mudou de data: refaz os ciclos guardados a partir dela. Falso quando nao cabem mais. */
    fun refitNext(): Boolean {
        val next = next() ?: return true
        val start = nextStartDay()
        val races = upcomingRaces()
        if (Mo2SeasonPlanner.problem(races, start) != null) return false
        val request = next.request.copy(
            startDay = start, previousRaceDay = data.goalRaceDay().takeIf { data.hasRaceCycle() }, laterRaceDay = null, laterRaceKm = 0.0,
        )
        save(Mo2SeasonPlanner.build(request, races, strengthSlots()))
        return true
    }

    private fun start(editor: SharedPreferences.Editor, cycle: Mo2NextCycle, later: List<Mo2NextCycle>) {
        val request = cycle.request
        archive(editor)
        listOf(
            NextKey, WeekDaysKey, PreviousRaceKey, TestsKey, PaceDismissedKey, MissedDismissedKey, Mo2TrainingData.RACE_PACE_KEY, "active_plan_preset", "running_schedule_overrides",
            "running_goal_schedule_shift_days", "running_adjusted_week", "running_race_pace_dismissed", "running_plan_expanded_week",
            "training_light_weeks", "light_weeks_answered", "selected_run_id",
        ).forEach(editor::remove)
        request.previousRaceDay?.let { editor.putString(PreviousRaceKey, it) }
        putUpcoming(editor, later)
        editor
            .putBoolean(FollowKey, true)
            .putString(CurrentKey, encode(request).toString())
            .putString(TuneUpsKey, encodeTuneUps(cycle.tuneUps).toString())
            .putString("running_speed_offset", "0.0")
            .putString("running_distance_scale", "1.0")
            .putString("custom_running_plan", planJson(cycle.workouts).toString())
            .putString("running_plan_cycle_id", request.id)
            .putString("running_plan_cycle_name", cycle.name)
            .putString("running_plan_start_day", Mo2TrainingLoad.mondayOf(request.startDay) ?: request.startDay)
            .putString("running_plan_race_day", request.raceDay)
            .putString("running_plan_target_distance_km", request.distanceKm.toString())
            .putLong("running_goal_5k_seconds", request.targetSeconds)
            .putString("running_goal_title", cycle.name)
        // Treino de um dia que ja passou nao muda de lugar nesta semana.
        val before = strengthWeek(data.currentMonday())
        editor.apply()
        if (data.todayWeekday() > 1) {
            val keep = prefs.edit()
            saveStrengthWeeks(keep, mapOf(data.currentMonday() to data.plans.associate { it.id to (before[it.id] ?: 0) }))
            keep.apply()
            prefs.edit().also { saveStrengthWeeks(it, mapOf(data.currentMonday() to settledWeek(data.currentMonday()))) }.apply()
        }
    }

    // --- Mudancas no ciclo em andamento: so treinos futuros ---

    /** O pedido que gerou o plano atual. Nulo quando o plano veio de outro lugar. */
    fun current(): Mo2CycleRequest? = runCatching { decode(JSONObject(prefs.getString(CurrentKey, null).orEmpty())) }.getOrNull()
        ?.takeIf { it.id == prefs.getString("running_plan_cycle_id", null) && data.hasRaceCycle() }

    /** Provas de preparo do plano atual, por data. */
    fun tuneUps(): List<Mo2TuneUp> {
        val ids = data.runningPlan.mapTo(HashSet()) { it.id }
        return runCatching { decodeTuneUps(data.safeArray(TuneUpsKey)) }.getOrDefault(emptyList()).filter { it.runId in ids }
    }

    fun canAddTuneUp(): Boolean = data.customRunningPlan() != null && data.hasRaceCycle() && !data.isRaceCycleCompleted() &&
        data.addDays(data.dayKey(), 2) < data.goalRaceDay()

    private fun canChange(tuneUp: Mo2TuneUp): Boolean = tuneUp.race.day > data.dayKey() && tuneUp.runId !in data.completedRunWorkoutIds()

    /** Provas de preparo que ainda podem mudar. */
    fun openTuneUps(): List<Mo2CycleRace> = tuneUps().filter(::canChange).map { it.race }

    private fun settled(plan: List<RunningWorkout>): Set<String> =
        plan.filter { data.scheduledDayFor(it) < data.dayKey() || data.isRunWorkoutCompleted(it) }.mapTo(HashSet()) { it.id } +
            prefs.getString("running_active_id", "").orEmpty()

    /** Como o plano fica com exatamente estas provas de preparo daqui para a frente. */
    fun editTuneUps(races: List<Mo2CycleRace>): Mo2CycleEdit {
        val now = data.customRunningPlan().orEmpty()
        val (open, kept) = tuneUps().partition(::canChange)
        val fixed = settled(now)
        val shift = prefs.getInt("running_goal_schedule_shift_days", 0)
        val clean = Mo2TuneUps.removeAll(now, open, data.dayKey(), fixed, data::scheduledDayFor)
        val mains = listOfNotNull(prefs.getString(PreviousRaceKey, null)?.takeIf(data::isValidDayKey), data.goalRaceDay())
        val prefix = prefs.getString("running_plan_cycle_id", null).orEmpty().ifBlank { "plano" }
        val (runs, added) = Mo2TuneUps.addAll(clean, races, mains, prefix, data::scheduledDayFor, fixed)
        val fresh = added.flatMapTo(HashSet()) { it.addedIds + it.runId }
        // As datas gravadas nao levam o deslocamento do ciclo; as que entraram agora estao na data real.
        val saved = runs.map { if (it.id in fresh && shift != 0) it.copy(scheduledDate = data.addDays(it.scheduledDate, -shift)) else it }
        return edit(now, runs, { if (it.id in fresh) it.scheduledDate else data.scheduledDayFor(it) }, data.goalRaceDay()) { editor ->
            editor.putString("custom_running_plan", planJson(saved).toString())
                .putString(TuneUpsKey, encodeTuneUps(kept + added.map { tuneUp ->
                    tuneUp.copy(replaced = tuneUp.replaced.map { run -> saved(run, fresh, shift) })
                }).toString())
        }
    }

    private fun saved(run: RunningWorkout, fresh: Set<String>, shift: Int): RunningWorkout =
        if (run.id in fresh && shift != 0) run.copy(scheduledDate = data.addDays(run.scheduledDate, -shift)) else run

    // --- Testes de 5 km ---

    private fun savedTests(): Map<String, RunningWorkout> {
        val items = data.safeArray(TestsKey)
        return (0 until items.length()).map(items::getJSONObject).associate {
            it.optString("runId") to data.runningPlanFrom(JSONArray(listOf(it.getJSONObject("replaced")))).single()
        }
    }

    private fun putTests(editor: SharedPreferences.Editor, tests: Map<String, RunningWorkout>) {
        editor.putString(TestsKey, JSONArray(tests.map { (id, run) -> JSONObject().put("runId", id).put("replaced", planJson(listOf(run)).getJSONObject(0)) }).toString())
    }

    /** O proximo teste marcado no plano. */
    fun nextTest(): RunningWorkout? = data.runningPlan
        .filter { Mo2FiveKmTests.isTest(it) && data.scheduledDayFor(it) >= data.dayKey() && !data.isRunWorkoutCompleted(it) }
        .minByOrNull(data::scheduledDayFor)

    /** So o teste marcado pela pessoa pode sair; o treino de antes volta. */
    fun canRemoveTest(run: RunningWorkout): Boolean = run.id in savedTests()

    /** Treinos fortes que podem dar lugar a um teste, longe das provas. */
    fun testSeats(): List<RunningWorkout> {
        if (!canAddTuneUp()) return emptyList()
        val tuneUps = tuneUps().map { it.race.day }
        return data.runningPlan.groupBy { Mo2TrainingLoad.mondayOf(data.scheduledDayFor(it)) }.values.flatMap { week ->
            val kinds = Mo2WeekArranger.kinds(week)
            week.filterIndexed { index, run -> kinds[index] == Mo2RunKind.Hard && !run.isFixed && !data.isRunWorkoutCompleted(run) }
        }.filter { run ->
            val day = data.scheduledDayFor(run)
            day > data.dayKey() && (data.signedDaysBetween(day, data.goalRaceDay()) ?: 0L) >= 21L &&
                tuneUps.all { kotlin.math.abs(data.signedDaysBetween(it, day) ?: 0L) >= 14L }
        }.sortedBy(data::scheduledDayFor)
    }

    fun addTest(run: RunningWorkout) {
        val plan = data.customRunningPlan() ?: return
        val raw = plan.firstOrNull { it.id == run.id } ?: return
        val easy = data.runningPlan.filterNot { it.isFixed }.mapNotNull { it.stages.singleOrNull()?.speedKmh }.sorted().let { it.getOrNull(it.size / 2) } ?: 8.0
        val forecast = Mo2RaceForecastRules.forecast(data.raceEvidence(), data.dayKey(), Mo2FiveKmTests.DistanceKm)
        val speed = forecast?.let { Mo2FiveKmTests.DistanceKm / (it.middleSeconds / 3600.0) } ?: run.stages.maxOf { it.speedKmh }
        val test = Mo2FiveKmTests.replace(raw, easy, data.roundSpeed(speed))
        val overrides = data.safeObject("running_schedule_overrides")
        if (overrides.has(raw.id)) overrides.put(test.id, overrides.getString(raw.id))
        prefs.edit()
            .putString("custom_running_plan", planJson(plan.map { if (it.id == raw.id) test else it }).toString())
            .putString("running_schedule_overrides", overrides.toString())
            .also { putTests(it, savedTests() + (test.id to raw)) }
            .apply()
    }

    fun removeTest(run: RunningWorkout) {
        val tests = savedTests()
        val raw = tests[run.id] ?: return
        val plan = data.customRunningPlan() ?: return
        // O teste pode ter mudado de dia com a semana; o treino volta para onde ele esta.
        val back = plan.map { if (it.id == run.id) raw.copy(scheduledDate = it.scheduledDate, dayIndex = it.dayIndex, dayName = it.dayName) else it }
        val overrides = data.safeObject("running_schedule_overrides")
        if (overrides.has(run.id)) overrides.put(raw.id, overrides.getString(run.id))
        overrides.remove(run.id)
        prefs.edit().putString("custom_running_plan", planJson(back).toString()).putString("running_schedule_overrides", overrides.toString())
            .also { putTests(it, tests - run.id) }.apply()
    }

    // --- Ritmos novos e semanas perdidas, so em ciclos criados pelo app ---

    fun paceOffer(): Mo2PaceOffer? {
        val request = current() ?: return null
        if (data.isRaceCycleCompleted()) return null
        val evidence = data.raceEvidence().filter { it.maximal && it.distanceKm >= 3.0 && it.day > (request.paceDay ?: request.startDay) && it.day <= data.dayKey() }
            .maxByOrNull { it.day } ?: return null
        if (prefs.getString(PaceDismissedKey, "") == evidence.day) return null
        val total = (evidence.distanceKm * evidence.paceSecondsPerKm).toLong()
        val logs = data.readRunLogs()
        val typed = (0 until logs.length()).map(logs::getJSONObject).lastOrNull { it.optString("day") == evidence.day && it.optLong("five_km_seconds") > 0L }
        val seconds = (typed?.optLong("five_km_seconds") ?: Mo2RaceForecastRules.equivalentSeconds(total, evidence.distanceKm, 5.0)).coerceIn(FiveKmRange)
        if (kotlin.math.abs(seconds - request.fiveKmSeconds) < request.fiveKmSeconds * LeastPaceChange) return null
        return Mo2PaceOffer(
            evidence, request.fiveKmSeconds, seconds, Mo2CyclePlanner.Paces(request), Mo2CyclePlanner.Paces(request.copy(fiveKmSeconds = seconds)),
        )
    }

    fun dismissPaces(offer: Mo2PaceOffer) = prefs.edit().putString(PaceDismissedKey, offer.evidence.day).apply()

    /** Troca os ritmos do que ainda vem, aqui e nos ciclos guardados. Distancias, datas e metas ficam iguais. */
    fun applyPaces(offer: Mo2PaceOffer) {
        val request = current() ?: return
        val plan = data.customRunningPlan() ?: return
        val done = settled(plan)
        fun faster(run: RunningWorkout) = Mo2CyclePlanner.repace(run, offer.before, offer.after)
        val editor = prefs.edit()
            .putString("custom_running_plan", planJson(plan.map { if (it.id in done) it else faster(it) }).toString())
            .putString(CurrentKey, encode(request.copy(fiveKmSeconds = offer.secondsAfter, paceDay = offer.evidence.day)).toString())
            .putString(TuneUpsKey, encodeTuneUps(tuneUps().map { it.copy(replaced = it.replaced.map(::faster)) }).toString())
            // O ajuste manual corrigia os ritmos antigos.
            .putString("running_speed_offset", "0.0")
        putTests(editor, savedTests().mapValues { faster(it.value) })
        putUpcoming(editor, upcoming().map { cycle ->
            val from = Mo2CyclePlanner.Paces(cycle.request)
            val next = cycle.request.copy(fiveKmSeconds = offer.secondsAfter, paceDay = offer.evidence.day)
            val to = Mo2CyclePlanner.Paces(next)
            fun repaced(run: RunningWorkout) = Mo2CyclePlanner.repace(run, from, to)
            cycle.copy(request = next, workouts = cycle.workouts.map(::repaced), tuneUps = cycle.tuneUps.map { it.copy(replaced = it.replaced.map(::repaced)) })
        })
        editor.apply()
    }

    /** Semanas inteiras seguidas, ate a passada, com menos da metade dos quilometros do plano. */
    fun missedWeeks(): Int {
        val logs = data.readRunLogs()
        val done = (0 until logs.length()).map(logs::getJSONObject).groupBy { Mo2TrainingLoad.mondayOf(it.optString("day")) }
            .mapValues { week -> week.value.sumOf { it.optDouble("distance", 0.0).takeIf(Double::isFinite) ?: 0.0 } }
        val planned = data.runningPlan.groupBy { Mo2TrainingLoad.mondayOf(data.scheduledDayFor(it)) }.mapValues { week -> week.value.sumOf(data::totalRunDistance) }
        var weeks = 0
        var monday = data.addDays(data.currentMonday(), -7)
        while (monday >= data.goalStartDay() && (planned[monday] ?: 0.0) > 0.0 && (done[monday] ?: 0.0) < planned.getValue(monday) * 0.5) {
            weeks += 1
            monday = data.addDays(monday, -7)
        }
        return weeks
    }

    /** O ciclo refeito para a mesma prova, partindo do que a pessoa correu. Nulo sem pelo menos duas semanas perdidas. */
    fun restartOffer(): Mo2CycleEdit? {
        if (current() == null || data.isRaceCycleCompleted() || prefs.getString(MissedDismissedKey, "") == data.currentMonday()) return null
        // Depois de refeito, as semanas perdidas de antes nao pedem de novo.
        if ((current()?.startDay ?: "") > data.addDays(data.currentMonday(), -14) || missedWeeks() < LeastMissedWeeks) return null
        return moveRace(data.goalRaceDay(), data.dayKey())
    }

    fun dismissRestart() = prefs.edit().putString(MissedDismissedKey, data.currentMonday()).apply()

    fun apply(edit: Mo2CycleEdit) = prefs.edit().also(edit.write).apply()

    /** Tira as provas de preparo antes de mexer nas datas do plano inteiro. */
    fun takeOutTuneUps(): List<Mo2CycleRace> = openTuneUps().also { if (it.isNotEmpty()) apply(editTuneUps(emptyList())) }

    /** Devolve as provas de preparo que ainda cabem antes da prova principal. */
    fun putBackTuneUps(races: List<Mo2CycleRace>) {
        val fitting = races.filter { it.day < data.goalRaceDay() }
        if (fitting.isNotEmpty()) apply(editTuneUps(fitting))
    }

    /**
     * Refaz os treinos a partir de [start], normalmente a proxima segunda-feira, para a prova em [raceDay].
     * Nulo quando o plano nao foi criado pelo app ou a prova esta perto demais para refazer.
     */
    fun moveRace(raceDay: String, start: String = data.addDays(data.currentMonday(), 7)): Mo2CycleEdit? {
        val request = current() ?: return null
        if (data.goalRaceDay() < start || (data.signedDaysBetween(start, raceDay) ?: 0L) < Mo2SeasonPlanner.MainGapDays - 1L) return null
        val planStart = Mo2TrainingLoad.mondayOf(data.goalStartDay()) ?: return null
        val weeksDone = ((data.signedDaysBetween(planStart, Mo2TrainingLoad.mondayOf(start) ?: start) ?: 0L) / 7L).toInt()
        val recent = baseline(start)
        // Duas semanas ou mais paradas tiram um pouco da forma, mesmo com uma corrida longa no mes.
        val missed = missedWeeks()
        val form = if (missed < LeastMissedWeeks) 1.0 else (1.0 - 0.1 * missed).coerceAtLeast(0.6)
        val base = recent.copy(longestKm = (recent.longestKm * form).coerceAtLeast(3.0), weeklyKm = (recent.weeklyKm * form).coerceAtLeast(3.0))
        val id = request.id.substringBefore("-r2") + "-r" + start
        val target = Mo2CycleRace(
            raceDay, prefs.getString("running_plan_target_distance_km", null)?.toDoubleOrNull()?.takeIf { it in Mo2CyclePlanner.distances } ?: request.distanceKm,
            prefs.getLong("running_goal_5k_seconds", 0L).takeIf { it > 0L } ?: request.targetSeconds,
            prefs.getString("running_goal_title", null).orEmpty(),
        )
        val (fitting, dropped) = openTuneUps().filter { it.day > start }.partition { it.day < raceDay }
        val next = next()?.request
        val fresh = request.copy(
            id = id, startDay = start, longestKm = base.longestKm, weeklyKm = base.weeklyKm,
            laterRaceDay = next?.raceDay, laterRaceKm = next?.distanceKm ?: 0.0, testSoon = false,
        )
        val part = Mo2SeasonPlanner.build(fresh, fitting + target, strengthSlots()).single()
        val now = data.customRunningPlan().orEmpty()
        val last = weeksDone + part.plan.weeks.size
        if (last > Mo2PersonalPlanRules.MaxRunningPlanWeeks) return null
        val kept = now.filter { data.scheduledDayFor(it) < start || data.isRunWorkoutCompleted(it) }.map { it.copy(scheduledDate = data.scheduledDayFor(it)) }
        val runs = kept + part.plan.workouts.map { it.copy(week = it.week + weeksDone) }
            .filter { run -> run.isAnyRace || kept.none { it.scheduledDate == run.scheduledDate } }
        val light = data.lightWeeks().filter { it < start }.sorted().joinToString(",")
        val past = tuneUps().filter { it.race.day <= start }
        return edit(now, runs, RunningWorkout::scheduledDate, raceDay, dropped, start) { editor ->
            editor.putString("custom_running_plan", planJson(runs).toString())
                .putString(CurrentKey, encode(part.plan.request).toString())
                .putString(TuneUpsKey, encodeTuneUps(past + part.tuneUps).toString())
                .putString("running_plan_cycle_id", id)
                .putString("running_plan_race_day", raceDay)
                .putString("training_light_weeks", light)
                .remove("light_weeks_answered").remove("running_schedule_overrides").remove("running_goal_schedule_shift_days")
                .remove("selected_run_id")
        }
    }

    private fun edit(
        before: List<RunningWorkout>, after: List<RunningWorkout>, dayAfter: (RunningWorkout) -> String, raceDay: String,
        dropped: List<Mo2CycleRace> = emptyList(), from: String = data.dayKey(), write: (SharedPreferences.Editor) -> Unit,
    ): Mo2CycleEdit {
        val old = data.personalizedRunningPlan(before).zip(before.map(data::scheduledDayFor))
        val new = data.personalizedRunningPlan(after).zip(after.map(dayAfter))
        fun content(week: List<Pair<RunningWorkout, String>>) = week.map { (run, day) -> Triple(day, run.title, run.stages) }
        fun byDay(week: List<Pair<RunningWorkout, String>>) = week.associate { (run, day) -> weekday(day) to run }
        val decided = data.safeObject(WeekDaysKey)
        val weeks = (old + new).mapNotNull { Mo2TrainingLoad.mondayOf(it.second) }.distinct().sorted()
            .filter { content(runsOf(it, old)) != content(runsOf(it, new)) }
            .map { monday ->
                val slots = strengthSlots()
                Mo2EditedWeek(
                    monday, byDay(runsOf(monday, old)), byDay(runsOf(monday, new)), strengthWeek(monday),
                    when {
                        !followsRuns -> strengthWeek(monday)
                        decided.has(monday) || monday == data.currentMonday() -> settledWeek(monday, plan = new, raceDay = raceDay).filterValues { it > 0 }
                        else -> arrange(monday, slots, moveRuns = false, plan = new, raceDay = raceDay).strength
                    },
                )
            }
        fun ahead(plan: List<Pair<RunningWorkout, String>>) = plan.filter { it.second >= data.dayKey() }
        fun kilometers(plan: List<Pair<RunningWorkout, String>>) = ahead(plan).sumOf { data.totalRunDistance(it.first) }
        return Mo2CycleEdit(from, weeks, ahead(old).size, ahead(new).size, kilometers(old), kilometers(new), dropped) { editor ->
            write(editor)
            // Semana com dias ja decididos acompanha a mudanca; as outras se arranjam na leitura.
            saveStrengthWeeks(editor, weeks.filter { followsRuns && (decided.has(it.monday) || it.monday == data.currentMonday()) }
                .associate { week -> week.monday to data.plans.associate { it.id to (week.strengthAfter[it.id] ?: 0) } })
        }
    }

    private fun archive(editor: SharedPreferences.Editor) {
        val plan = data.runningPlan
        if (plan.isEmpty() || !data.hasRaceCycle()) return
        val old = data.safeArray(ArchiveKey)
        val items = (0 until old.length()).map(old::getJSONObject) + JSONObject()
            .put("name", prefs.getString("running_goal_title", null).orEmpty().ifBlank { "Prova" })
            .put("distanceKm", prefs.getString("running_plan_target_distance_km", null)?.toDoubleOrNull() ?: 0.0)
            .put("startDay", data.goalStartDay())
            .put("raceDay", data.goalRaceDay())
            .put("targetSeconds", prefs.getLong("running_goal_5k_seconds", 0L))
            .put("completed", plan.count(data::isRunWorkoutCompleted))
            .put("total", plan.size)
            .put("plan", planJson(plan.map { it.copy(scheduledDate = data.scheduledDayFor(it)) }))
        editor.putString(ArchiveKey, JSONArray(items.takeLast(MostArchived)).toString())
    }

    fun past(): List<Mo2PastCycle> {
        val items = data.safeArray(ArchiveKey)
        return (0 until items.length()).map(items::getJSONObject).map {
            Mo2PastCycle(
                it.optString("name"), it.optDouble("distanceKm", 0.0), it.optString("raceDay"),
                it.optLong("targetSeconds"), it.optInt("completed"), it.optInt("total"),
            )
        }.reversed()
    }

    private fun encode(request: Mo2CycleRequest) = JSONObject()
        .put("id", request.id).put("startDay", request.startDay).put("raceDay", request.raceDay)
        .put("distanceKm", request.distanceKm).put("targetSeconds", request.targetSeconds)
        .put("runDays", JSONArray(request.runDays.sorted())).put("longDay", request.longDay)
        .put("longestKm", request.longestKm).put("weeklyKm", request.weeklyKm).put("fiveKmSeconds", request.fiveKmSeconds)
        .put("previousRaceDay", request.previousRaceDay ?: "").put("previousRaceKm", request.previousRaceKm)
        .put("laterRaceDay", request.laterRaceDay ?: "").put("laterRaceKm", request.laterRaceKm)
        .put("tests", request.tests).put("testSoon", request.testSoon).put("paceDay", request.paceDay ?: "")

    private fun decode(item: JSONObject): Mo2CycleRequest {
        val days = item.getJSONArray("runDays")
        return Mo2CycleRequest(
            item.getString("id"), item.getString("startDay"), item.getString("raceDay"), item.getDouble("distanceKm"),
            item.getLong("targetSeconds"), (0 until days.length()).map(days::getInt).toSet(), item.getInt("longDay"),
            item.getDouble("longestKm"), item.getDouble("weeklyKm"), item.getLong("fiveKmSeconds"),
            item.optString("previousRaceDay").ifBlank { null }, item.optDouble("previousRaceKm", 0.0),
            item.optString("laterRaceDay").ifBlank { null }, item.optDouble("laterRaceKm", 0.0),
            item.optBoolean("tests"), item.optBoolean("testSoon"), item.optString("paceDay").ifBlank { null },
        )
    }

    private fun encodeTuneUps(tuneUps: List<Mo2TuneUp>) = JSONArray(tuneUps.map { tuneUp ->
        JSONObject().put("day", tuneUp.race.day).put("distanceKm", tuneUp.race.distanceKm).put("targetSeconds", tuneUp.race.targetSeconds)
            .put("name", tuneUp.race.name).put("runId", tuneUp.runId).put("replaced", planJson(tuneUp.replaced))
            .put("addedIds", JSONArray(tuneUp.addedIds))
    })

    private fun decodeTuneUps(items: JSONArray): List<Mo2TuneUp> = (0 until items.length()).map(items::getJSONObject).map { item ->
        val added = item.getJSONArray("addedIds")
        Mo2TuneUp(
            Mo2CycleRace(item.getString("day"), item.getDouble("distanceKm"), item.getLong("targetSeconds"), item.optString("name"), main = false),
            item.getString("runId"), data.runningPlanFrom(item.getJSONArray("replaced")), (0 until added.length()).map(added::getString),
        )
    }

    private fun weekday(day: String): Int = Mo2Days.parse(day)?.dayOfWeek?.value ?: 1

    companion object {
        const val FollowKey = "strength_follow_runs"
        const val WeekDaysKey = "strength_week_days"
        const val NextKey = "running_cycle_next"
        const val CurrentKey = "running_cycle_current"
        const val TuneUpsKey = "running_cycle_tune_ups"
        const val TestsKey = "running_cycle_tests"
        const val PaceDismissedKey = "running_pace_dismissed"
        const val MissedDismissedKey = "running_missed_dismissed"
        private const val LeastPaceChange = 0.015
        private const val LeastMissedWeeks = 2
        const val PreviousRaceKey = "running_previous_race_day"
        const val ArchiveKey = "running_cycle_archive"
        const val DefaultFiveKmSeconds = 2_100L
        val FiveKmRange = 900L..3_600L
        private const val MostArchived = 6

        /**
         * Treinos de pernas pelo nome; sem nenhum nome claro, pela figura escolhida para o treino.
         * "Posterior" sozinho nao conta: pode ser o deltoide, em um treino de costas.
         */
        fun legPlans(plans: List<WorkoutPlan>): Set<Int> {
            val words = Regex("perna|inferiores|quadr[ií]ceps|posterior(es)? d[ae] coxa|gl[uú]teo|panturrilha|\\bleg", RegexOption.IGNORE_CASE)
            val named = plans.indices.filter { words.containsMatchIn(plans[it].title + " " + plans[it].focus) }
            return named.ifEmpty { plans.indices.filter { plans[it].homeCardKey == Mo2WorkoutHomeCard.Legs } }.toSet()
        }

        fun planJson(plan: List<RunningWorkout>): JSONArray = JSONArray(plan.map { run ->
            JSONObject()
                .put("id", run.id).put("week", run.week).put("dayIndex", run.dayIndex).put("title", run.title)
                .put("focus", run.focus).put("description", run.description).put("scheduledDate", run.scheduledDate)
                .put("cycleId", run.cycleId).put("isRace", run.isRace).put("isTuneUp", run.isTuneUp)
                .put("stages", JSONArray(run.stages.map { stage ->
                    JSONObject().put("title", stage.title).put("distanceKm", stage.distanceKm)
                        .put("speedKmh", stage.speedKmh).put("note", stage.note)
                }))
        })
    }
}
