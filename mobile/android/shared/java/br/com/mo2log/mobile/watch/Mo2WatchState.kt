package br.com.mo2log.mobile.watch

import org.json.JSONArray
import org.json.JSONObject

/** Enderecos do canal entre celular e relogio. Os dois apps compilam este arquivo. */
object Mo2WatchChannel {
    const val STATE_PATH = "/mo2log/state"
    const val COMMAND_PATH = "/mo2log/command"
    const val STATE_KEY = "json"

    /** Anunciadas em res/values/wear.xml de cada app. */
    const val PHONE_CAPABILITY = "mo2log_phone"
    const val WATCH_CAPABILITY = "mo2log_watch"
}

data class Mo2WatchPlan(val id: String, val title: String, val exercises: Int, val done: Boolean)

data class Mo2WatchSet(val load: String, val reps: String, val done: Boolean)

data class Mo2WatchExercise(val name: String, val sets: List<Mo2WatchSet>, val weights: List<Double> = emptyList()) {
    val doneSets: Int get() = sets.count { it.done }
    val completed: Boolean get() = sets.isNotEmpty() && doneSets == sets.size
    val nextSet: Int get() = sets.indexOfFirst { !it.done }
}

/** Treino aberto no celular. */
data class Mo2WatchWorkout(
    val planId: String,
    val title: String,
    val current: Int,
    val exercises: List<Mo2WatchExercise>,
    /** Houve toque ha pouco tempo; so entao o atalho aparece no mostrador. */
    val inProgress: Boolean,
    /** O exercicio atual acabou e falta responder quantas repeticoes ainda dava. */
    val askEffort: Boolean,
)

data class Mo2WatchSummary(val planId: String, val sets: Int, val seconds: Long)

data class Mo2WatchRun(val title: String, val detail: String, val done: Boolean)

/** Tudo o que o relogio mostra. Sempre montado pelo celular. */
data class Mo2WatchState(
    val day: String,
    val dayName: String,
    val plans: List<Mo2WatchPlan>,
    val run: Mo2WatchRun? = null,
    val workout: Mo2WatchWorkout? = null,
    val summary: Mo2WatchSummary? = null,
    val restEndAt: Long = 0L,
    val restSeconds: Int = 0,
    /** Ultimo toque do relogio que o celular ja tratou. */
    val ack: String = "",
) {
    fun toJson(): String = JSONObject()
        .put("day", day)
        .put("day_name", dayName)
        .put("plans", JSONArray(plans.map {
            JSONObject().put("id", it.id).put("title", it.title).put("exercises", it.exercises).put("done", it.done)
        }))
        .put("run", run?.let { JSONObject().put("title", it.title).put("detail", it.detail).put("done", it.done) })
        .put("workout", workout?.let { workout ->
            JSONObject()
                .put("plan", workout.planId)
                .put("title", workout.title)
                .put("current", workout.current)
                .put("in_progress", workout.inProgress)
                .put("ask_effort", workout.askEffort)
                .put("exercises", JSONArray(workout.exercises.map { exercise ->
                    JSONObject()
                        .put("name", exercise.name)
                        .put("weights", JSONArray(exercise.weights))
                        .put("sets", JSONArray(exercise.sets.map {
                            JSONObject().put("load", it.load).put("reps", it.reps).put("done", it.done)
                        }))
                }))
        })
        .put("summary", summary?.let { JSONObject().put("plan", it.planId).put("sets", it.sets).put("seconds", it.seconds) })
        .put("rest_end_at", restEndAt)
        .put("rest_seconds", restSeconds)
        .put("ack", ack)
        .toString()

    companion object {
        /** Null quando o texto nao e um estado valido, por exemplo de outra versao do app. */
        fun fromJson(text: String): Mo2WatchState? = runCatching {
            val json = JSONObject(text)
            Mo2WatchState(
                day = json.getString("day"),
                dayName = json.optString("day_name"),
                plans = json.getJSONArray("plans").objects().map {
                    Mo2WatchPlan(it.getString("id"), it.getString("title"), it.optInt("exercises"), it.optBoolean("done"))
                },
                run = json.optJSONObject("run")?.let { Mo2WatchRun(it.getString("title"), it.optString("detail"), it.optBoolean("done")) },
                workout = json.optJSONObject("workout")?.let { workout ->
                    val exercises = workout.getJSONArray("exercises").objects().map { exercise ->
                        val weights = exercise.optJSONArray("weights") ?: JSONArray()
                        Mo2WatchExercise(
                            exercise.getString("name"),
                            exercise.getJSONArray("sets").objects().map {
                                Mo2WatchSet(it.optString("load"), it.optString("reps"), it.optBoolean("done"))
                            },
                            (0 until weights.length()).map(weights::getDouble),
                        )
                    }
                    require(exercises.isNotEmpty())
                    Mo2WatchWorkout(
                        workout.getString("plan"), workout.optString("title"),
                        workout.optInt("current").coerceIn(exercises.indices), exercises,
                        workout.optBoolean("in_progress"), workout.optBoolean("ask_effort"),
                    )
                },
                summary = json.optJSONObject("summary")?.let { Mo2WatchSummary(it.getString("plan"), it.optInt("sets"), it.optLong("seconds")) },
                restEndAt = json.optLong("rest_end_at"),
                restSeconds = json.optInt("rest_seconds"),
                ack = json.optString("ack"),
            )
        }.getOrNull()

        private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
    }
}

/** Um toque no relogio. O dia e o treino evitam que um toque atrasado caia no lugar errado. */
data class Mo2WatchCommand(
    val id: String,
    val type: Type,
    val day: String = "",
    val planId: String = "",
    val exercise: Int = -1,
    val set: Int = -1,
    val load: String = "",
    val reps: String = "",
    /** Segundos somados ao descanso, ou repeticoes que ainda dava; -1 quando a pessoa pulou a pergunta. */
    val value: Int = 0,
) {
    enum class Type { Refresh, Open, SelectExercise, SaveValues, CompleteSet, Effort, AddRest, SkipRest, Finish }

    fun toJson(): String = JSONObject()
        .put("id", id).put("type", type.name).put("day", day).put("plan", planId)
        .put("exercise", exercise).put("set", set).put("load", load).put("reps", reps).put("value", value)
        .toString()

    companion object {
        fun fromJson(text: String): Mo2WatchCommand? = runCatching {
            val json = JSONObject(text)
            Mo2WatchCommand(
                id = json.getString("id"),
                type = Type.valueOf(json.getString("type")),
                day = json.optString("day"),
                planId = json.optString("plan"),
                exercise = json.optInt("exercise", -1),
                set = json.optInt("set", -1),
                load = json.optString("load"),
                reps = json.optString("reps"),
                value = json.optInt("value"),
            )
        }.getOrNull()
    }
}
