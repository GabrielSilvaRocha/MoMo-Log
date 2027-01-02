package br.com.mo2log.mobile

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Plano, catalogo, registros e contas do treino, lidos das preferencias.
 * Nao conhece telas: serve ao celular com ou sem o app aberto.
 */
open class Mo2TrainingData(
    val prefs: SharedPreferences,
    private val readCatalog: () -> String,
    val now: () -> Long = System::currentTimeMillis,
) {
    var selectedPlanIndex = 0
    var selectedExerciseIndex = 0
    var selectedRunId = ""

    val combiningMarksRegex = "\\p{Mn}+".toRegex()
    val nonAlphaNumericRegex = "[^a-z0-9]+".toRegex()

    val plans: List<WorkoutPlan>
        get() {
            // Lido dezenas de vezes por tela: so remonta quando o plano salvo ou o catalogo mudam.
            val key = Pair(prefs.getString("custom_workout_plans", null), catalog)
            plansCache?.let { (cachedKey, cached) ->
                if (cachedKey.second === key.second && cachedKey.first == key.first) return cached
            }
            return resolveWorkoutPlanCatalogLinks(buildWorkoutPlans()).also { plansCache = Pair(key, it) }
        }

    var plansCache: Pair<Pair<String?, List<CatalogExercise>>, List<WorkoutPlan>>? = null
    @Volatile
    var catalogCache: List<CatalogExercise>? = null
    var catalogCurrentNamesCache: Map<String, String>? = null
    val catalogQueryTokensCache = ConcurrentHashMap<String, List<String>>()
    val catalogSearchIndexCache = ConcurrentHashMap<String, String>()
    val catalogNameIndexCache = ConcurrentHashMap<String, String>()
    val catalogMatchCache = ConcurrentHashMap<String, CatalogExercise>()
    val catalogMatchMissCache = ConcurrentHashMap.newKeySet<String>()

    val catalog: List<CatalogExercise>
        get() = catalogCache ?: loadExerciseCatalog().also { loaded ->
            catalogCache = loaded
            resetCatalogDerivedCaches()
        }

    val runningPlan: List<RunningWorkout>
        get() {
            val key = listOf(
                "custom_running_plan", "running_speed_offset", "running_distance_scale", RACE_PACE_KEY,
                "running_schedule_overrides", "running_plan_start_day",
            )
                .map { name -> prefs.getString(name, null) } + prefs.getInt("running_goal_schedule_shift_days", 0).toString()
            runningPlanCache?.let { (cachedKey, cached) -> if (cachedKey == key) return cached }
            return buildRunningPlan().also { runningPlanCache = Pair(key, it) }
        }

    var runningPlanCache: Pair<List<String?>, List<RunningWorkout>>? = null

    fun workoutFocusText(focus: String): String {
        val prefix = focus.substringBefore(" - ", "")
        val isLegacyDay = weekdayNames().any { day -> normalized(day) == normalized(prefix) }
        return if (isLegacyDay) focus.substringAfter(" - ").trim() else focus.trim()
    }

    fun workoutPlanSubtitle(plan: WorkoutPlan, planIndex: Int): String {
        val focus = workoutFocusText(plan.focus).ifBlank { "Foco do treino" }
        return weekdayNames()[strengthDay(plan, planIndex) - 1] + " - " + focus
    }

    fun estimateStrengthSessionSeconds(day: String, planTitle: String): Long {
        val times = mutableListOf<Int>()
        var setCount = 0
        val logs = readSetLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("day") != day || item.optString("plan", "Treino") != planTitle) continue
            setCount += 1
            val parts = item.optString("time").split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()
            val minute = parts.getOrNull(1)?.toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) times.add(hour * 60 + minute)
        }
        if (setCount <= 0) return 0L
        val measured = if (times.size >= 2) ((times.maxOrNull()!! - times.minOrNull()!!).coerceAtLeast(0) * 60L) else 0L
        val estimated = setCount * 120L
        return max(measured + 60L, estimated).coerceAtMost(4L * 3600L)
    }

    fun weekdayNames(): List<String> = listOf(
        "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo",
    )

    fun workoutPlanDayIndex(plan: WorkoutPlan, planIndex: Int): Int {
        return Mo2PersonalPlanRules.resolveWorkoutDay(plan.dayIndex, plan.focus, planIndex)
    }

    val cycles = Mo2CycleStore(this)

    /** Dia do treino nesta semana. Com a musculacao seguindo a corrida, pode ser outro que o do plano. */
    fun strengthDay(plan: WorkoutPlan, planIndex: Int): Int =
        cycles.strengthWeek(currentMonday())[plan.id] ?: workoutPlanDayIndex(plan, planIndex)

    /** Falso quando a semana de corrida nao deixou dia livre para este treino. */
    fun hasStrengthThisWeek(plan: WorkoutPlan): Boolean = plan.id in cycles.strengthWeek(currentMonday())

    fun currentMonday(): String = Mo2TrainingLoad.mondayOf(dayKey()) ?: dayKey()

    fun readinessStatus(): String {
        if (prefs.getString("readiness_day", "") != dayKey()) return ""
        return prefs.getString("readiness_status", "") ?: ""
    }

    fun loadExerciseCatalog(): List<CatalogExercise> {
        return try {
            val raw = readCatalog()
            val array = JSONArray(raw)
            val overrides = safeObject("catalog_exercise_overrides")
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val base = CatalogExercise(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    slug = item.optString("slug"),
                    muscle = item.optString("muscle"),
                    subgroup = item.optString("subgroup"),
                    movement = item.optString("movement"),
                    type = item.optString("type"),
                    level = item.optString("level"),
                    primary = item.optString("primary"),
                    secondary = item.optString("secondary"),
                    equipment = item.optString("equipment"),
                    targets = jsonStringList(item.optJSONArray("targets")),
                    description = item.optString("description"),
                    technicalCare = item.optString("technicalCare"),
                    source = item.optString("source"),
                    sourceId = item.optString("sourceId"),
                    status = item.optString("status"),
                    review = item.optString("review"),
                    links = jsonStringList(item.optJSONArray("links")),
                    mediaNote = item.optString("mediaNote"),
                    aliases = jsonStringList(item.optJSONArray("aliases")),
                    mergedIds = jsonStringList(item.optJSONArray("mergedIds")),
                )
                applyCatalogExerciseOverride(base, overrides.optJSONObject(base.id))
            }.filter { it.name.isNotBlank() && it.muscle.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun resetCatalogDerivedCaches() {
        catalogCurrentNamesCache = null
        catalogQueryTokensCache.clear()
        catalogSearchIndexCache.clear()
        catalogNameIndexCache.clear()
        catalogMatchCache.clear()
        catalogMatchMissCache.clear()
    }

    fun applyCatalogExerciseOverride(base: CatalogExercise, override: JSONObject?): CatalogExercise {
        if (override == null) return base
        val customized = base.copy(
            name = override.optString("name", base.name).ifBlank { base.name },
            description = if (override.has("description")) override.optString("description") else base.description,
            links = if (override.has("links")) {
                Mo2PersonalPlanRules.replaceRetiredMediaLinks(
                    jsonStringList(override.optJSONArray("links")),
                    base.links,
                )
            } else {
                base.links
            },
        )
        return if (customized.links == base.links) customized else customized.copy(mediaNote = "")
    }

    fun jsonStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optString(index).takeIf { it.isNotBlank() }
        }
    }

    fun catalogMatchForWorkoutExercise(exercise: ExercisePlan): CatalogExercise? {
        exercise.catalogExerciseId?.let { id ->
            catalog.firstOrNull { it.id == id }?.let { return it }
        }
        return catalogMatchForWorkoutExercise(exercise.name)
    }

    fun catalogMatchForWorkoutExercise(name: String): CatalogExercise? {
        val cacheKey = normalized(name)
        catalogMatchCache[cacheKey]?.let { return it }
        if (cacheKey in catalogMatchMissCache) return null

        val hidden = hiddenCatalogIds()
        val available = catalog.filter { !hidden.contains(it.id) }
        val aliases = workoutCatalogAliases(name)
        val matched = bestCatalogMatch(aliases, available.filter { it.links.isNotEmpty() })
            ?: bestCatalogMatch(aliases, available)
        if (matched == null) {
            catalogMatchMissCache.add(cacheKey)
        } else {
            catalogMatchCache[cacheKey] = matched
        }
        return matched
    }

    fun bestCatalogMatch(aliases: List<String>, candidates: List<CatalogExercise>): CatalogExercise? {
        var best: CatalogExercise? = null
        var bestScore = 0
        aliases.forEach { alias ->
            val aliasNorm = normalized(alias)
            val tokens = aliasNorm.split(" ").filter { it.length > 2 && it !in listOf("com", "para", "sem") }
            candidates.forEach { candidate ->
                val nameNorm = catalogNameIndexCache.getOrPut(candidate.id) {
                    normalized(candidate.name)
                }
                val haystack = catalogSearchIndexCache.getOrPut(candidate.id) {
                    normalized(listOf(
                        candidate.name,
                        candidate.slug,
                        candidate.muscle,
                        candidate.subgroup,
                        candidate.primary,
                        candidate.secondary,
                        candidate.equipment,
                        candidate.movement,
                        candidate.aliases.joinToString(" "),
                    ).joinToString(" "))
                }
                var score = 0
                if (nameNorm == aliasNorm) score += 120
                if (nameNorm.contains(aliasNorm) || aliasNorm.contains(nameNorm)) score += 70
                score += tokens.count { haystack.contains(it) } * 14
                if (candidate.links.isNotEmpty()) score += 4
                if (score > bestScore) {
                    bestScore = score
                    best = candidate
                }
            }
        }
        return best.takeIf { bestScore >= 28 }
    }

    fun workoutCatalogAliases(name: String): List<String> {
        val key = normalized(name)
        val manual = mapOf(
            normalized("Supino reto ou máquina peitoral") to listOf("Supino reto na máquina", "Supino reto com barra", "Supino reto com halteres"),
            normalized("Supino reto") to listOf("Supino reto com barra", "Supino reto com halteres", "Supino reto na máquina"),
            normalized("Máquina peitoral") to listOf("Supino reto na máquina"),
            normalized("Supino máquina") to listOf("Supino reto na máquina", "Supino reto com barra"),
            normalized("Supino inclinado com halteres") to listOf("Supino inclinado com halteres", "Supino inclinado com barra", "Supino inclinado na máquina"),
            normalized("Desenvolvimento de ombros") to listOf("Desenvolvimento na máquina", "Desenvolvimento com halteres", "Desenvolvimento militar com barra"),
            normalized("Elevação lateral") to listOf("Elevação lateral com halteres", "Elevação lateral na máquina", "Elevação lateral na polia"),
            normalized("Tríceps corda") to listOf("Tríceps corda na polia", "Tríceps barra reta na polia"),
            normalized("Prancha") to listOf("Prancha frontal", "Prancha com toque no ombro", "Prancha lateral"),
            normalized("Puxada frente") to listOf("Puxada frente pegada aberta", "Puxada alta com triângulo", "Puxada articulada na máquina"),
            normalized("Puxada ou remada") to listOf("Puxada frente pegada aberta", "Remada baixa com triângulo", "Remada na máquina pegada neutra"),
            normalized("Remada baixa") to listOf("Remada baixa com triângulo", "Remada baixa com barra reta", "Remada na máquina pegada neutra"),
            normalized("Remada unilateral") to listOf("Remada unilateral com halter", "Remada baixa unilateral"),
            normalized("Face pull") to listOf("Face pull", "Crucifixo inverso na polia", "Remada para deltoide posterior na polia"),
            normalized("Rosca direta") to listOf("Rosca direta com barra reta", "Rosca direta com barra W", "Rosca direta com halteres"),
            normalized("Rosca martelo") to listOf("Rosca martelo com halteres", "Rosca martelo na corda", "Rosca martelo cruzada"),
            normalized("Leg press") to listOf("Leg press 45", "Leg press horizontal", "Leg press vertical"),
            normalized("Leg press leve") to listOf("Leg press 45", "Leg press horizontal", "Leg press vertical"),
            normalized("Agachamento livre ou guiado") to listOf("Agachamento livre com barra", "Agachamento no Smith", "Agachamento hack"),
            normalized("Agachamento livre") to listOf("Agachamento livre com barra", "Agachamento frontal", "Agachamento goblet"),
            normalized("Agachamento guiado") to listOf("Agachamento no Smith"),
            normalized("Agachamento no Smith") to listOf("Agachamento no Smith"),
            normalized("Cadeira extensora") to listOf("Cadeira extensora bilateral", "Cadeira extensora unilateral"),
            normalized("Mesa flexora") to listOf("Mesa flexora", "Cadeira flexora", "Flexora unilateral"),
            normalized("Stiff") to listOf("Stiff com barra", "Stiff com halteres", "Levantamento terra romeno"),
            normalized("Panturrilha") to listOf("Panturrilha em pé na máquina", "Panturrilha no leg press", "Panturrilha sentada na máquina"),
            normalized("Panturrilha sentado") to listOf("Panturrilha sentada na máquina", "Panturrilha sentada com halteres"),
            normalized("Abdominal na polia") to listOf("Abdominal crunch na polia", "Abdominal crunch na máquina", "Abdominal crunch no solo"),
            normalized("Abdominal ou prancha") to listOf("Abdominal crunch no solo", "Prancha frontal", "Abdominal remador"),
            normalized("Mobilidade final") to listOf("Bird dog", "Dead bug", "Pallof press"),
        )

        val aliases = mutableListOf<String>()
        aliases.addAll(manual[key].orEmpty())
        aliases.add(name)
        name.split(" ou ", ignoreCase = true).map { it.trim() }.filter { it.length > 3 }.forEach { aliases.add(it) }
        return aliases.distinctBy { normalized(it) }
    }

    fun normalized(text: String): String {
        return Normalizer.normalize(text.lowercase(Locale("pt", "BR")), Normalizer.Form.NFD)
            .replace(combiningMarksRegex, "")
            .replace(nonAlphaNumericRegex, " ")
            .trim()
    }

    fun plannedSetKey(): String {
        return plannedSetKey(
            dayKey(),
            currentPlan().id,
            persistedExerciseIndex(currentPlan(), selectedExerciseIndex),
        )
    }

    fun plannedSetKey(day: String, planId: String, exerciseIndex: Int): String {
        return "planned_sets_" + day + "_" + planId + "_" + exerciseIndex
    }

    fun plannedSetsForCurrentExercise(): JSONArray {
        return plannedSetsForExercise(selectedExerciseIndex)
    }

    fun plannedSetsForExercise(exerciseIndex: Int): JSONArray {
        val plan = currentPlan()
        val safeIndex = exerciseIndex.coerceIn(plan.exercises.indices)
        val exercise = plan.exercises[safeIndex]
        val key = plannedSetKey(dayKey(), plan.id, persistedExerciseIndex(plan, safeIndex))
        val stored = safeArray(key)
        if (stored.length() > 0) return stored

        val defaults = JSONArray()
        val level = todayLoadLevel()
        val count = startSetCountFor(exercise, level)
        val loads = List(count) { startLoadFor(exercise, it) }
        val goals = repGoalsFor(exercise, loads)
        for (index in 0 until count) {
            defaults.put(newPlannedSet(loads[index], goals[index]).also { applyLoadLevel(exercise, it, level) })
        }
        prefs.edit().putString(key, defaults.toString()).apply()
        return defaults
    }

    fun plannedSetLogIds(): Set<String> {
        val sets = plannedSetsForCurrentExercise()
        return (0 until sets.length()).map { sets.getJSONObject(it).optString("log_id") }.filter(String::isNotBlank).toSet()
    }

    fun reserveRepsFor(logIds: Set<String>): Int? {
        val logs = readSetLogs()
        return (0 until logs.length()).map(logs::getJSONObject)
            .lastOrNull { it.optString("id") in logIds && it.optBoolean("effort_informed", false) }
            ?.optInt("rir", -1)?.takeIf { it >= 0 }
    }

    fun countDonePlannedSets(sets: JSONArray): Int {
        var count = 0
        for (i in 0 until sets.length()) {
            if (sets.getJSONObject(i).optBoolean("done", false)) count += 1
        }
        return count
    }

    fun isExerciseCompleted(exerciseIndex: Int): Boolean {
        val sets = plannedSetsForExercise(exerciseIndex)
        return sets.length() > 0 && countDonePlannedSets(sets) >= sets.length()
    }

    fun completedExerciseCount(): Int {
        return currentPlan().exercises.indices.count { exerciseIndex -> isExerciseCompleted(exerciseIndex) }
    }

    fun firstIncompleteExerciseIndex(excludeCurrent: Boolean = false): Int? {
        return currentPlan().exercises.indices.firstOrNull { exerciseIndex ->
            (!excludeCurrent || exerciseIndex != selectedExerciseIndex) && !isExerciseCompleted(exerciseIndex)
        }
    }

    fun currentStrengthSessionCompletion(): JSONObject? {
        val plan = currentPlan()
        val sessions = readStrengthSessions()
        val index = findStrengthSessionIndex(sessions, dayKey(), plan.id, plan.title)
        return if (index >= 0) sessions.getJSONObject(index) else null
    }

    fun findStrengthSessionIndex(sessions: JSONArray, day: String, planId: String, planTitle: String): Int {
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            val samePlan = item.optString("plan_id") == planId || item.optString("plan_title") == planTitle
            if (item.optString("day") == day && samePlan && item.optString("status", "completed") == "completed") return index
        }
        return -1
    }

    fun jsonStringArray(values: List<String>): JSONArray {
        val array = JSONArray()
        values.forEach { value -> array.put(value) }
        return array
    }

    fun defaultSetCountFor(target: String): Int {
        val first = Regex("(\\d+)").find(target)?.value?.toIntOrNull() ?: 3
        return first.coerceIn(1, 8)
    }

    fun defaultRepsFor(target: String): String {
        val afterX = Regex("[xX]\\s*(\\d+)").find(target)?.groupValues?.getOrNull(1)
        if (!afterX.isNullOrBlank()) return afterX
        return if (target.contains("s", ignoreCase = true)) "10" else "10"
    }

    fun targetRepBounds(target: String): Pair<Int, Int> {
        val match = Regex("[xX]\\s*(\\d+)(?:\\s*-\\s*(\\d+))?").find(target)
        val first = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: defaultRepsFor(target).toIntOrNull() ?: 10
        val second = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: first
        return Pair(first.coerceAtLeast(1), second.coerceAtLeast(first))
    }

    /** Esforco que a pessoa informou, sem o valor fixo que versoes antigas gravavam. */
    fun reportedRpe(item: JSONObject): Double? = Mo2LoadProgression.reportedRpe(
        notes = item.optString("notes"),
        reserveReps = item.optInt("rir", -1).takeIf { it >= 0 },
        rpe = item.optDouble("rpe", Double.NaN).takeIf { it.isFinite() },
        informed = item.optBoolean("effort_informed", false),
    )

    /** Series do ultimo treino antes de hoje, na ordem em que foram feitas. */
    fun previousSetsFor(exercise: String): List<Mo2LoadSet> {
        val today = dayKey()
        val logs = readSetLogs()
        val past = (0 until logs.length()).map(logs::getJSONObject)
            .filter { it.optString("exercise") == exercise && it.optString("day") < today }
        val usable = past.filterNot { it.optBoolean("reduced_day", false) }.ifEmpty { past }
        val lastDay = usable.lastOrNull()?.optString("day") ?: return emptyList()
        return usable.filter { it.optString("day") == lastDay }
            .map { Mo2LoadSet(Mo2ProgressEngine.finiteOrZero(it.optDouble("load")), it.optInt("reps"), reportedRpe(it)) }
    }

    /** Dias desde o ultimo treino com este exercicio, sem contar hoje. */
    fun daysAwayFrom(exercise: String): Long? {
        val today = dayKey()
        val logs = readSetLogs()
        val last = (0 until logs.length()).map(logs::getJSONObject)
            .filter { it.optString("exercise") == exercise }
            .map { it.optString("day") }
            .filter { it < today }
            .maxOrNull() ?: return null
        return signedDaysBetween(last, today)
    }

    fun comebackLevelFor(exercise: String): Mo2LoadLevel? = Mo2LoadProgression.comebackLevel(daysAwayFrom(exercise))

    /** Na volta de uma pausa o exercicio abre com uma serie a menos, sem passar de tres para duas. */
    fun startSetCountFor(exercise: ExercisePlan, level: Mo2LoadLevel = todayLoadLevel()): Int {
        val planned = defaultSetCountFor(exercise.target)
        if (level != Mo2LoadLevel.Normal || comebackLevelFor(exercise.name) == null) return planned
        return Mo2TrainingLoad.sets(planned, Mo2LoadLevel.Tired).coerceAtLeast(minOf(planned, Mo2TrainingLoad.PlanMinimumSets))
    }

    /** Carga com que a serie abre: a ultima usada. Se so as primeiras series tinham subido, cada uma repete a sua. */
    fun startLoadFor(exercise: ExercisePlan, index: Int): String {
        val previous = previousSetsFor(exercise.name)
        comebackLevelFor(exercise.name)?.let { level ->
            return loadInputText(reducedLoad(exercise, previous.maxOfOrNull { it.load } ?: 0.0, level))
        }
        if (Mo2LoadProgression.raisedSets(previous, usableWeightsFor(exercise), ::smartLoadStep) == 0) return lastLoadFor(exercise.name)
        return loadInputText((previous.getOrNull(index) ?: previous.last()).load)
    }

    /** Repeticoes de cada serie de hoje com as cargas de [loads]. Dia de treino reduzido fica no minimo da faixa. */
    fun repGoalsFor(exercise: ExercisePlan, loads: List<String>, level: Mo2LoadLevel = todayLoadLevel()): List<String> {
        val (low, high) = targetRepBounds(exercise.target)
        val normal = level == Mo2LoadLevel.Normal && comebackLevelFor(exercise.name) == null
        val previous = if (normal) previousSetsFor(exercise.name) else emptyList()
        val weights = usableWeightsFor(exercise)
        return Mo2LoadProgression.repGoals(previous, loads.map { it.replace(',', '.').toDoubleOrNull() ?: 0.0 }, low) { load ->
            Mo2LoadProgression.topReps(load, high, weights, ::smartLoadStep)
        }.map(Int::toString)
    }

    /** Pesos cadastrados, ou nulo para usar os passos padrao. */
    fun usableWeightsFor(exercise: ExercisePlan): List<Double>? = customAvailableWeightsFor(exercise)?.takeIf { it.isNotEmpty() }

    /** Series mais novas primeiro. Dias de treino reduzido so contam quando nao ha nenhum treino normal. */
    fun recentSetsForExercise(exercise: String, limit: Int): List<JSONObject> {
        val logs = readSetLogs()
        val all = (logs.length() - 1 downTo 0).asSequence()
            .map(logs::getJSONObject)
            .filter { it.optString("exercise") == exercise }
        return all.filterNot { it.optBoolean("reduced_day", false) }.take(limit).toList()
            .ifEmpty { all.take(limit).toList() }
    }

    fun smartLoadStep(load: Double): Double {
        return when {
            load <= 0.0 -> 0.0
            load < 12.0 -> 1.0
            load < 40.0 -> 2.5
            else -> 5.0
        }
    }

    fun loadInputText(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
    }

    fun exerciseWeightKey(exercise: ExercisePlan): String =
        exercise.catalogExerciseId?.let { "catalog:$it" } ?: normalized(exercise.name)

    fun customAvailableWeightsFor(exercise: ExercisePlan): List<Double>? {
        val map = readObject("exercise_available_weights")
        val key = exerciseWeightKey(exercise)
        val legacyKey = normalized(exercise.name)
        val storedKey = when {
            key.isNotBlank() && map.has(key) -> key
            legacyKey.isNotBlank() && map.has(legacyKey) -> legacyKey
            else -> return null
        }
        val values = map.optJSONArray(storedKey) ?: return emptyList()
        val result = mutableListOf<Double>()
        for (index in 0 until values.length()) {
            values.optDouble(index, Double.NaN).takeIf { value -> value.isFinite() }?.let { value -> result.add(value) }
        }
        return Mo2ProgressEngine.normalizeAvailableWeights(result)
    }

    private val arrayReads = ConcurrentHashMap<String, Pair<String, JSONArray>>()
    private val objectReads = ConcurrentHashMap<String, Pair<String, JSONObject>>()

    @Volatile
    private var setLogsRead: Triple<String, Map<String, String>, JSONArray>? = null

    /**
     * So para consultar: o mesmo texto salvo e lido uma vez, e nao a cada pergunta da tela.
     * Quem vai mudar e salvar usa [safeArray], que devolve uma copia propria.
     */
    private fun readArray(key: String): JSONArray {
        val raw = prefs.getString(key, null) ?: "[]"
        arrayReads[key]?.let { (known, value) -> if (known == raw) return value }
        return safeArray(key).also { arrayReads[key] = raw to it }
    }

    private fun readObject(key: String): JSONObject {
        val raw = prefs.getString(key, null) ?: "{}"
        objectReads[key]?.let { (known, value) -> if (known == raw) return value }
        return safeObject(key).also { objectReads[key] = raw to it }
    }

    /** Corridas so para consulta; para mudar, [runLogs]. */
    fun readRunLogs(): JSONArray = readArray("run_logs")

    /** Treinos concluidos so para consulta; para mudar, [strengthSessionLogs]. */
    fun readStrengthSessions(): JSONArray = readArray("strength_session_logs")

    /** Series so para consulta; para mudar, [allLogs]. */
    fun readSetLogs(): JSONArray {
        val raw = prefs.getString("set_logs", null) ?: "[]"
        setLogsRead?.let { (known, names, value) -> if (known == raw && names === catalogCurrentNamesCache) return value }
        val logs = allLogs()
        catalogCurrentNamesCache?.let { names -> setLogsRead = Triple(raw, names, logs) }
        return logs
    }

    /** Series de exercicios renomeados ou unidos aparecem com o nome atual, entao historico e recordes seguem juntos. */
    fun allLogs(): JSONArray {
        val logs = safeArray("set_logs")
        val currentNames = catalogCurrentNamesCache
            ?: Mo2ExercisePlanLinker.currentNamesByAlias(catalogIdentities()).also { catalogCurrentNamesCache = it }
        for (index in 0 until logs.length()) {
            val item = logs.optJSONObject(index) ?: continue
            currentNames[item.optString("exercise")]?.let { name -> item.put("exercise", name) }
        }
        return logs
    }

    fun runLogs(): JSONArray = safeArray("run_logs")

    fun strengthSessionLogs(): JSONArray = safeArray("strength_session_logs")

    fun safeArray(key: String): JSONArray {
        return try {
            JSONArray(prefs.getString(key, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
    }

    fun safeObject(key: String): JSONObject {
        return try {
            JSONObject(prefs.getString(key, "{}") ?: "{}")
        } catch (_: Exception) {
            JSONObject()
        }
    }

    fun hiddenCatalogIds(): MutableSet<String> {
        val ids = mutableSetOf<String>()
        val array = safeArray("hidden_catalog_ids")
        for (i in 0 until array.length()) {
            val id = array.optString(i)
            if (id.isNotBlank()) ids.add(id)
        }
        return ids
    }

    fun lastLoadFor(exercise: String): String {
        val value = recentSetsForExercise(exercise, 1).firstOrNull()?.optDouble("load") ?: return "0"
        return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    }

    fun lastSetFor(exercise: String): JSONObject? {
        val logs = readSetLogs()
        for (i in logs.length() - 1 downTo 0) {
            val item = logs.getJSONObject(i)
            if (item.optString("exercise") == exercise) return item
        }
        return null
    }

    fun customWorkoutPlans(): List<WorkoutPlan>? {
        val raw = prefs.getString("custom_workout_plans", null) ?: return null
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<WorkoutPlan>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val exercisesArray = item.optJSONArray("exercises") ?: JSONArray()
                val exercises = mutableListOf<ExercisePlan>()
                for (j in 0 until exercisesArray.length()) {
                    val exercise = exercisesArray.getJSONObject(j)
                    exercises.add(ExercisePlan(
                        name = exercise.optString("name").ifBlank { "Exercício" },
                        target = Mo2TrainingLoad.planTarget(exercise.optString("target").ifBlank { "3 x 10" }),
                        rest = exercise.optString("rest").ifBlank { "60s" },
                        notes = exercise.optString("notes").ifBlank { "Sem notas." },
                        catalogExerciseId = exercise.optString("catalogExerciseId")
                            .takeIf { it.isNotBlank() && it != "null" },
                    ))
                }
                result.add(WorkoutPlan(
                    id = item.optString("id").ifBlank { "custom-" + i },
                    title = item.optString("title").ifBlank { "Treino" },
                    focus = item.optString("focus").ifBlank { "Dia e foco" },
                    exercises = exercises.ifEmpty { listOf(ExercisePlan("Exercício", "3 x 10", "60s", "Sem notas.")) },
                    dayIndex = item.optInt("dayIndex", 0).takeIf { it in 1..7 }
                        ?: legacyWorkoutDayIndex(item.optString("focus"), i),
                    homeCardKey = Mo2WorkoutHomeCard.normalize(item.optString("homeCard"), i),
                ))
            }
            result.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    fun legacyWorkoutDayIndex(focus: String, planIndex: Int): Int {
        return Mo2PersonalPlanRules.resolveWorkoutDay(0, focus, planIndex)
    }

    /** Plano com o ritmo de prova nos longoes, se a pessoa aceitou. */
    fun buildRunningPlan(): List<RunningWorkout> {
        val plan = personalizedRunningPlan()
        val choice = Mo2RacePaceChoice.decode(prefs.getString(RACE_PACE_KEY, null)) ?: return plan
        return Mo2RacePaceLongRuns.apply(plan, choice, ::scheduledDayFor)
    }

    /** O plano como deve ser salvo, sem o ritmo de prova que entra so na leitura. */
    fun withoutRacePace(plan: List<RunningWorkout>): List<RunningWorkout> {
        val choice = Mo2RacePaceChoice.decode(prefs.getString(RACE_PACE_KEY, null)) ?: return plan
        val ids = Mo2RacePaceLongRuns.segments(personalizedRunningPlan(), choice, ::scheduledDayFor).keys
        return Mo2RacePaceLongRuns.undo(plan, choice, ids)
    }

    fun personalizedRunningPlan(basePlan: List<RunningWorkout> = customRunningPlan() ?: buildDefaultRunningPlan()): List<RunningWorkout> {
        return basePlan.map(Mo2RunIntervals::split).map { workout ->
            // A prova tem distancia e ritmo proprios; o ajuste do ciclo vale so para os treinos.
            if (workout.isFixed) workout else workout.copy(stages = workout.stages.map(::personalizedRunningStage))
        }
    }

    fun buildDefaultRunningPlan(): List<RunningWorkout> {
        return Mo2FiveKmPlan.runningWorkouts()
    }

    fun personalizedRunningStage(stage: RunningStage): RunningStage {
        val speedOffset = prefs.getString("running_speed_offset", "0.0")?.toDoubleOrNull() ?: 0.0
        val distanceScale = (prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0).coerceIn(0.60, 1.40)
        return stage.copy(
            distanceKm = roundKm(stage.distanceKm * distanceScale),
            speedKmh = roundSpeed((stage.speedKmh + speedOffset).coerceIn(4.0, 18.0)),
        )
    }

    fun customRunningPlan(): List<RunningWorkout>? {
        val raw = prefs.getString("custom_running_plan", null) ?: return null
        return try {
            runningPlanFrom(JSONArray(raw)).ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    fun runningPlanFrom(array: JSONArray): List<RunningWorkout> {
        val workouts = mutableListOf<RunningWorkout>()
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val stagesJson = item.optJSONArray("stages") ?: JSONArray()
            val stages = mutableListOf<RunningStage>()
            for (stageIndex in 0 until stagesJson.length()) {
                val stage = stagesJson.getJSONObject(stageIndex)
                val distance = stage.optDouble("distanceKm", 0.0)
                val speed = stage.optDouble("speedKmh", 0.0)
                if (distance > 0.0 && speed > 0.0) {
                    stages.add(RunningStage(
                        title = stage.optString("title").ifBlank { "Etapa " + (stageIndex + 1) },
                        distanceKm = distance,
                        speedKmh = speed,
                        note = stage.optString("note"),
                    ))
                }
            }
            val dayIndex = item.optInt("dayIndex", 1).coerceIn(1, 7)
            workouts.add(RunningWorkout(
                id = item.optString("id").ifBlank { "custom-run-" + index },
                week = item.optInt("week", 1).coerceIn(1, Mo2PersonalPlanRules.MaxRunningPlanWeeks),
                dayName = weekdayNames()[dayIndex - 1],
                dayIndex = dayIndex,
                title = item.optString("title").ifBlank { "Corrida" },
                focus = item.optString("focus").ifBlank { "Treino de corrida" },
                description = item.optString("description"),
                stages = stages.ifEmpty { listOf(RunningStage("Etapa", 1.0, 7.0, "")) },
                scheduledDate = item.optString("scheduledDate"),
                cycleId = item.optString("cycleId"),
                isRace = item.optBoolean("isRace", false),
                isTuneUp = item.optBoolean("isTuneUp", false),
            ))
        }
        val restoredWeeks = Mo2PersonalPlanRules.restoreCollapsedRunningWeeks(
            workouts.map { Mo2RunningWeekSlot(it.week, it.scheduledDate) },
        )
        return workouts.mapIndexed { index, workout -> workout.copy(week = restoredWeeks[index]) }
    }

    fun currentRunningWeekWorkouts(): List<RunningWorkout> {
        if (isRaceCycleCompleted()) return emptyList()
        val week = currentRunningPlanWeek()
        return runningPlan.filter { it.week == week }.ifEmpty { runningPlan.take(5) }.map(::dayRun)
    }

    /**
     * A corrida como deve ser feita: a de hoje segue o check-in, e a desta semana encurta quando faltaram treinos.
     * As outras, a prova e as ja feitas ficam como no plano.
     */
    fun dayRun(workout: RunningWorkout): RunningWorkout {
        runLogFor(workout.id)?.let { log ->
            val distance = totalRunDistance(workout)
            return Mo2TrainingLoad.shorten(workout, if (distance > 0.0) askedDistance(log, distance) / distance else 1.0)
        }
        // Parte sempre do plano, para uma corrida ja ajustada nao encolher de novo.
        val planned = runningWorkoutById(workout.id) ?: workout
        val share = returnShareFor(planned)
        val run = shortenedRun(planned, share)
        val readiness = runReadiness()
        return if (readiness.isBlank() || scheduledDayFor(planned) != dayKey()) run else Mo2TrainingLoad.run(run, readiness)
    }

    private fun runLogFor(workoutId: String): JSONObject? {
        val logs = readRunLogs()
        return (0 until logs.length()).map(logs::getJSONObject).firstOrNull { it.optString("run_workout_id") == workoutId }
    }

    /** Distancia pedida no dia: menor que a do plano quando a corrida foi encurtada pela volta ou pelo check-in. */
    private fun askedDistance(log: JSONObject, plannedKm: Double): Double =
        log.optDouble("target_distance_km", plannedKm).takeIf { it > 0.0 }?.coerceAtMost(plannedKm) ?: plannedKm

    /** Repeticoes tem tempo certo e quase nunca passam do limite; so corridas continuas encurtam. */
    private fun canShorten(workout: RunningWorkout): Boolean =
        !workout.isFixed && (!Mo2RunAdjustment.isQuality(workout) || workout.stages.last().title == Mo2RacePaceLongRuns.StageTitle)

    /** Parte da distancia planejada que cabe agora; 1 quando nada muda. */
    fun returnShareFor(workout: RunningWorkout): Double {
        val distance = totalRunDistance(workout)
        val daysAhead = signedDaysBetween(dayKey(), scheduledDayFor(workout)) ?: return 1.0
        if (!canShorten(workout) || distance <= 0.0 || daysAhead !in -6L..6L) return 1.0
        val longest = longestRecentRun() ?: return 1.0
        return Mo2TrainingLoad.returnDistance(distance, longest) / distance
    }

    /** Maior corrida dos ultimos 30 dias, zero se nao houve nenhuma; nulo para quem nunca registrou. */
    fun longestRecentRun(): Double? {
        val logs = readRunLogs()
        if (logs.length() == 0) return null
        val oldest = addDays(dayKey(), -30)
        return (0 until logs.length()).map(logs::getJSONObject)
            .filter { it.optString("day") >= oldest }
            .maxOfOrNull { it.optDouble("distance", 0.0).takeIf(Double::isFinite) ?: 0.0 } ?: 0.0
    }

    fun shortenedRun(workout: RunningWorkout, share: Double): RunningWorkout {
        if (share >= 1.0) return workout
        val longest = longestRecentRun() ?: 0.0
        val reason = if (longest > 0.0) "sua maior corrida em 30 dias foi de " + Mo2RaceForecastRules.distanceLabel(longest) else "você ficou 30 dias sem correr"
        val shorter = Mo2TrainingLoad.shorten(workout, share)
        return shorter.copy(
            description = ("Mais curta que os " + Mo2RaceForecastRules.distanceLabel(totalRunDistance(workout)) + " do plano, porque " + reason + ". " + workout.description).trim(),
        )
    }

    fun runReadiness(): String = if (isFullTrainingToday()) "" else readinessStatus()

    fun currentRunningPlanWeek(): Int {
        if (hasFiveKmCycle()) {
            val elapsed = signedDaysBetween(goalStartDay(), dayKey()) ?: 0L
            return ((elapsed.coerceAtLeast(0L) / 7L) + 1L).toInt().coerceIn(1, runningPlanWeekCount())
        }
        val startKey = prefs.getString("running_plan_start_day", dayKey()) ?: dayKey()
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val start = try { parser.parse(startKey)?.time ?: now() } catch (_: Exception) { now() }
        val today = try { parser.parse(dayKey())?.time ?: now() } catch (_: Exception) { now() }
        val days = max(0L, (today - start) / 86400000L)
        return ((days / 7L) + 1L).toInt().coerceIn(1, runningPlanWeekCount())
    }

    /** Treinos planejados para a semana que comeca em [monday], cada um com o que foi feito. */
    fun plannedRunResults(monday: String): List<Mo2PlannedRunResult> {
        val workouts = runningPlan.filter { !it.isAnyRace && Mo2TrainingLoad.mondayOf(scheduledDayFor(it)) == monday }
        if (workouts.isEmpty()) return emptyList()
        val logs = readRunLogs()
        val logByWorkout = (0 until logs.length()).map(logs::getJSONObject).associateBy { it.optString("run_workout_id") }
        return workouts.map { workout ->
            val distance = totalRunDistance(workout)
            val seconds = estimatedWorkoutSeconds(workout)
            val log = logByWorkout[workout.id]
            val ranKm = log?.optDouble("distance", 0.0) ?: 0.0
            val ranSeconds = log?.optLong("duration_seconds", 0L) ?: 0L
            val measured = log != null && !log.optBoolean("manual", false) && ranKm > 0.0 && ranSeconds > 0L
            Mo2PlannedRunResult(
                plannedDistanceKm = if (log == null) distance else askedDistance(log, distance),
                plannedSpeedKmh = if (seconds > 0L) distance / (seconds / 3600.0) else 0.0,
                quality = Mo2RunAdjustment.isQuality(workout),
                done = log != null,
                distanceKm = if (measured) ranKm else null,
                speedKmh = if (measured) ranKm / (ranSeconds / 3600.0) else null,
                rpe = log?.optDouble("rpe", Double.NaN)?.takeIf { it in 1.0..10.0 },
            )
        }
    }

    /** Provas, testes e treinos fortes completos. Corridas leves, marcadas a mao ou com numeros impossiveis ficam fora. */
    fun raceEvidence(): List<Mo2RaceEvidence> {
        val logs = readRunLogs()
        val plan = runningPlan.associateBy { it.id }
        return (0 until logs.length()).map(logs::getJSONObject).mapNotNull { log ->
            val distance = log.optDouble("distance", 0.0)
            val seconds = log.optLong("duration_seconds", 0L)
            // O tempo do teste, confirmado pela pessoa, vale mais que a corrida inteira com aquecimento.
            if (log.has("five_km_seconds") && log.optLong("five_km_seconds") <= 0L) return@mapNotNull null
            log.optLong("five_km_seconds", 0L).takeIf { it > 0L }?.let { test ->
                return@mapNotNull Mo2RaceEvidence(Mo2FiveKmTests.Title, log.optString("day"), Mo2FiveKmTests.DistanceKm, (test / Mo2FiveKmTests.DistanceKm).roundToInt().toLong(), maximal = true)
            }
            if (log.optBoolean("manual", false) || distance <= 0.0 || seconds <= 0L) return@mapNotNull null
            val stagesJson = log.optJSONArray("stages") ?: JSONArray()
            val ran = (0 until stagesJson.length()).map(stagesJson::getJSONObject).map { stage ->
                RunningStage(
                    stage.optString("title"), stage.optDouble("distance", 0.0),
                    maxOf(stage.optDouble("speed", 0.0), stage.optDouble("planned_speed", 0.0)), "",
                )
            }
            // Uma corrida importada nao traz etapas; vale o treino do plano ligado a ela.
            val stages = if (ran.size > 1) ran else plan[log.optString("run_workout_id")]?.stages ?: ran
            val rpe = log.optDouble("rpe", Double.NaN).takeIf { it in 1.0..10.0 }
            val complete = log.optInt("completed_stages", 1) >= log.optInt("total_stages", 1)
            val hardKm = Mo2RunAdjustment.hardDistance(stages)
            val race = log.optBoolean("is_race", false)
            val maximal = race || (hardKm == 0.0 && rpe != null && rpe >= 9.0)
            val strong = complete && (hardKm >= Mo2RaceForecastRules.MinimumHardKm || (hardKm == 0.0 && rpe != null && rpe >= 7.0))
            if (!maximal && !strong) return@mapNotNull null
            // Etapa pulada no guia: os quilometros contam, o tempo nao. So um esforco informado explica tanta diferenca.
            val stageSeconds = ran.filter { it.speedKmh > 0.0 }.sumOf { it.distanceKm / it.speedKmh * 3600.0 }
            if (!maximal && stageSeconds > 0.0 && seconds < stageSeconds * 0.9) return@mapNotNull null
            Mo2RaceEvidence(
                title = log.optString("workout_title").substringAfter(" - ").ifBlank { log.optString("external_title").ifBlank { "Corrida" } },
                day = log.optString("day"),
                distanceKm = distance,
                paceSecondsPerKm = (seconds / distance).roundToInt().toLong(),
                maximal = maximal,
            )
        }
    }

    /** Teste feito nas ultimas duas semanas que ainda nao tem o tempo confirmado. */
    fun unansweredTest(): JSONObject? {
        val tests = runningPlan.filter(Mo2FiveKmTests::isTest).mapTo(HashSet()) { it.id }
        val logs = readRunLogs()
        return (0 until logs.length()).map(logs::getJSONObject).lastOrNull {
            it.optString("run_workout_id") in tests && !it.has("five_km_seconds") && it.optString("day") >= addDays(dayKey(), -14)
        }
    }

    /** Tempo do teste pelas etapas registradas, para a pessoa so confirmar. Zero quando a corrida nao traz as etapas. */
    fun measuredTestSeconds(log: JSONObject): Long {
        val stages = log.optJSONArray("stages") ?: return 0L
        val stage = (0 until stages.length()).map(stages::getJSONObject).firstOrNull { it.optString("title") == Mo2FiveKmTests.StageTitle } ?: return 0L
        val speed = stage.optDouble("speed", 0.0)
        if (speed <= 0.0 || log.optInt("completed_stages", 1) < log.optInt("total_stages", 1)) return 0L
        return (Mo2FiveKmTests.DistanceKm / speed * 3600.0).roundToInt().toLong()
    }

    fun runningPlanWeekCount(): Int = runningPlan.maxOfOrNull { it.week }?.coerceAtLeast(1) ?: 1

    fun todayRunningWorkout(): RunningWorkout? = plannedTodayRun()?.let(::dayRun)

    fun plannedTodayRun(): RunningWorkout? {
        if (isRaceCycleCompleted()) return null
        runningPlan.firstOrNull { workout ->
            scheduledDayFor(workout) == dayKey() && !isRunWorkoutCompleted(workout)
        }?.let { return it }
        if (hasFiveKmCycle()) {
            return Mo2FiveKmPlan.nextWorkout(runningPlan, dayKey(), completedRunWorkoutIds())
        }
        val workouts = currentRunningWeekWorkouts()
        return workouts
            .filterNot { isRunWorkoutCompleted(it) }
            .sortedBy { scheduledDayFor(it) }
            .firstOrNull { scheduledDayFor(it) >= dayKey() }
            ?: workouts.firstOrNull { !isRunWorkoutCompleted(it) }
            ?: workouts.firstOrNull()
    }

    fun scheduledDayFor(workout: RunningWorkout): String {
        val override = readObject("running_schedule_overrides").optString(workout.id)
        if (isValidDayKey(override)) return override
        if (isValidDayKey(workout.scheduledDate)) {
            val shift = prefs.getInt("running_goal_schedule_shift_days", 0)
            return if (shift == 0) workout.scheduledDate else addDays(workout.scheduledDate, shift)
        }
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        val start = try {
            parser.parse(prefs.getString("running_plan_start_day", dayKey()).orEmpty()) ?: Date(now())
        } catch (_: Exception) {
            Date(now())
        }
        val calendar = Calendar.getInstance()
        calendar.time = start
        while (calendar.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        calendar.add(Calendar.WEEK_OF_YEAR, workout.week - 1)
        calendar.add(Calendar.DAY_OF_YEAR, workout.dayIndex - 1)
        return parser.format(calendar.time)
    }

    fun hasFiveKmCycle(): Boolean {
        return runningPlan.any { workout -> workout.cycleId == Mo2FiveKmPlan.CycleId }
    }

    fun hasRaceCycle(): Boolean = hasFiveKmCycle() || runningPlan.any { it.isRace }

    fun isRaceCycleCompleted(): Boolean {
        return hasRaceCycle() && (goalDaysUntilRace()?.let { it < 0L } ?: false)
    }

    @Volatile
    private var completedRunsRead: Pair<JSONArray, Set<String>>? = null

    fun completedRunWorkoutIds(): Set<String> {
        val logs = readRunLogs()
        completedRunsRead?.let { (known, ids) -> if (known === logs) return ids }
        return (0 until logs.length()).map { logs.getJSONObject(it).optString("run_workout_id") }
            .filterTo(HashSet()) { it.isNotBlank() }
            .also { completedRunsRead = logs to it }
    }

    fun isValidDayKey(value: String): Boolean = Mo2Days.parse(value) != null

    fun runningWorkoutById(id: String): RunningWorkout? = runningPlan.firstOrNull { it.id == id }

    fun isRunWorkoutCompleted(workout: RunningWorkout): Boolean = workout.id in completedRunWorkoutIds()

    fun totalRunDistance(workout: RunningWorkout): Double = workout.stages.sumOf { it.distanceKm }

    fun estimatedWorkoutSeconds(workout: RunningWorkout): Long {
        return workout.stages.sumOf { stage ->
            if (stage.speedKmh <= 0.0) 0L else ((stage.distanceKm / stage.speedKmh) * 3600.0).roundToInt().toLong()
        }
    }

    fun speakableStageCue(stage: RunningStage): String {
        return stage.title + ", " + speakableDistance(stage.distanceKm) + ", a " + speakableSpeed(stage.speedKmh)
    }

    fun speakableDistance(distanceKm: Double): String {
        return if (distanceKm < 1.0) {
            (distanceKm * 1000.0).roundToInt().toString() + " metros"
        } else {
            String.format(Locale("pt", "BR"), "%.2f quilômetros", distanceKm)
        }
    }

    fun speakableSpeed(speedKmh: Double): String {
        return String.format(Locale("pt", "BR"), "%.1f quilômetros por hora", speedKmh)
    }

    fun speakableDuration(totalSeconds: Long): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val minutes = (safeSeconds % 3600L) / 60L
        val seconds = safeSeconds % 60L
        val parts = mutableListOf<String>()
        if (hours > 0L) parts.add(hours.toString() + if (hours == 1L) " hora" else " horas")
        if (minutes > 0L) parts.add(minutes.toString() + if (minutes == 1L) " minuto" else " minutos")
        if (seconds > 0L || parts.isEmpty()) parts.add(seconds.toString() + if (seconds == 1L) " segundo" else " segundos")
        return parts.joinToString(" e ")
    }

    fun formatKm(value: Double): String = String.format(Locale("pt", "BR"), "%.2f km", value)

    fun formatSpeed(value: Double): String = String.format(Locale("pt", "BR"), "%.1f km/h", value)

    fun formatPaceForSpeed(speed: Double): String {
        if (speed <= 0.0) return "-/km"
        return formatPaceSeconds((3600.0 / speed).roundToInt().toLong())
    }

    fun formatPaceSeconds(secondsPerKm: Long): String {
        if (secondsPerKm <= 0L) return "-/km"
        val minutes = secondsPerKm / 60L
        val seconds = secondsPerKm % 60L
        return minutes.toString() + ":" + seconds.toString().padStart(2, '0') + "/km"
    }

    fun roundKm(value: Double): Double = (value * 100.0).roundToInt().toDouble() / 100.0

    fun roundSpeed(value: Double): Double = (value * 10.0).roundToInt().toDouble() / 10.0

    fun currentPlan(): WorkoutPlan {
        return Mo2TrainingLoad.plan(plans[selectedPlanIndex.coerceIn(plans.indices)], todayLoadLevel())
    }

    fun lightWeeks(): Set<String> =
        prefs.getString("training_light_weeks", "").orEmpty().split(',').filter(::isValidDayKey).toSet()

    fun weekLoadLevel(day: String): Mo2LoadLevel =
        Mo2TrainingLoad.weekLevel(day, if (hasRaceCycle()) goalRaceDay() else null, lightWeeks())

    /** Ajuste que o dia pede pela semana e pelo check-in, mesmo que a pessoa tenha preferido o treino completo. */
    fun requestedLoadLevel(): Mo2LoadLevel = Mo2TrainingLoad.dayLevel(weekLoadLevel(dayKey()), readinessStatus())

    fun isFullTrainingToday(): Boolean = prefs.getString("training_full_day", "") == dayKey()

    fun todayLoadLevel(): Mo2LoadLevel = if (isFullTrainingToday()) Mo2LoadLevel.Normal else requestedLoadLevel()

    fun reducedLoad(exercise: ExercisePlan, base: Double, level: Mo2LoadLevel): Double =
        Mo2TrainingLoad.load(base, level, usableWeightsFor(exercise), smartLoadStep(base))

    /** Reduz a carga de uma serie aberta e guarda a original, para poder voltar. Carga digitada no dia reduzido fica. */
    fun applyLoadLevel(exercise: ExercisePlan, set: JSONObject, level: Mo2LoadLevel) {
        fun number(key: String) = set.optString(key).replace(',', '.').toDoubleOrNull()
        if (set.has("day_load")) {
            if (number("load") != number("day_load")) return
            set.put("load", set.optString("full_load"))
            set.remove("day_load")
            set.remove("full_load")
        }
        val full = number("load") ?: return
        val reduced = reducedLoad(exercise, full, level)
        if (reduced == full) return
        set.put("full_load", set.optString("load"))
            .put("load", loadInputText(reduced))
            .put("day_load", loadInputText(reduced))
    }

    /** Acerta carga e meta das series abertas quando o dia muda de nivel. Repeticoes digitadas ficam. */
    fun changeOpenSetsLevel(exercise: ExercisePlan, sets: List<JSONObject>, before: Mo2LoadLevel, after: Mo2LoadLevel) {
        val loads = sets.map { it.optString("full_load").ifBlank { it.optString("load") } }
        val oldGoals = repGoalsFor(exercise, loads, before)
        val newGoals = repGoalsFor(exercise, loads, after)
        sets.forEachIndexed { index, set ->
            if (set.optBoolean("done", false)) return@forEachIndexed
            applyLoadLevel(exercise, set, after)
            if (set.optString("reps") == oldGoals[index]) set.put("reps", newGoals[index])
        }
    }

    fun newPlannedSet(load: String, reps: String): JSONObject = JSONObject()
        .put("id", UUID.randomUUID().toString())
        .put("load", load)
        .put("reps", reps)
        .put("done", false)

    fun persistedExerciseIndex(effectivePlan: WorkoutPlan, effectiveIndex: Int): Int {
        val safeIndex = effectiveIndex.coerceIn(effectivePlan.exercises.indices)
        val exerciseName = effectivePlan.exercises[safeIndex].name
        val exerciseId = effectivePlan.exercises[safeIndex].catalogExerciseId
        val basePlan = plans.firstOrNull { it.id == effectivePlan.id } ?: return safeIndex
        return basePlan.exercises.indexOfFirst { exercise ->
            (exerciseId != null && exercise.catalogExerciseId == exerciseId) ||
                normalized(exercise.name) == normalized(exerciseName)
        }.takeIf { it >= 0 } ?: safeIndex
    }

    fun currentExercise() = currentPlan().exercises[selectedExerciseIndex.coerceIn(currentPlan().exercises.indices)]

    fun buildWorkoutPlans(): List<WorkoutPlan> = customWorkoutPlans() ?: defaultWorkoutPlans()

    fun catalogIdentities(): List<Mo2CatalogExerciseIdentity> =
        catalog.map { Mo2CatalogExerciseIdentity(it.id, it.name, it.aliases, it.mergedIds) }

    fun resolveWorkoutPlanCatalogLinks(source: List<WorkoutPlan>): List<WorkoutPlan> {
        val identities = catalogIdentities()
        return source.map { plan ->
            plan.copy(exercises = plan.exercises.map { exercise ->
                val linkedIdentity = Mo2ExercisePlanLinker.resolve(
                    exercise.catalogExerciseId,
                    exercise.name,
                    identities,
                )
                val matched = linkedIdentity
                    ?.let { identity -> catalog.firstOrNull { candidate -> candidate.id == identity.id } }
                    ?: catalogMatchForWorkoutExercise(exercise.name)
                if (matched == null) exercise else exercise.copy(
                    name = matched.name,
                    catalogExerciseId = matched.id,
                )
            })
        }
    }

    fun goalRaceDay(): String {
        return prefs.getString("running_plan_race_day", Mo2FiveKmPlan.RaceDay)
            ?.takeIf(::isValidDayKey)
            ?: Mo2FiveKmPlan.RaceDay
    }

    fun goalStartDay(): String {
        return prefs.getString("running_plan_start_day", Mo2FiveKmPlan.StartDay)
            ?.takeIf(::isValidDayKey)
            ?: Mo2FiveKmPlan.StartDay
    }

    fun goalDaysUntilRace(): Long? = signedDaysBetween(dayKey(), goalRaceDay())

    fun signedDaysBetween(from: String, to: String): Long? {
        val first = Mo2Days.parse(from)
        val last = Mo2Days.parse(to)
        if (first != null && last != null) return last.toEpochDay() - first.toEpochDay()
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        return runCatching {
            val start = parser.parse(from)?.time ?: return@runCatching null
            val end = parser.parse(to)?.time ?: return@runCatching null
            (end - start) / 86400000L
        }.getOrNull()
    }

    fun addDays(day: String, amount: Int): String {
        Mo2Days.parse(day)?.let { return it.plusDays(amount.toLong()).toString() }
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        val calendar = Calendar.getInstance()
        calendar.time = runCatching { parser.parse(day) ?: Date(now()) }.getOrDefault(Date(now()))
        calendar.add(Calendar.DAY_OF_YEAR, amount)
        return parser.format(calendar.time)
    }

    fun defaultWorkoutPlans(): List<WorkoutPlan> = Mo2FiveKmPlan.strengthPlans()

    /** 1 e segunda, 7 e domingo. */
    fun todayWeekday(): Int = SimpleDateFormat("u", Locale.US).format(Date(now())).toIntOrNull() ?: 1

    fun isRaceEve(day: String): Boolean = hasRaceCycle() && Mo2PersonalPlanRules.isRaceEve(day, goalRaceDay())

    fun isPlanCompletedToday(plan: WorkoutPlan): Boolean {
        val sessions = readStrengthSessions()
        val index = findStrengthSessionIndex(sessions, dayKey(), plan.id, plan.title)
        return index >= 0 && sessions.getJSONObject(index).optString("status", "completed") == "completed"
    }

    fun todayPlanIndex(): Int {
        val day = todayWeekday()
        val week = plans.indices.filter { hasStrengthThisWeek(plans[it]) }
        return week.firstOrNull { index -> strengthDay(plans[index], index) == day }
            ?: week.minByOrNull { index -> (strengthDay(plans[index], index) - day + 7) % 7 }
            ?: 0
    }

    fun restSecondsFor(exerciseName: String): Int {
        val exercise = currentPlan().exercises.firstOrNull { it.name == exerciseName } ?: currentExercise()
        return restSecondsForPlanExercise(exercise)
    }

    fun restSecondsForPlanExercise(exercise: ExercisePlan): Int {
        val rest = exercise.rest
        val value = Regex("(\\d+)").find(rest)?.value?.toIntOrNull() ?: return 90
        return if (rest.lowercase(Locale.US).contains("min")) value * 60 else value
    }

    fun formatDuration(seconds: Long): String {
        val mins = seconds / 60L
        val secs = seconds % 60L
        return mins.toString().padStart(2, '0') + ":" + secs.toString().padStart(2, '0')
    }

    /** Perguntados centenas de vezes por tela; so mudam na virada do dia ou do fuso. */
    private class Today(val minute: Long, val zone: String, val day: String, val week: String)

    @Volatile
    private var today: Today? = null

    private fun today(): Today {
        val time = now()
        val minute = Math.floorDiv(time, 60_000L)
        val zone = java.util.TimeZone.getDefault().id
        today?.let { if (it.minute == minute && it.zone == zone) return it }
        val date = Date(time)
        return Today(
            minute, zone,
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date),
            SimpleDateFormat("YYYY-ww", Locale.US).format(date),
        ).also { today = it }
    }

    fun dayKey(): String = today().day

    fun weekKey(): String = today().week

    fun timeKey() = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(now()))

    fun timestamp() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date(now()))

    companion object {
        const val RACE_PACE_KEY = "running_race_pace_longs"
    }
}
