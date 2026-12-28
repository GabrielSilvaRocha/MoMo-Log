package br.com.mo2log.mobile.wear

import br.com.mo2log.mobile.watch.Mo2WatchExercise
import br.com.mo2log.mobile.watch.Mo2WatchState
import java.util.Locale

/** Onde a pessoa esta. O que aparece depende tambem do estado do celular. */
enum class WatchPage { Home, Workout, Exercises, AdjustLoad, AdjustReps, ConfirmFinish }

enum class WatchScreen { Loading, Offline, Home, Series, Adjust, Rest, Effort, Exercises, ConfirmFinish, Summary }

/** Regras de tela e de valores, sem Android. */
object WatchRules {
    /** [reachable] e null enquanto o relogio ainda procura o celular. */
    fun screen(page: WatchPage, state: Mo2WatchState?, today: String, reachable: Boolean?, now: Long): WatchScreen {
        val current = state?.takeIf { it.day == today }
        val resting = current != null && current.restEndAt > now
        if (reachable == false) return if (resting && page != WatchPage.Home) WatchScreen.Rest else WatchScreen.Offline
        if (current == null) return WatchScreen.Loading
        if (page == WatchPage.Home) return WatchScreen.Home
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
}
