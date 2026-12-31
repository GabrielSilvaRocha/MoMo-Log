package br.com.mo2log.mobile

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/** Avisos sonoros do treino. */
interface Mo2TrainingCues {
    fun say(text: String)
    fun restFinished()
    fun cancelRestAlert()
}

enum class Mo2SetResult { Ignored, SetDone, ExerciseDone }

data class Mo2SessionNotice(val title: String, val text: String)

/**
 * Conduz o treino em andamento: series, descanso e corrida guiada.
 * Nao depende de tela nenhuma; quem chama decide o que mostrar depois. Uso so na thread principal.
 */
class Mo2TrainingSession(
    prefs: SharedPreferences,
    readCatalog: () -> String,
    private val cues: Mo2TrainingCues,
    now: () -> Long = System::currentTimeMillis,
) : Mo2TrainingData(prefs, readCatalog, now) {
    /** Corrida recem-encerrada que ainda nao foi mostrada. */
    var pendingRunSummary: JSONObject? = null

    /** Frase curta para a tela mostrar uma vez. */
    var notice: String? = null

    /** Avanca a corrida e o descanso. Devolve true quando algo terminou e a tela precisa ser refeita. */
    fun tick(): Boolean {
        val runFinished = updateActiveRunProgress()
        if (!runFinished) announceCurrentStageEnd()
        val restFinished = notifyRestTimerFinishedIfNeeded()
        return runFinished || restFinished
    }

    /** Ha um cronometro que precisa andar mesmo com a tela apagada. */
    fun needsTicking(): Boolean = (activeRunningWorkout() != null && !isActiveRunPaused()) || isRestPending()

    private fun announceCurrentStageEnd() {
        val workout = activeRunningWorkout() ?: return
        if (isActiveRunPaused() || activeRunCountdownSeconds() > 0L) return
        val speed = currentActiveRunSpeed(workout)
        val remaining = if (speed <= 0.0) 0L else ((activeRunStageRemainingKm(workout) / speed) * 3600.0).roundToInt().toLong()
        announceRunTransitionIfNeeded(workout, prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices), remaining)
    }

    /**
     * O sistema fechou o app no meio de uma corrida: pausa no ultimo segundo contado,
     * para o tempo com o app fechado nao virar quilometro.
     */
    fun pauseInterruptedRun() {
        if (prefs.getString("running_active_id", "").isNullOrBlank() || isActiveRunPaused()) return
        val lastTick = prefs.getLong("running_active_last_tick_at", 0L)
        if (lastTick <= 0L || now() - lastTick < INTERRUPTED_RUN_MS) return
        prefs.edit()
            .remove("running_countdown_end_at")
            .putBoolean("running_active_paused", true)
            .putLong("running_active_pause_started_at", lastTick)
            .apply()
        notice = "O app foi fechado durante a corrida. Ela ficou pausada."
    }

    private fun markStrengthAction() = prefs.edit().putLong(LAST_ACTION_KEY, now()).apply()

    /** Musculacao com serie ou descanso ha pouco tempo e ainda nao concluida. */
    fun isStrengthInProgress(): Boolean {
        val since = now() - prefs.getLong(LAST_ACTION_KEY, 0L)
        return since in 0L until STRENGTH_IDLE_MS && currentStrengthSessionCompletion() == null
    }

    /** O que a notificacao fixa mostra. Null quando nao ha treino em andamento. */
    fun sessionNotice(): Mo2SessionNotice? {
        activeRunningWorkout()?.let { return Mo2SessionNotice("Corrida em andamento", runNotice(it)) }
        val resting = restTimerRemainingSeconds() > 0L
        if (!resting && !isStrengthInProgress()) return null
        if (resting) {
            val end = SimpleDateFormat("HH:mm:ss", Locale("pt", "BR")).format(Date(prefs.getLong("rest_timer_end_at", 0L)))
            val exercise = prefs.getString("rest_timer_exercise", "").orEmpty()
            return Mo2SessionNotice("Treino em andamento", "Descanso até $end" + if (exercise.isBlank()) "" else " · $exercise")
        }
        val sets = plannedSetsForCurrentExercise()
        val next = (countDonePlannedSets(sets) + 1).coerceAtMost(sets.length())
        return Mo2SessionNotice("Treino em andamento", currentExercise().name + " · série $next de " + sets.length())
    }

    /** Guarda o que foi digitado numa serie ainda aberta, para nao sumir quando outra serie e concluida. */
    fun savePendingSetValues(index: Int, loadRaw: String, repsRaw: String) {
        val sets = plannedSetsForCurrentExercise()
        if (index !in 0 until sets.length()) return
        val item = sets.getJSONObject(index)
        if (item.optBoolean("done", false)) return
        val load = loadRaw.trim().ifBlank { "0" }
        val reps = repsRaw.trim().ifBlank { item.optString("reps") }
        if (item.optString("load") == load && item.optString("reps") == reps) return
        item.put("load", load).put("reps", reps)
        sets.put(index, item)
        savePlannedSets(sets)
    }

    fun syncCompletedPlannedSetValues(index: Int, loadRaw: String, repsRaw: String) {
        val sets = plannedSetsForCurrentExercise()
        if (index !in 0 until sets.length()) return
        val item = sets.getJSONObject(index)
        if (!item.optBoolean("done", false)) return

        val parsedLoad = loadRaw.trim().replace(',', '.').toDoubleOrNull()
        val parsedReps = repsRaw.trim().toIntOrNull()
        if (parsedLoad == null && parsedReps == null) return
        val loadValue = if (parsedLoad != null) loadRaw.trim() else item.optString("load", "0")
        val repsValue = if (parsedReps != null) repsRaw.trim() else item.optString("reps", defaultRepsFor(currentExercise().target))
        if (item.optString("load") == loadValue && item.optString("reps") == repsValue) return

        item.put("load", loadValue).put("reps", repsValue)
        sets.put(index, item)
        savePlannedSets(sets)
        val logId = item.optString("log_id")
        if (logId.isNotBlank()) updateSetLogValues(logId, loadValue, repsValue)
    }

    fun updateSetLogValues(logId: String, loadRaw: String, repsRaw: String) {
        val load = loadRaw.replace(',', '.').toDoubleOrNull() ?: return
        val reps = repsRaw.toIntOrNull() ?: return
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("id") == logId) {
                item
                    .put("load", load)
                    .put("reps", reps)
                    .put("edited_at", timestamp())
                logs.put(index, item)
                prefs.edit().putString("set_logs", logs.toString()).apply()
                return
            }
        }
    }

    fun removeSetLogById(logId: String) {
        val logs = allLogs()
        for (index in logs.length() - 1 downTo 0) {
            if (logs.getJSONObject(index).optString("id") == logId) logs.remove(index)
        }
        prefs.edit().putString("set_logs", logs.toString()).apply()
    }

    fun savePlannedSets(sets: JSONArray) {
        prefs.edit().putString(plannedSetKey(), sets.toString()).apply()
    }

    fun savePlannedSetsForExercise(exerciseIndex: Int, sets: JSONArray) {
        val plan = currentPlan()
        prefs.edit().putString(
            plannedSetKey(dayKey(), plan.id, persistedExerciseIndex(plan, exerciseIndex)),
            sets.toString(),
        ).apply()
    }

    fun saveExerciseEffort(logIds: Set<String>, reserveReps: Int) {
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("id") !in logIds) continue
            item.put("rir", reserveReps)
                .put("rpe", Mo2LoadProgression.rpeForReserve(reserveReps))
                .put("effort_informed", true)
        }
        prefs.edit().putString("set_logs", logs.toString()).apply()
    }

    fun saveStrengthSessionCompletion(): JSONObject {
        val plan = currentPlan()
        val day = dayKey()
        val planSetCounts = mutableMapOf<String, Int>()
        val setLogs = allLogs()
        for (index in 0 until setLogs.length()) {
            val item = setLogs.getJSONObject(index)
            if (item.optString("day") == day && item.optString("plan") == plan.title) {
                val exercise = item.optString("exercise")
                planSetCounts[exercise] = (planSetCounts[exercise] ?: 0) + 1
            }
        }

        val completed = mutableListOf<String>()
        val partial = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        var totalPlannedSets = 0
        plan.exercises.forEachIndexed { exerciseIndex, exercise ->
            val stored = safeArray(plannedSetKey(day, plan.id, persistedExerciseIndex(plan, exerciseIndex)))
            val plannedCount = if (stored.length() > 0) stored.length() else defaultSetCountFor(exercise.target)
            val checkedCount = countDonePlannedSets(stored)
            val loggedCount = planSetCounts[exercise.name] ?: 0
            val doneCount = max(checkedCount, loggedCount)
            totalPlannedSets += plannedCount
            when {
                doneCount <= 0 -> skipped.add(exercise.name)
                doneCount >= plannedCount -> completed.add(exercise.name)
                else -> partial.add(exercise.name)
            }
        }

        val sessions = strengthSessionLogs()
        val existingIndex = findStrengthSessionIndex(sessions, day, plan.id, plan.title)
        val existing = if (existingIndex >= 0) sessions.getJSONObject(existingIndex) else null
        val startedAt = prefs.getLong("strength_session_started_at_ms", 0L)
        val recordedDuration = if (startedAt > 0L) {
            ((now() - startedAt) / 1000L).coerceIn(60L, 4L * 3600L)
        } else {
            estimateStrengthSessionSeconds(day, plan.title)
        }
        val session = JSONObject()
            .put("id", existing?.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString())
            .put("day", day)
            .put("week", weekKey())
            .put("time", timeKey())
            .put("plan_id", plan.id)
            .put("plan_title", plan.title)
            .put("plan_focus", workoutPlanSubtitle(plan, plans.indexOfFirst { it.id == plan.id }.coerceAtLeast(0)))
            .put("status", "completed")
            .put("completed_sets", planSetCounts.values.sum())
            .put("total_planned_sets", totalPlannedSets)
            .put("completed_exercises", jsonStringArray(completed))
            .put("partial_exercises", jsonStringArray(partial))
            .put("skipped_exercises", jsonStringArray(skipped))
            .put("finished_with_skips", partial.isNotEmpty() || skipped.isNotEmpty())
            .put("duration_seconds", recordedDuration)
            .put("updated_at", timestamp())
        if (existingIndex >= 0) sessions.put(existingIndex, session) else sessions.put(session)
        prefs.edit().putString("strength_session_logs", sessions.toString()).apply()
        return session
    }

    fun ensureStrengthSessionStarted() {
        val plan = currentPlan()
        val identity = dayKey() + "::" + plan.id
        if (prefs.getString("strength_session_identity", "") == identity && prefs.getLong("strength_session_started_at_ms", 0L) > 0L) return
        prefs.edit()
            .putString("strength_session_identity", identity)
            .putLong("strength_session_started_at_ms", now())
            .apply()
    }

    fun runStageSpeedArray(workout: RunningWorkout): JSONArray {
        val speeds = JSONArray()
        workout.stages.forEach { stage -> speeds.put(roundSpeed(stage.speedKmh)) }
        return speeds
    }

    fun runStageSnapshot(workout: RunningWorkout, includeActiveSpeeds: Boolean): JSONArray {
        val useActive = includeActiveSpeeds && prefs.getString("running_active_id", "") == workout.id
        val activeSpeeds = if (useActive) safeArray("running_active_stage_speeds") else JSONArray()
        val snapshot = JSONArray()
        workout.stages.forEachIndexed { index, stage ->
            val speed = activeSpeeds.optDouble(index, stage.speedKmh).takeIf { it > 0.0 } ?: stage.speedKmh
            snapshot.put(JSONObject()
                .put("index", index)
                .put("title", stage.title)
                .put("distance", roundKm(stage.distanceKm))
                .put("speed", roundSpeed(speed))
                .put("planned_speed", roundSpeed(stage.speedKmh))
                .put("note", stage.note))
        }
        return snapshot
    }

    fun putPlannedRun(log: JSONObject, workout: RunningWorkout) {
        log.put("run_workout_id", workout.id)
            .put("cycle_id", workout.cycleId)
            .put("plan_week", workout.week)
            .put("scheduled_day", scheduledDayFor(workout))
            .put("workout_title", workout.dayName + " - " + workout.title)
            .put("is_race", workout.isRace || Mo2TuneUps.isRacedRun(workout))
            .put("race_day", if (workout.isRace) scheduledDayFor(workout) else "")
            .put("target_distance_km", totalRunDistance(workout))
    }

    fun clearActiveRun() {
        val editor = prefs.edit()
        clearActiveRunState(editor)
        editor.apply()
    }

    fun clearActiveRunState(editor: SharedPreferences.Editor) {
        editor
            .remove("running_active_id")
            .remove("running_active_readiness")
            .remove("running_active_share")
            .remove("running_active_stage")
            .remove("running_active_distance_done")
            .remove("running_active_speed")
            .remove("running_active_stage_speeds")
            .remove("running_active_last_tick_at")
            .remove("running_countdown_end_at")
            .remove("running_active_started_at_ms")
            .remove("running_active_paused")
            .remove("running_active_pause_started_at")
            .remove("running_active_paused_total_ms")
            .remove("running_session_started_at")
            .remove("running_start_announced")
            .remove("running_30_announced_key")
            .remove("running_10_announced_key")
    }

    fun activeRunningWorkout(): RunningWorkout? {
        val id = prefs.getString("running_active_id", "") ?: ""
        if (id.isBlank()) return null
        // O ajuste vale ate o fim da corrida, mesmo que o dia vire.
        val share = prefs.getString("running_active_share", null)?.toDoubleOrNull() ?: 1.0
        return runningWorkoutById(id)?.let { Mo2TrainingLoad.run(Mo2TrainingLoad.shorten(it, share), prefs.getString("running_active_readiness", "").orEmpty()) }
    }

    fun activeRunCountdownSeconds(): Long {
        val endAt = prefs.getLong("running_countdown_end_at", 0L)
        if (endAt <= 0L) return 0L
        return max(0L, ((endAt - now()) + 999L) / 1000L)
    }

    fun currentActiveRunSpeed(workout: RunningWorkout): Double {
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        return prefs.getString("running_active_speed", workout.stages[stageIndex].speedKmh.toString())?.toDoubleOrNull()
            ?: workout.stages[stageIndex].speedKmh
    }

    fun activeRunStageIndex(workout: RunningWorkout): Int = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)

    /** A corrida marcada para hoje, mesmo depois de feita. */
    fun runScheduledToday(): RunningWorkout? = todayRunningWorkout()?.takeIf { scheduledDayFor(it) == dayKey() }
        ?: runningPlan.firstOrNull { scheduledDayFor(it) == dayKey() && isRunWorkoutCompleted(it) }

    fun lastGuidedRunToday(): JSONObject? {
        val logs = runLogs()
        return (logs.length() - 1 downTo 0).map(logs::getJSONObject)
            .firstOrNull { it.optString("day") == dayKey() && it.optString("source") == "guided" }
    }

    fun activeRunStageRemainingKm(workout: RunningWorkout): Double {
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val done = prefs.getString("running_active_distance_done", "0.0")?.toDoubleOrNull() ?: 0.0
        return max(0.0, workout.stages[stageIndex].distanceKm - done)
    }

    fun isActiveRunPaused(): Boolean = prefs.getBoolean("running_active_paused", false)

    fun activeRunElapsedSeconds(): Long {
        val now = now()
        val startedAt = prefs.getLong("running_active_started_at_ms", 0L)
        if (startedAt <= 0L) return 0L
        val effectiveNow = if (isActiveRunPaused()) {
            prefs.getLong("running_active_pause_started_at", now)
        } else {
            now
        }
        val pausedTotal = prefs.getLong("running_active_paused_total_ms", 0L)
        return max(0L, (effectiveNow - startedAt - pausedTotal) / 1000L)
    }

    fun activeRunCompletedDistance(workout: RunningWorkout): Double {
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val completedDistance = workout.stages.take(stageIndex).sumOf { it.distanceKm }
        val currentDistance = prefs.getString("running_active_distance_done", "0.0")?.toDoubleOrNull() ?: 0.0
        return roundKm(completedDistance + currentDistance.coerceIn(0.0, workout.stages[stageIndex].distanceKm))
    }

    fun updateActiveRunProgress(): Boolean {
        val workout = activeRunningWorkout() ?: return false
        if (workout.stages.isEmpty()) return false

        val now = now()
        val countdownEndAt = prefs.getLong("running_countdown_end_at", 0L)
        if (countdownEndAt > now) return false
        if (countdownEndAt > 0L) {
            val alreadyAnnounced = prefs.getBoolean("running_start_announced", false)
            prefs.edit()
                .remove("running_countdown_end_at")
                .putBoolean("running_start_announced", true)
                .apply()
            if (!alreadyAnnounced) {
                cues.say("Comece. Primeira etapa: " + speakableStageCue(workout.stages.first()) + ".")
            }
        }
        if (isActiveRunPaused()) return false

        var stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        var distanceDone = prefs.getString("running_active_distance_done", "0.0")?.toDoubleOrNull() ?: 0.0
        val speed = currentActiveRunSpeed(workout)
        val lastTick = prefs.getLong("running_active_last_tick_at", if (countdownEndAt > 0L) countdownEndAt else now)
        val elapsedMs = max(0L, now - lastTick)
        if (elapsedMs > 0L && speed > 0.0) {
            distanceDone += speed * (elapsedMs.toDouble() / 3600000.0)
        }

        while (stageIndex < workout.stages.size && distanceDone >= workout.stages[stageIndex].distanceKm) {
            distanceDone -= workout.stages[stageIndex].distanceKm
            stageIndex += 1
            prefs.edit()
                .remove("running_30_announced_key")
                .remove("running_10_announced_key")
                .apply()
            if (stageIndex < workout.stages.size) {
                prefs.edit().putString("running_active_speed", workout.stages[stageIndex].speedKmh.toString()).apply()
                cues.say("Etapa concluída. Agora: " + speakableStageCue(workout.stages[stageIndex]) + ".")
            }
        }

        if (stageIndex >= workout.stages.size) {
            val elapsed = activeRunElapsedSeconds()
            val distance = totalRunDistance(workout)
            val log = saveRunCompletion(
                workout,
                manual = false,
                distanceOverride = distance,
                elapsedSecondsOverride = elapsed,
                completedStagesOverride = workout.stages.size,
            )
            if (log != null) announceRunCompletion(distance, elapsed, completed = true)
            clearActiveRun()
            if (log != null) pendingRunSummary = log
            return true
        }

        prefs.edit()
            .putInt("running_active_stage", stageIndex)
            .putString("running_active_distance_done", distanceDone.toString())
            .putLong("running_active_last_tick_at", now)
            .apply()
        return false
    }

    fun restTimerRemainingSeconds(): Long {
        val endAt = prefs.getLong("rest_timer_end_at", 0L)
        if (endAt <= 0L) return 0L
        return max(0L, ((endAt - now()) + 999L) / 1000L)
    }

    fun restTimerDisplay(): String {
        val remaining = restTimerRemainingSeconds()
        return if (remaining <= 0L) "Pronto" else formatDuration(remaining)
    }

    private fun runNotice(workout: RunningWorkout): String {
        val index = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        return (if (isActiveRunPaused()) "Pausada · " else "") + "Etapa " + (index + 1) + " de " + workout.stages.size +
            " · " + workout.stages[index].title + " a " + formatSpeed(currentActiveRunSpeed(workout))
    }

    fun saveRunCompletion(
        workout: RunningWorkout,
        manual: Boolean,
        distanceOverride: Double? = null,
        elapsedSecondsOverride: Long? = null,
        completedStagesOverride: Int? = null,
    ): JSONObject? {
        if (isRunWorkoutCompleted(workout)) {
            notice = "Este treino já está concluído neste ciclo."
            return null
        }
        val distance = (distanceOverride ?: totalRunDistance(workout)).coerceAtLeast(0.0)
        val seconds = (elapsedSecondsOverride ?: estimatedWorkoutSeconds(workout)).coerceAtLeast(1L)
        val completedStages = (completedStagesOverride ?: workout.stages.size).coerceIn(0, workout.stages.size)
        val avgSpeed = if (seconds <= 0L) 0.0 else distance / (seconds.toDouble() / 3600.0)
        val paceSeconds = if (distance <= 0.0) 0L else (seconds.toDouble() / distance).roundToInt().toLong()
        val log = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("day", dayKey())
            .put("week", weekKey())
            .put("time", timeKey())
            .put("distance", roundKm(distance))
            .put("speed", roundSpeed(avgSpeed))
            .put("duration", formatDuration(seconds))
            .put("duration_seconds", seconds)
            .put("pace_seconds_per_km", paceSeconds)
            .put("completed_stages", completedStages)
            .put("total_stages", workout.stages.size)
            .put("stages", runStageSnapshot(workout, !manual))
            .put("manual", manual)
            .put("source", if (manual) "manual" else "guided")
            .put("notes", if (manual) "Marcado como concluído sem iniciar pelo app." else "Treino guiado pelo app.")
        putPlannedRun(log, workout)
        val startedAt = prefs.getLong("running_active_started_at_ms", 0L)
        if (!manual && startedAt > 0L) log.put("started_at_ms", startedAt).put("ended_at_ms", now())
        val logs = runLogs()
        logs.put(log)
        val nextRunId = if (hasFiveKmCycle()) {
            Mo2FiveKmPlan.nextWorkout(
                runningPlan,
                dayKey(),
                completedRunWorkoutIds() + workout.id,
            )?.id ?: workout.id
        } else {
            workout.id
        }
        selectedRunId = nextRunId
        prefs.edit()
            .putString("run_logs", logs.toString())
            .putString("selected_run_id", nextRunId)
            .apply()
        notice = if (manual) "Treino marcado como concluído." else "Corrida salva."
        return log
    }

    fun saveSet(exercise: String, repsRaw: String, loadRaw: String, rirRaw: String, rpeRaw: String, notes: String): String {
        val reps = repsRaw.toIntOrNull() ?: 0
        val load = loadRaw.replace(',', '.').toDoubleOrNull() ?: 0.0
        val rir = rirRaw.toIntOrNull()
        val rpe = rpeRaw.replace(',', '.').toDoubleOrNull()
        val id = UUID.randomUUID().toString()
        val log = JSONObject()
            .put("id", id)
            .put("day", dayKey())
            .put("week", weekKey())
            .put("time", timeKey())
            .put("plan", currentPlan().title)
            .put("exercise", exercise)
            .put("reps", reps)
            .put("load", load)
            .put("rir", rir)
            .put("rpe", rpe)
            .put("notes", notes.trim())
        if (todayLoadLevel() != Mo2LoadLevel.Normal) log.put("reduced_day", true)
        val logs = allLogs()
        logs.put(log)
        val editor = prefs.edit().putString("set_logs", logs.toString())
        val restSeconds = restSecondsFor(exercise)
        if (restSeconds > 0) {
            editor
                .putLong("rest_timer_end_at", now() + restSeconds * 1000L)
                .putInt("rest_timer_duration_secs", restSeconds)
                .putString("rest_timer_exercise", exercise)
                .putBoolean("rest_timer_notified", false)
        }
        editor.putLong(LAST_ACTION_KEY, now()).apply()
        return id
    }

    /** Marca a serie do exercicio atual e inicia o descanso. Marcar de novo a mesma serie nao cria outro registro. */
    fun completePlannedSet(index: Int, loadRaw: String, repsRaw: String): Mo2SetResult {
        val sets = plannedSetsForCurrentExercise()
        val item = sets.optJSONObject(index) ?: return Mo2SetResult.Ignored
        if (item.optBoolean("done", false)) return Mo2SetResult.Ignored

        val loadValue = loadRaw.ifBlank { "0" }
        val repsValue = repsRaw.ifBlank { defaultRepsFor(currentExercise().target) }
        val logId = saveSet(currentExercise().name, repsValue, loadValue, "", "", Mo2LoadProgression.ChecklistNote)
        item
            .put("load", loadValue)
            .put("reps", repsValue)
            .put("done", true)
            .put("log_id", logId)
        sets.put(index, item)
        savePlannedSets(sets)
        if (countDonePlannedSets(sets) < sets.length()) return Mo2SetResult.SetDone
        prefs.edit().putString(EFFORT_PENDING_KEY, plannedSetKey()).apply()
        return Mo2SetResult.ExerciseDone
    }

    fun uncompletePlannedSet(index: Int, loadRaw: String, repsRaw: String) {
        syncCompletedPlannedSetValues(index, loadRaw, repsRaw)
        val sets = plannedSetsForCurrentExercise()
        if (index !in 0 until sets.length()) return
        val item = sets.getJSONObject(index)
        val logId = item.optString("log_id")
        item
            .put("load", loadRaw.ifBlank { item.optString("load", "0") })
            .put("reps", repsRaw.ifBlank { item.optString("reps", defaultRepsFor(currentExercise().target)) })
            .put("done", false)
        item.remove("log_id")
        sets.put(index, item)
        savePlannedSets(sets)
        if (logId.isNotBlank()) removeSetLogById(logId)
        markStrengthAction()
    }

    /** O treino do dia foi aberto, no celular ou no relogio. */
    fun isStrengthSessionOpen(): Boolean =
        prefs.getString("strength_session_identity", "") == dayKey() + "::" + currentPlan().id &&
            prefs.getLong("strength_session_started_at_ms", 0L) > 0L

    fun openStrengthPlan(planId: String): Boolean {
        val index = plans.indexOfFirst { it.id == planId }
        if (index < 0 || plans[index].exercises.isEmpty()) return false
        val keepExercise = index == selectedPlanIndex && isStrengthSessionOpen()
        selectedPlanIndex = index
        if (!keepExercise) selectedExerciseIndex = 0
        prefs.edit().putInt("selected_plan", index).putInt("selected_exercise", selectedExerciseIndex).apply()
        if (currentStrengthSessionCompletion() != null) return true
        ensureStrengthSessionStarted()
        if (!keepExercise) selectNextPendingExercise()
        markStrengthAction()
        return true
    }

    fun selectExercise(index: Int): Boolean {
        if (index !in currentPlan().exercises.indices) return false
        selectedExerciseIndex = index
        prefs.edit().putInt("selected_exercise", index).apply()
        return true
    }

    /** Restaura o treino e o exercicio escolhidos quando o processo nasce sem a tela, por um toque no relogio. */
    fun restoreSelection() {
        selectedPlanIndex = prefs.getInt("selected_plan", todayPlanIndex()).coerceIn(plans.indices)
        selectedExerciseIndex = prefs.getInt("selected_exercise", 0).coerceAtLeast(0)
    }

    /** A ultima serie do exercicio aberto foi marcada e ninguem respondeu quantas repeticoes ainda dava. */
    fun isEffortPending(): Boolean = prefs.getString(EFFORT_PENDING_KEY, "") == plannedSetKey() && isExerciseCompleted(selectedExerciseIndex)

    /** Abre o primeiro exercicio pendente. Devolve false quando nao falta nenhum. */
    fun selectNextPendingExercise(): Boolean {
        prefs.edit().remove(EFFORT_PENDING_KEY).apply()
        selectedExerciseIndex = firstIncompleteExerciseIndex() ?: return false
        prefs.edit().putInt("selected_exercise", selectedExerciseIndex).apply()
        return true
    }

    fun finishStrengthWorkout(): JSONObject {
        val completion = saveStrengthSessionCompletion()
        cues.cancelRestAlert()
        prefs.edit()
            .putString("last_finished_day", dayKey())
            .remove("strength_session_started_at_ms")
            .remove("strength_session_identity")
            .remove(LAST_ACTION_KEY)
            .remove(EFFORT_PENDING_KEY)
            .remove("rest_timer_end_at")
            .remove("rest_timer_duration_secs")
            .remove("rest_timer_exercise")
            .remove("rest_timer_notified")
            .apply()
        return completion
    }

    fun beginRunningWorkout(workout: RunningWorkout) {
        val firstStage = workout.stages.firstOrNull() ?: return
        val countdownEndAt = now() + 5000L
        selectedRunId = workout.id
        prefs.edit()
            .putString("selected_run_id", workout.id)
            .putString("running_active_id", workout.id)
            .putString("running_active_readiness", if (scheduledDayFor(workout) == dayKey()) runReadiness() else "")
            .putString("running_active_share", (runningWorkoutById(workout.id)?.let(::returnShareFor) ?: 1.0).toString())
            .putInt("running_active_stage", 0)
            .putString("running_active_distance_done", "0.0")
            .putString("running_active_speed", firstStage.speedKmh.toString())
            .putString("running_active_stage_speeds", runStageSpeedArray(workout).toString())
            .putLong("running_active_last_tick_at", countdownEndAt)
            .putLong("running_countdown_end_at", countdownEndAt)
            .putLong("running_active_started_at_ms", countdownEndAt)
            .putLong("running_active_paused_total_ms", 0L)
            .putBoolean("running_active_paused", false)
            .putBoolean("running_detail_open", false)
            .putBoolean("running_full_plan_open", false)
            .putBoolean("running_settings_open", false)
            .putBoolean("running_forecast_open", false)
            .putString("running_session_started_at", timestamp())
            .remove("running_active_pause_started_at")
            .remove("running_start_announced")
            .remove("running_30_announced_key")
            .remove("running_10_announced_key")
            .apply()
    }

    fun adjustActiveRunSpeed(delta: Double) {
        val workout = activeRunningWorkout() ?: return
        if (updateActiveRunProgress()) return
        val speed = (currentActiveRunSpeed(workout) + delta).coerceIn(4.0, 18.0)
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val stageSpeeds = safeArray("running_active_stage_speeds")
        while (stageSpeeds.length() < workout.stages.size) {
            stageSpeeds.put(workout.stages[stageSpeeds.length()].speedKmh)
        }
        stageSpeeds.put(stageIndex, roundSpeed(speed))
        prefs.edit()
            .putString("running_active_speed", speed.toString())
            .putString("running_active_stage_speeds", stageSpeeds.toString())
            .apply()
        cues.say("Velocidade ajustada para " + speakableSpeed(speed) + ".")
    }

    fun finishCurrentRunStage() {
        val workout = activeRunningWorkout() ?: return
        if (updateActiveRunProgress()) return
        val currentStage = prefs.getInt("running_active_stage", 0)
        if (currentStage >= workout.stages.lastIndex) {
            val elapsed = activeRunElapsedSeconds()
            val distance = totalRunDistance(workout)
            val log = saveRunCompletion(
                workout,
                manual = false,
                distanceOverride = distance,
                elapsedSecondsOverride = elapsed,
                completedStagesOverride = workout.stages.size,
            )
            if (log != null) announceRunCompletion(distance, elapsed, completed = true)
            clearActiveRun()
            if (log != null) pendingRunSummary = log
            return
        }
        val nextStage = currentStage + 1
        prefs.edit()
            .putInt("running_active_stage", nextStage)
            .putString("running_active_distance_done", "0.0")
            .putString("running_active_speed", workout.stages[nextStage].speedKmh.toString())
            .putLong("running_active_last_tick_at", now())
            .remove("running_30_announced_key")
            .remove("running_10_announced_key")
            .apply()
        cues.say("Próxima etapa: " + speakableStageCue(workout.stages[nextStage]) + ".")
    }

    fun toggleActiveRunPause() {
        val workout = activeRunningWorkout() ?: return
        if (activeRunCountdownSeconds() > 0L) return
        val now = now()
        if (isActiveRunPaused()) {
            val pausedAt = prefs.getLong("running_active_pause_started_at", now)
            val pausedTotal = prefs.getLong("running_active_paused_total_ms", 0L) + max(0L, now - pausedAt)
            prefs.edit()
                .putBoolean("running_active_paused", false)
                .putLong("running_active_paused_total_ms", pausedTotal)
                .putLong("running_active_last_tick_at", now)
                .remove("running_active_pause_started_at")
                .apply()
            cues.say("Treino retomado.")
        } else {
            if (updateActiveRunProgress()) return
            prefs.edit()
                .putBoolean("running_active_paused", true)
                .putLong("running_active_pause_started_at", now)
                .putLong("running_active_last_tick_at", now)
                .apply()
            cues.say("Treino pausado.")
        }
    }

    fun finishActiveRunningWorkout(workout: RunningWorkout) {
        if (updateActiveRunProgress()) return
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val distance = activeRunCompletedDistance(workout)
        val elapsed = activeRunElapsedSeconds()
        val log = saveRunCompletion(
            workout,
            manual = false,
            distanceOverride = distance,
            elapsedSecondsOverride = elapsed,
            completedStagesOverride = stageIndex,
        )
        if (log != null) announceRunCompletion(distance, elapsed, completed = false)
        clearActiveRun()
        if (log != null) pendingRunSummary = log
    }

    private fun announceRunTransitionIfNeeded(workout: RunningWorkout, stageIndex: Int, remainingSeconds: Long) {
        val key = workout.id + ":" + stageIndex
        if (remainingSeconds in 28L..30L && prefs.getString("running_30_announced_key", "") != key) {
            val message = if (stageIndex < workout.stages.lastIndex) {
                "Em 30 segundos, você termina " + workout.stages[stageIndex].title + ". Depois: " +
                    speakableStageCue(workout.stages[stageIndex + 1]) + "."
            } else {
                "Em 30 segundos, você termina a última etapa e conclui o treino."
            }
            prefs.edit().putString("running_30_announced_key", key).apply()
            cues.say(message)
        }
        if (prefs.getBoolean("running_voice_10_seconds", true) &&
            remainingSeconds in 8L..10L && prefs.getString("running_10_announced_key", "") != key) {
            val message = if (stageIndex < workout.stages.lastIndex) {
                "Dez segundos. Prepare para " + workout.stages[stageIndex + 1].title + "."
            } else {
                "Dez segundos para concluir o treino."
            }
            prefs.edit().putString("running_10_announced_key", key).apply()
            cues.say(message)
        }
    }

    fun repeatCurrentRunCue(workout: RunningWorkout) {
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val stage = workout.stages[stageIndex]
        val speed = currentActiveRunSpeed(workout)
        val remaining = activeRunStageRemainingKm(workout)
        val next = if (stageIndex < workout.stages.lastIndex) {
            " Próxima etapa: " + speakableStageCue(workout.stages[stageIndex + 1]) + "."
        } else {
            " Esta é a última etapa."
        }
        cues.say(
            "Etapa atual: " + stage.title + ", restam " + speakableDistance(remaining) +
                ", a " + speakableSpeed(speed) + "." + next,
        )
    }

    private fun announceRunCompletion(distance: Double, seconds: Long, completed: Boolean) {
        val status = if (completed) "Treino concluído." else "Treino encerrado."
        cues.say(
            status + " Distância " + speakableDistance(distance) + ". Tempo " + speakableDuration(seconds) + ".",
        )
    }

    fun startRestTimer(seconds: Int, exercise: String) {
        if (seconds <= 0) return
        cues.cancelRestAlert()
        prefs.edit()
            .putLong("rest_timer_end_at", now() + seconds * 1000L)
            .putInt("rest_timer_duration_secs", seconds)
            .putString("rest_timer_exercise", exercise)
            .putBoolean("rest_timer_notified", false)
            .apply()
        markStrengthAction()
    }

    fun adjustRestTime(seconds: Int): Boolean {
        val now = now()
        val currentEnd = prefs.getLong("rest_timer_end_at", 0L)
        if (currentEnd <= now && seconds < 0) {
            return false
        }
        val currentRemaining = if (currentEnd > now) restTimerRemainingSeconds() else 0L
        val adjustedRemaining = (currentRemaining + seconds).coerceAtLeast(0L)
        val currentDuration = prefs.getInt("rest_timer_duration_secs", currentRemaining.toInt())
        val adjustedDuration = if (currentEnd > now) {
            (currentDuration + seconds).coerceAtLeast(0)
        } else {
            adjustedRemaining.toInt()
        }
        prefs.edit()
            .putLong("rest_timer_end_at", now + adjustedRemaining * 1000L)
            .putInt("rest_timer_duration_secs", adjustedDuration)
            .putString("rest_timer_exercise", prefs.getString("rest_timer_exercise", currentExercise().name) ?: currentExercise().name)
            .putBoolean("rest_timer_notified", false)
            .apply()
        if (adjustedRemaining <= 0L) notifyRestTimerFinishedIfNeeded()
        markStrengthAction()
        return true
    }

    fun clearRestTimer() {
        prefs.edit()
            .remove("rest_timer_end_at")
            .remove("rest_timer_duration_secs")
            .remove("rest_timer_exercise")
            .remove("rest_timer_notified")
            .apply()
        cues.cancelRestAlert()
    }

    /** Avisa uma vez o fim do descanso. Um descanso que acabou ha muito tempo, com o app fechado, passa em silencio. */
    private fun notifyRestTimerFinishedIfNeeded(): Boolean {
        if (!isRestPending()) return false
        val late = now() - prefs.getLong("rest_timer_end_at", 0L)
        if (late < 0L) return false
        prefs.edit().putBoolean("rest_timer_notified", true).apply()
        if (late <= LATE_REST_MS) cues.restFinished()
        return true
    }

    /** Ha um descanso contando ou que terminou e ainda nao foi avisado. */
    fun isRestPending(): Boolean =
        prefs.getLong("rest_timer_end_at", 0L) > 0L && !prefs.getBoolean("rest_timer_notified", false)

    private companion object {
        const val LAST_ACTION_KEY = "strength_last_action_at_ms"
        const val EFFORT_PENDING_KEY = "strength_effort_pending"
        const val STRENGTH_IDLE_MS = 30L * 60L * 1000L
        const val LATE_REST_MS = 60_000L
        const val INTERRUPTED_RUN_MS = 60_000L
    }
}
