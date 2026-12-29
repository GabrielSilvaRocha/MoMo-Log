package br.com.mo2log.mobile.watch

import org.json.JSONArray
import org.json.JSONObject

/** Enderecos do canal entre celular e relogio. Os dois apps compilam este arquivo. */
object Mo2WatchChannel {
    const val STATE_PATH = "/mo2log/state"
    const val COMMAND_PATH = "/mo2log/command"
    const val STATE_KEY = "json"

    /** Hora do celular no envio, para o relogio descontar a diferenca entre os dois. */
    const val SENT_AT_KEY = "sent_at"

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

data class Mo2WatchStage(val title: String, val km: Double, val speed: Double) {
    val millis: Long get() = if (speed <= 0.0) 0L else (km / speed * 3_600_000.0).toLong()
}

/** Corrida marcada para hoje. */
data class Mo2WatchRun(val id: String, val title: String, val stages: List<Mo2WatchStage>, val done: Boolean) {
    val km: Double get() = stages.sumOf { it.km }
}

/**
 * Corrida em andamento. O celular envia so quando algo muda; entre um envio e outro o relogio conta pelos horarios.
 * A velocidade da etapa atual ja vem com o ajuste feito na corrida.
 */
data class Mo2WatchActiveRun(
    val id: String,
    val title: String,
    val stages: List<Mo2WatchStage>,
    val stage: Int,
    /** Fim da contagem de cinco segundos. */
    val startAt: Long,
    val stageEndAt: Long,
    val paused: Boolean,
    /** Tempo que falta na etapa; vale quando pausada. */
    val leftMillis: Long,
)

/** Ultima corrida guiada salva hoje. */
data class Mo2WatchRunSummary(val km: Double, val seconds: Long)

/** Tudo o que o relogio mostra. Sempre montado pelo celular. */
data class Mo2WatchState(
    val day: String,
    val dayName: String,
    val plans: List<Mo2WatchPlan>,
    val run: Mo2WatchRun? = null,
    val activeRun: Mo2WatchActiveRun? = null,
    val runSummary: Mo2WatchRunSummary? = null,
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
        .put("run", run?.let { JSONObject().put("id", it.id).put("title", it.title).put("stages", stagesJson(it.stages)).put("done", it.done) })
        .put("active_run", activeRun?.let {
            JSONObject().put("id", it.id).put("title", it.title).put("stages", stagesJson(it.stages)).put("stage", it.stage)
                .put("start_at", it.startAt).put("stage_end_at", it.stageEndAt).put("paused", it.paused).put("left", it.leftMillis)
        })
        .put("run_summary", runSummary?.let { JSONObject().put("km", it.km).put("seconds", it.seconds) })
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
                run = json.optJSONObject("run")?.let { Mo2WatchRun(it.optString("id"), it.getString("title"), stages(it), it.optBoolean("done")) },
                activeRun = json.optJSONObject("active_run")?.let {
                    val stages = stages(it)
                    require(stages.isNotEmpty())
                    Mo2WatchActiveRun(
                        it.getString("id"), it.optString("title"), stages, it.optInt("stage").coerceIn(stages.indices),
                        it.getLong("start_at"), it.getLong("stage_end_at"), it.optBoolean("paused"), it.optLong("left"),
                    )
                },
                runSummary = json.optJSONObject("run_summary")?.let { Mo2WatchRunSummary(it.optDouble("km", 0.0), it.optLong("seconds")) },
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

        private fun stagesJson(stages: List<Mo2WatchStage>) =
            JSONArray(stages.map { JSONObject().put("title", it.title).put("km", it.km).put("speed", it.speed) })

        private fun stages(json: JSONObject): List<Mo2WatchStage> = (json.optJSONArray("stages") ?: JSONArray()).objects().map {
            Mo2WatchStage(it.optString("title"), it.optDouble("km", 0.0), it.optDouble("speed", 0.0))
        }

        private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
    }
}

/** Um toque no relogio. O dia e o treino evitam que um toque atrasado caia no lugar errado. */
data class Mo2WatchCommand(
    val id: String,
    val type: Type,
    val day: String = "",
    /** Treino de musculacao ou corrida. */
    val planId: String = "",
    /** Exercicio ou etapa que o relogio mostrava. */
    val exercise: Int = -1,
    val set: Int = -1,
    val load: String = "",
    val reps: String = "",
    /** Segundos somados ao descanso, velocidade em decimos de km/h, ou repeticoes que ainda dava (-1: pulou a pergunta). */
    val value: Int = 0,
) {
    enum class Type {
        Refresh, Open, SelectExercise, SaveValues, CompleteSet, Effort, AddRest, SkipRest, Finish,
        StartRun, SetRunSpeed, NextStage, PauseRun, ResumeRun, FinishRun,
    }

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
