package br.com.mo2log.mobile

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** De onde o ciclo parte: o que a pessoa corre hoje, ou o que tera corrido ate a prova atual. */
data class Mo2CycleBaseline(val longestKm: Double, val weeklyKm: Double, val fiveKmSeconds: Long, val source: Mo2RaceEvidence?)

/** Ciclo pronto que espera a prova atual passar. */
data class Mo2NextCycle(val name: String, val request: Mo2CycleRequest, val workouts: List<RunningWorkout>)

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
            prefs.getString("running_plan_race_day", null),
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
        data.runningPlan.map { it to (moved[it.id] ?: data.scheduledDayFor(it)) }
            .filter { Mo2TrainingLoad.mondayOf(it.second) == monday }
            .sortedBy { it.second }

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
    ): Mo2ArrangedWeek {
        val overrides = data.safeObject("running_schedule_overrides")
        val runs = slots(runsOf(monday, moved)) { run -> overrides.has(run.id) || data.isRunWorkoutCompleted(run) }
        val nextMonday = slots(runsOf(data.addDays(monday, 7), moved)) { true }.firstOrNull { it.day == 1 }?.kind
        val race = if (data.hasRaceCycle()) data.signedDaysBetween(monday, data.goalRaceDay())?.toInt()?.plus(1)?.takeIf { it in -1..10 } else null
        return Mo2WeekArranger.arrange(runs, strength, moveRuns, race, nextMonday, firstDay)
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

    private fun settledWeek(monday: String, moved: Map<String, String> = emptyMap()): Map<String, Int> {
        val now = strengthWeek(monday)
        val firstDay = if (monday == data.currentMonday()) data.todayWeekday() else 1
        val slots = strengthSlots().map { slot ->
            val day = now[slot.id] ?: slot.day
            slot.copy(day = day, fixed = day < firstDay || (monday == data.currentMonday() && isDone(slot.id, monday)))
        }
        val days = arrange(monday, slots, moveRuns = false, moved = moved, firstDay = firstDay).strength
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

    fun baseline(): Mo2CycleBaseline {
        val start = nextStartDay()
        val today = data.dayKey()
        val logs = data.readRunLogs()
        val done = (0 until logs.length()).map(logs::getJSONObject)
            .map { it.optString("day") to (it.optDouble("distance", 0.0).takeIf(Double::isFinite) ?: 0.0) }
        // Ate a prova atual valem tambem os treinos que ainda vem pela frente.
        val ahead = if (start == today) emptyList() else data.runningPlan
            .filterNot(data::isRunWorkoutCompleted)
            .map { data.scheduledDayFor(it) to data.totalRunDistance(it) }
            .filter { it.first >= today }
        val recent = (done + ahead).filter { it.first >= data.addDays(start, -30) && it.first <= start }
        val longest = recent.maxOfOrNull { it.second } ?: 0.0
        val weekly = recent.groupBy { Mo2TrainingLoad.mondayOf(it.first) }.values.maxOfOrNull { week -> week.sumOf { it.second } } ?: 0.0
        val forecast = Mo2RaceForecastRules.forecast(data.raceEvidence(), today, 5.0)
        val easy = data.runningPlan.filterNot { it.isRace }.mapNotNull { it.stages.singleOrNull()?.speedKmh }.sorted()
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
        val runs = data.runningPlan.filterNot { it.isRace }
        val days = runs.map { weekday(data.scheduledDayFor(it)) }.groupingBy { it }.eachCount()
            .filterValues { it * 3 >= data.runningPlanWeekCount() }.keys
        val longDay = runs.groupBy { it.week }.values.mapNotNull { week -> week.maxByOrNull(data::totalRunDistance) }
            .groupingBy { weekday(data.scheduledDayFor(it)) }.eachCount().maxByOrNull { it.value }?.key
        if (days.size !in Mo2CyclePlanner.MinimumRunDays..Mo2CyclePlanner.MostRunDays) return setOf(2, 4, 7) to 7
        return days.toSet() to (longDay?.takeIf { it in days } ?: days.max())
    }

    private var nextRead: Pair<String, Mo2NextCycle?>? = null

    fun next(): Mo2NextCycle? {
        val raw = prefs.getString(NextKey, null) ?: return null
        nextRead?.let { (known, cycle) -> if (known == raw) return cycle }
        return runCatching {
            val item = JSONObject(raw)
            Mo2NextCycle(item.getString("name"), decode(item.getJSONObject("request")), data.runningPlanFrom(item.getJSONArray("plan")))
        }.getOrNull().also { nextRead = raw to it }
    }

    /** Troca o plano ja, ou guarda o ciclo para depois da prova atual. */
    fun save(plan: Mo2CyclePlan, name: String) {
        val editor = prefs.edit()
        if (plan.request.startDay > data.dayKey()) {
            editor.putString(NextKey, JSONObject()
                .put("name", name).put("request", encode(plan.request)).put("plan", planJson(plan.workouts)).toString())
            editor.apply()
        } else {
            start(editor, Mo2NextCycle(name, plan.request, plan.workouts))
        }
    }

    fun dropNext() = prefs.edit().remove(NextKey).apply()

    /** Comeca o ciclo guardado quando o dia chega. Nunca durante uma corrida, nem antes de a prova atual passar. */
    fun startDue(): Boolean {
        if (!prefs.contains(NextKey) || prefs.getString("running_active_id", "").orEmpty().isNotBlank()) return false
        val next = next() ?: return false
        if (next.request.startDay > data.dayKey() || waitsForRace()) return false
        start(prefs.edit(), next)
        startedNow = true
        return true
    }

    private var startedNow = false

    /** Verdadeiro uma vez depois da troca, mesmo que ela tenha acontecido antes de a tela abrir. */
    fun takeStarted(): Boolean = startedNow.also { startedNow = false }

    /** A prova atual mudou de data: refaz o ciclo guardado a partir dela. Falso quando nao cabe mais. */
    fun refitNext(): Boolean {
        val next = next() ?: return true
        val start = nextStartDay()
        if ((data.signedDaysBetween(start, next.request.raceDay) ?: 0L) < Mo2CyclePlanner.MinimumDays) return false
        val request = next.request.copy(startDay = start, previousRaceDay = data.goalRaceDay().takeIf { data.hasRaceCycle() })
        save(Mo2CyclePlanner.build(request, strengthSlots()), next.name)
        return true
    }

    private fun start(editor: SharedPreferences.Editor, cycle: Mo2NextCycle) {
        val request = cycle.request
        archive(editor)
        listOf(
            NextKey, WeekDaysKey, Mo2TrainingData.RACE_PACE_KEY, "active_plan_preset", "running_schedule_overrides",
            "running_goal_schedule_shift_days", "running_adjusted_week", "running_race_pace_dismissed", "running_plan_expanded_week",
            "training_light_weeks", "light_weeks_answered", "selected_run_id",
        ).forEach(editor::remove)
        editor
            .putBoolean(FollowKey, true)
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

    private fun decode(item: JSONObject): Mo2CycleRequest {
        val days = item.getJSONArray("runDays")
        return Mo2CycleRequest(
            item.getString("id"), item.getString("startDay"), item.getString("raceDay"), item.getDouble("distanceKm"),
            item.getLong("targetSeconds"), (0 until days.length()).map(days::getInt).toSet(), item.getInt("longDay"),
            item.getDouble("longestKm"), item.getDouble("weeklyKm"), item.getLong("fiveKmSeconds"),
            item.optString("previousRaceDay").ifBlank { null }, item.optDouble("previousRaceKm", 0.0),
        )
    }

    private fun weekday(day: String): Int = Mo2Days.parse(day)?.dayOfWeek?.value ?: 1

    companion object {
        const val FollowKey = "strength_follow_runs"
        const val WeekDaysKey = "strength_week_days"
        const val NextKey = "running_cycle_next"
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
                .put("cycleId", run.cycleId).put("isRace", run.isRace)
                .put("stages", JSONArray(run.stages.map { stage ->
                    JSONObject().put("title", stage.title).put("distanceKm", stage.distanceKm)
                        .put("speedKmh", stage.speedKmh).put("note", stage.note)
                }))
        })
    }
}
