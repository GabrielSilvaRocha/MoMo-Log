package br.com.mo2log.mobile

import br.com.mo2log.mobile.watch.Mo2WatchCommand
import br.com.mo2log.mobile.watch.Mo2WatchExercise
import br.com.mo2log.mobile.watch.Mo2WatchPlan
import br.com.mo2log.mobile.watch.Mo2WatchRun
import br.com.mo2log.mobile.watch.Mo2WatchSet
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
        val run = session.todayRunningWorkout()?.takeIf { session.scheduledDayFor(it) == session.dayKey() }
        return Mo2WatchState(
            day = session.dayKey(),
            dayName = session.weekdayNames()[session.todayWeekday() - 1],
            plans = planIndicesForToday(open).map { index ->
                val item = session.plans[index]
                Mo2WatchPlan(item.id, title(item), item.exercises.size, session.isPlanCompletedToday(item))
            },
            run = run?.let {
                Mo2WatchRun(
                    it.title,
                    session.formatKm(session.totalRunDistance(it)) + " · " + session.formatDuration(session.estimatedWorkoutSeconds(it)),
                    session.isRunWorkoutCompleted(it),
                )
            },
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

    /** O celular pode estar em outro exercicio; o toque vale para o que o relogio mostrava. */
    private fun onExercise(command: Mo2WatchCommand, action: () -> Boolean): Boolean {
        if (command.exercise !in session.currentPlan().exercises.indices) return false
        if (command.exercise != session.selectedExerciseIndex) session.selectExercise(command.exercise)
        return action()
    }

    private fun planIndicesForToday(open: Boolean): List<Int> {
        val today = if (session.isRaceEve(session.dayKey())) emptyList()
        else session.plans.indices.filter { session.workoutPlanDayIndex(session.plans[it], it) == session.todayWeekday() }
        val current = session.selectedPlanIndex.coerceIn(session.plans.indices)
        return if (open && session.isStrengthInProgress() && current !in today) listOf(current) + today else today
    }

    private fun title(plan: WorkoutPlan): String =
        session.workoutFocusText(plan.focus).ifBlank { plan.title }

    private companion object {
        const val MAX_HANDLED = 30
    }
}
