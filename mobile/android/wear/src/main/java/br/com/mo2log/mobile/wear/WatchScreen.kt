package br.com.mo2log.mobile.wear

import br.com.mo2log.mobile.watch.Mo2WatchActiveRun
import br.com.mo2log.mobile.watch.Mo2WatchExercise
import br.com.mo2log.mobile.watch.Mo2WatchState
import java.util.Locale
import kotlin.math.roundToInt

/** Onde a pessoa esta. O que aparece depende tambem do estado do celular. */
enum class WatchPage { Home, Workout, Exercises, AdjustLoad, AdjustReps, ConfirmFinish, Run, RunControls, ConfirmRunEnd }

enum class WatchScreen {
    Loading, Offline, Home, Series, Adjust, Rest, Effort, Exercises, ConfirmFinish, Summary,
    RunReady, RunCountdown, RunStage, RunChange, RunPaused, RunControls, ConfirmRunEnd, RunSummary,
}

/** Ponto da corrida neste instante, contado a partir do ultimo estado do celular. */
data class RunNow(val stage: Int, val left: Long, val total: Long, val counting: Boolean = false, val finished: Boolean = false)

/** Regras de tela e de valores, sem Android. */
object WatchRules {
    /** [reachable] e null enquanto o relogio ainda procura o celular. */
    fun screen(
        page: WatchPage, state: Mo2WatchState?, today: String, reachable: Boolean?, now: Long, stageJustChanged: Boolean = false,
    ): WatchScreen {
        val current = state?.takeIf { isCurrent(it, today, now) }
        val run = current?.activeRun
        if (page in RUN_PAGES && run != null) return runScreen(page, run, reachable, now, stageJustChanged)
        val resting = current != null && current.restEndAt > now
        if (reachable == false) return if (resting && page != WatchPage.Home) WatchScreen.Rest else WatchScreen.Offline
        if (current == null) return WatchScreen.Loading
        if (page == WatchPage.Home) return WatchScreen.Home
        if (page in RUN_PAGES) return when {
            current.run != null && !current.run.done && current.run.stages.isNotEmpty() -> WatchScreen.RunReady
            current.runSummary != null -> WatchScreen.RunSummary
            else -> WatchScreen.Home
        }
        val workout = current.workout ?: return if (current.summary != null) WatchScreen.Summary else WatchScreen.Home
        if (workout.askEffort) return WatchScreen.Effort
        val hasOpenSet = workout.exercises[workout.current].nextSet >= 0
        return when (page) {
            WatchPage.Exercises -> WatchScreen.Exercises
            WatchPage.ConfirmFinish -> WatchScreen.ConfirmFinish
            WatchPage.AdjustLoad, WatchPage.AdjustReps -> if (hasOpenSet) WatchScreen.Adjust else WatchScreen.Series
            else -> if (resting) WatchScreen.Rest else WatchScreen.Series
        }
    }

    /** Sem o celular a corrida segue contando aqui, mas nada pode ser mudado. */
    private fun runScreen(page: WatchPage, run: Mo2WatchActiveRun, reachable: Boolean?, now: Long, stageJustChanged: Boolean): WatchScreen {
        val at = runNow(run, now)
        return when {
            at.counting -> WatchScreen.RunCountdown
            page == WatchPage.RunControls && reachable != false -> WatchScreen.RunControls
            page == WatchPage.ConfirmRunEnd && reachable != false -> WatchScreen.ConfirmRunEnd
            run.paused -> WatchScreen.RunPaused
            stageJustChanged && !at.finished -> WatchScreen.RunChange
            else -> WatchScreen.RunStage
        }
    }

    /** O estado de ontem nao vale, a nao ser em uma corrida que atravessou a meia-noite. */
    fun isCurrent(state: Mo2WatchState, today: String, now: Long): Boolean =
        state.day == today || state.activeRun?.let { !it.paused && !runNow(it, now).finished } == true

    fun runNow(run: Mo2WatchActiveRun, now: Long): RunNow {
        if (!run.paused && now < run.startAt) return RunNow(0, run.startAt - now, COUNTDOWN_MS, counting = true)
        if (run.paused) return RunNow(run.stage, run.leftMillis, run.stages[run.stage].millis)
        var stage = run.stage
        var end = run.stageEndAt
        while (now >= end && stage < run.stages.lastIndex) {
            stage += 1
            end += run.stages[stage].millis
        }
        return RunNow(stage, (end - now).coerceAtLeast(0L), run.stages[stage].millis, finished = now >= end)
    }

    /** O aviso que cabe agora. Um que passou ha mais de um minuto fica em silencio. */
    fun cue(state: Mo2WatchState, now: Long): WatchCue? {
        val run = state.activeRun
        if (run != null) {
            val at = runNow(run, now)
            if (run.paused || at.counting) return null
            if (at.finished) {
                val end = run.stageEndAt + run.stages.drop(run.stage + 1).sumOf { it.millis }
                return if (now - end <= LATE_CUE_MS) runCue(run, "fim", CueKind.RunEnd) else null
            }
            return if (at.total - at.left > LATE_CUE_MS) null
            else runCue(run, at.stage.toString(), if (at.stage == 0) CueKind.RunStart else CueKind.Stage)
        }
        return if (state.restEndAt > 0L && now - state.restEndAt in 0L..LATE_CUE_MS) restCue(state) else null
    }

    /** O celular pode encerrar a corrida ou o descanso um instante antes do relogio. */
    fun endedCue(before: Mo2WatchState, after: Mo2WatchState, now: Long): WatchCue? {
        val run = before.activeRun
        if (run != null && after.activeRun == null && after.runSummary != null && after.runSummary != before.runSummary) {
            return runCue(run, "fim", CueKind.RunEnd)
        }
        val left = before.restEndAt - now
        return if (before.restEndAt > 0L && after.restEndAt == 0L && left in -LATE_CUE_MS..EARLY_REST_MS) restCue(before) else null
    }

    fun nextCueAt(state: Mo2WatchState, now: Long): Long? {
        val run = state.activeRun ?: return state.restEndAt.takeIf { it > now }
        if (run.paused) return null
        val at = runNow(run, now)
        return if (at.finished) null else now + at.left
    }

    private fun runCue(run: Mo2WatchActiveRun, step: String, kind: CueKind) = WatchCue("corrida:" + run.startAt + ":" + step, kind)

    private fun restCue(state: Mo2WatchState) = WatchCue("descanso:" + state.restEndAt, CueKind.RestEnd)

    fun stageLine(run: Mo2WatchActiveRun, stage: Int): String =
        run.stages[stage].title + if (run.stages.size > 1) " · " + (stage + 1) + " de " + run.stages.size else ""

    fun speed(value: Double): String = String.format(PT_BR, "%.1f", value)

    fun km(value: Double): String = String.format(PT_BR, "%.2f km", value)

    fun pace(speed: Double): String = if (speed <= 0.0) "-" else countdown((3600.0 / speed).roundToInt() * 1000L)

    /** Os mesmos limites do celular. */
    fun nextSpeed(value: Double, direction: Int): Double = ((value * 10.0).roundToInt() + direction).coerceIn(40, 180) / 10.0

    fun duration(seconds: Long): String =
        if (seconds < 3600L) countdown(seconds * 1000L)
        else (seconds / 3600L).toString() + ":" + (seconds % 3600L / 60L).toString().padStart(2, '0') + ":" + (seconds % 60L).toString().padStart(2, '0')

    fun number(text: String): Double = text.trim().replace(',', '.').toDoubleOrNull() ?: 0.0

    /** Com os pesos da academia cadastrados, anda por eles; sem eles, soma o passo. */
    fun nextLoad(exercise: Mo2WatchExercise, value: Double, direction: Int, step: Double): Double {
        val weights = exercise.weights
        if (weights.isEmpty()) return (value + direction * step).coerceIn(0.0, 1000.0)
        return (if (direction > 0) weights.filter { it > value + 0.001 }.minOrNull() else weights.filter { it < value - 0.001 }.maxOrNull()) ?: value
    }

    fun nextReps(value: Double, direction: Int): Double = (value + direction).coerceIn(1.0, 200.0)

    fun display(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale("pt", "BR"), "%.2f", value).trimEnd('0')

    /** Formato em que o celular guarda. */
    fun stored(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value).trimEnd('0')

    fun setLine(exercise: Mo2WatchExercise): String {
        val set = exercise.sets.getOrNull(exercise.nextSet) ?: return exercise.name
        return "Série " + (exercise.nextSet + 1) + " · " + display(number(set.load)) + " kg × " + set.reps
    }

    fun countdown(millis: Long): String {
        val seconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
        return (seconds / 60L).toString() + ":" + (seconds % 60L).toString().padStart(2, '0')
    }

    private val PT_BR = Locale("pt", "BR")
    private val RUN_PAGES = setOf(WatchPage.Run, WatchPage.RunControls, WatchPage.ConfirmRunEnd)
    private const val COUNTDOWN_MS = 5_000L
    private const val LATE_CUE_MS = 60_000L

    /** Pular o descanso nos ultimos segundos tambem vibra; perder o aviso seria pior. */
    private const val EARLY_REST_MS = 2_000L
}
