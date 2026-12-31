package br.com.mo2log.mobile

import br.com.mo2log.mobile.watch.Mo2WatchActiveRun
import br.com.mo2log.mobile.watch.Mo2WatchCommand
import br.com.mo2log.mobile.watch.Mo2WatchExercise
import br.com.mo2log.mobile.watch.Mo2WatchPlan
import br.com.mo2log.mobile.watch.Mo2WatchRun
import br.com.mo2log.mobile.watch.Mo2WatchRunSummary
import br.com.mo2log.mobile.watch.Mo2WatchSet
import br.com.mo2log.mobile.watch.Mo2WatchStage
import br.com.mo2log.mobile.watch.Mo2WatchState
import br.com.mo2log.mobile.watch.Mo2WatchSummary
import br.com.mo2log.mobile.watch.Mo2WatchWorkout

/** Traduz o treino para o relogio e aplica os toques dele pelas mesmas regras da tela do celular. */
class Mo2WatchBridge(private val session: Mo2TrainingSession) {
    private val handled = ArrayDeque<String>()

    fun state(): Mo2WatchState {
        val completion = session.currentStrengthSessionCompletion()
        val plan = session.currentPlan()
        val open = completion == null && session.isStrengthSessionOpen()
        val resting = session.restTimerRemainingSeconds() > 0L
        return Mo2WatchState(
            day = session.dayKey(),
            dayName = session.weekdayNames()[session.todayWeekday() - 1],
            plans = planIndicesForToday(open).map { index ->
                val item = session.plans[index]
                Mo2WatchPlan(item.id, title(item), item.exercises.size, session.isPlanCompletedToday(item))
            },
            run = session.runScheduledToday()?.let { Mo2WatchRun(it.id, runTitle(it), stages(it), session.isRunWorkoutCompleted(it)) },
            activeRun = session.activeRunningWorkout()?.takeIf { it.stages.isNotEmpty() }?.let(::activeRun),
            runSummary = session.lastGuidedRunToday()?.let { Mo2WatchRunSummary(it.optDouble("distance", 0.0), it.optLong("duration_seconds")) },
            workout = if (!open) null else Mo2WatchWorkout(
                planId = plan.id,
                title = title(plan),
                current = session.selectedExerciseIndex.coerceIn(plan.exercises.indices),
                exercises = plan.exercises.mapIndexed { index, exercise ->
                    val sets = session.plannedSetsForExercise(index)
                    Mo2WatchExercise(
                        exercise.name,
                        (0 until sets.length()).map(sets::getJSONObject).map {
                            Mo2WatchSet(it.optString("load"), it.optString("reps"), it.optBoolean("done", false))
                        },
                        session.customAvailableWeightsFor(exercise).orEmpty(),
                    )
                },
                inProgress = session.isStrengthInProgress(),
                askEffort = session.isEffortPending(),
            ),
            summary = completion?.let { Mo2WatchSummary(plan.id, it.optInt("completed_sets"), it.optLong("duration_seconds")) },
            restEndAt = if (resting) session.prefs.getLong("rest_timer_end_at", 0L) else 0L,
            restSeconds = if (resting) session.prefs.getInt("rest_timer_duration_secs", 0) else 0,
            ack = handled.lastOrNull().orEmpty(),
        )
    }

    /** Devolve true quando algo mudou. Um toque repetido ou de outro dia e ignorado; o relogio recebe o estado atual. */
    fun apply(command: Mo2WatchCommand): Boolean {
        if (command.id in handled) return false
        handled.addLast(command.id)
        while (handled.size > MAX_HANDLED) handled.removeFirst()
        if (command.type == Mo2WatchCommand.Type.Refresh || command.day != session.dayKey()) return false
        if (command.type == Mo2WatchCommand.Type.Open) return session.openStrengthPlan(command.planId)
        if (command.type in RUN_COMMANDS) return applyToRun(command)

        if (!session.isStrengthSessionOpen() || session.currentStrengthSessionCompletion() != null) return false
        if (session.currentPlan().id != command.planId) return false
        return when (command.type) {
            Mo2WatchCommand.Type.SelectExercise -> session.selectExercise(command.exercise)
            Mo2WatchCommand.Type.SaveValues -> onExercise(command) {
                session.savePendingSetValues(command.set, command.load, command.reps)
                true
            }
            Mo2WatchCommand.Type.CompleteSet -> onExercise(command) {
                session.completePlannedSet(command.set, command.load, command.reps) != Mo2SetResult.Ignored
            }
            Mo2WatchCommand.Type.Effort -> onExercise(command) {
                if (!session.isEffortPending()) return@onExercise false
                if (command.value >= 0) {
                    session.saveExerciseEffort(session.plannedSetLogIds(), command.value.coerceAtMost(Mo2LoadProgression.MaxReserveReps))
                }
                if (!session.selectNextPendingExercise()) session.finishStrengthWorkout()
                true
            }
            Mo2WatchCommand.Type.AddRest -> session.restTimerRemainingSeconds() > 0L && session.adjustRestTime(command.value)
            Mo2WatchCommand.Type.SkipRest -> {
                session.clearRestTimer()
                true
            }
            Mo2WatchCommand.Type.Finish -> {
                session.finishStrengthWorkout()
                true
            }
            else -> false
        }
    }

    /** A etapa e a pausa vao no toque para que dois toques seguidos nao pulem duas etapas nem desfacam a pausa. */
    private fun applyToRun(command: Mo2WatchCommand): Boolean {
        val active = session.activeRunningWorkout()
        if (command.type == Mo2WatchCommand.Type.StartRun) {
            val workout = session.runScheduledToday() ?: return false
            if (active != null || workout.id != command.planId || workout.stages.isEmpty() || session.isRunWorkoutCompleted(workout)) return false
            session.beginRunningWorkout(workout)
            return true
        }
        if (active == null || active.id != command.planId) return false
        // Poe a etapa em dia antes de comparar com a que o relogio mostrava.
        if (session.updateActiveRunProgress()) return true
        val counting = session.activeRunCountdownSeconds() > 0L
        val sameStage = session.activeRunStageIndex(active) == command.exercise
        when (command.type) {
            Mo2WatchCommand.Type.SetRunSpeed -> if (sameStage && command.value > 0) {
                session.adjustActiveRunSpeed(command.value / 10.0 - session.currentActiveRunSpeed(active))
            } else return false
            Mo2WatchCommand.Type.NextStage -> if (sameStage && !counting) session.finishCurrentRunStage() else return false
            Mo2WatchCommand.Type.PauseRun -> if (!counting && !session.isActiveRunPaused()) session.toggleActiveRunPause() else return false
            Mo2WatchCommand.Type.ResumeRun -> if (session.isActiveRunPaused()) session.toggleActiveRunPause() else return false
            Mo2WatchCommand.Type.FinishRun -> session.finishActiveRunningWorkout(active)
            else -> return false
        }
        return true
    }

    private fun activeRun(workout: RunningWorkout): Mo2WatchActiveRun {
        val stage = session.activeRunStageIndex(workout)
        val speed = session.currentActiveRunSpeed(workout)
        val left = if (speed <= 0.0) 0L else (session.activeRunStageRemainingKm(workout) / speed * 3_600_000.0).toLong()
        val lastTick = session.prefs.getLong("running_active_last_tick_at", 0L)
        val paused = session.isActiveRunPaused()
        return Mo2WatchActiveRun(
            id = workout.id,
            title = runTitle(workout),
            stages = stages(workout).mapIndexed { index, item -> if (index == stage) item.copy(speed = speed) else item },
            stage = stage,
            startAt = session.prefs.getLong("running_active_started_at_ms", 0L),
            // Arredondado para que um segundo a mais no cronometro nao vire outro envio.
            stageEndAt = if (paused) 0L else (lastTick + left + 250L) / 500L * 500L,
            paused = paused,
            leftMillis = if (paused) left else 0L,
        )
    }

    private fun stages(workout: RunningWorkout) = workout.stages.map { Mo2WatchStage(it.title, it.distanceKm, it.speedKmh) }

    /** A distancia aparece em outra linha do relogio, entao sai do nome. */
    private fun runTitle(workout: RunningWorkout): String = workout.title.substringBefore(" — ").trim()

    /** O celular pode estar em outro exercicio; o toque vale para o que o relogio mostrava. */
    private fun onExercise(command: Mo2WatchCommand, action: () -> Boolean): Boolean {
        if (command.exercise !in session.currentPlan().exercises.indices) return false
        if (command.exercise != session.selectedExerciseIndex) session.selectExercise(command.exercise)
        return action()
    }

    private fun planIndicesForToday(open: Boolean): List<Int> {
        val today = if (session.isRaceEve(session.dayKey())) emptyList()
        else session.plans.indices.filter {
            session.hasStrengthThisWeek(session.plans[it]) && session.strengthDay(session.plans[it], it) == session.todayWeekday()
        }
        val current = session.selectedPlanIndex.coerceIn(session.plans.indices)
        return if (open && session.isStrengthInProgress() && current !in today) listOf(current) + today else today
    }

    private fun title(plan: WorkoutPlan): String =
        session.workoutFocusText(plan.focus).ifBlank { plan.title }

    private companion object {
        const val MAX_HANDLED = 30
        val RUN_COMMANDS = setOf(
            Mo2WatchCommand.Type.StartRun, Mo2WatchCommand.Type.SetRunSpeed, Mo2WatchCommand.Type.NextStage,
            Mo2WatchCommand.Type.PauseRun, Mo2WatchCommand.Type.ResumeRun, Mo2WatchCommand.Type.FinishRun,
        )
    }
}
