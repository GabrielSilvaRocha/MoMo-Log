package br.com.mo2log.mobile

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Uma corrida gravada por outro app e lida do Conexao Saude. */
data class Mo2HealthRun(
    val id: String,
    val origin: String,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    /** Dia e hora no fuso em que a corrida aconteceu. */
    val day: String,
    val time: String,
    val distanceKm: Double,
    val durationSeconds: Long,
)

data class Mo2PlannedRun(val id: String, val day: String, val distanceKm: Double)

sealed interface Mo2RunImportStep {
    val run: Mo2HealthRun

    data class Add(override val run: Mo2HealthRun, val workoutId: String?) : Mo2RunImportStep

    /** @param measured a pessoa so tinha marcado a corrida a mao; agora ela tem os numeros reais. */
    data class Update(override val run: Mo2HealthRun, val logIndex: Int, val measured: Boolean) : Mo2RunImportStep
}

/** Decide o que fazer com cada corrida lida, para que ela apareca uma vez so e no treino certo. */
object Mo2RunImport {
    const val Source = "health_connect"
    const val Strava = "com.strava"

    private const val SameRunShare = 0.5
    private const val MinimumPlanShare = 0.5
    private const val SameDistanceShare = 0.15
    private const val MinimumDistanceKm = 0.2
    private val paceRange = 120L..1800L

    fun steps(
        logs: JSONArray,
        runs: List<Mo2HealthRun>,
        planned: List<Mo2PlannedRun>,
        ignored: List<LongRange>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Mo2RunImportStep> {
        val items = (0 until logs.length()).map(logs::getJSONObject)
        val steps = mutableListOf<Mo2RunImportStep>()
        val fresh = mutableListOf<Mo2HealthRun>()
        val replacedMarks = mutableSetOf<Int>()

        for (run in withoutCopies(runs.filter(::isUsable))) {
            val span = run.startMs..run.endMs
            if (ignored.any { sameRun(it, span) }) continue
            val known = items.indexOfFirst { it.optString("external_id") == run.id }.takeIf { it >= 0 }
                ?: items.indexOfFirst { item -> interval(item, zone)?.let { sameRun(it, span) } == true }
            if (known >= 0) {
                if (shouldUpdate(items[known], run)) steps += Mo2RunImportStep.Update(run, known, measured = false)
                continue
            }
            val mark = items.indices.firstOrNull { it !in replacedMarks && isManualMarkOf(items[it], run) }
            if (mark != null) {
                replacedMarks += mark
                steps += Mo2RunImportStep.Update(run, mark, measured = true)
            } else {
                fresh += run
            }
        }

        val done = items.map { it.optString("run_workout_id") }.toSet()
        val links = mutableMapOf<Mo2HealthRun, String>()
        planned.filter { it.id !in done }.forEach { workout ->
            fresh.filter { it.day == workout.day && it !in links && it.distanceKm >= workout.distanceKm * MinimumPlanShare }
                .minByOrNull { abs(it.distanceKm - workout.distanceKm) }
                ?.let { links[it] = workout.id }
        }
        return steps + fresh.map { Mo2RunImportStep.Add(it, links[it]) }
    }

    /** Grava os numeros da corrida importada, sem tocar em esforco, comentario e treino ligado. */
    fun writeMeasures(log: JSONObject, run: Mo2HealthRun, week: String) {
        val distance = (run.distanceKm * 100.0).roundToInt() / 100.0
        val speed = (run.distanceKm / (run.durationSeconds / 3600.0) * 10.0).roundToInt() / 10.0
        log.put("day", run.day)
            .put("week", week)
            .put("time", run.time)
            .put("distance", distance)
            .put("speed", speed)
            .put("duration", clock(run.durationSeconds))
            .put("duration_seconds", run.durationSeconds)
            .put("pace_seconds_per_km", paceSeconds(run))
            .put("completed_stages", 1)
            .put("total_stages", 1)
            .put("stages", JSONArray().put(JSONObject()
                .put("index", 0)
                .put("title", "Corrida completa")
                .put("distance", distance)
                .put("speed", speed)
                .put("planned_speed", speed)
                .put("note", "")))
            .put("manual", false)
            .put("source", Source)
            .put("external_id", run.id)
            .put("external_origin", run.origin)
            .put("external_title", run.title)
            .put("started_at_ms", run.startMs)
            .put("ended_at_ms", run.endMs)
    }

    /** Quando o registro aconteceu. Uma corrida so marcada como feita nao tem horario confiavel. */
    fun interval(log: JSONObject, zone: ZoneId = ZoneId.systemDefault()): LongRange? {
        val start = log.optLong("started_at_ms", 0L)
        val end = log.optLong("ended_at_ms", 0L)
        if (start in 1L until end) return start..end
        val seconds = log.optLong("duration_seconds", 0L)
        if (log.optBoolean("manual", false) || seconds <= 0L) return null
        // Registros antigos da esteira guardam so a hora em que a corrida terminou.
        val finished = runCatching { LocalDateTime.parse(log.optString("day") + "T" + log.optString("time")) }.getOrNull() ?: return null
        val finishedMs = finished.atZone(zone).toInstant().toEpochMilli()
        return finishedMs - seconds * 1000L..finishedMs
    }

    fun originName(origin: String): String = when (origin) {
        Strava -> "Strava"
        "com.sec.android.app.shealth" -> "Samsung Health"
        "com.fitbit.FitbitMobile" -> "Google Health"
        "com.google.android.apps.fitness" -> "Google Fit"
        "com.garmin.android.apps.connectmobile" -> "Garmin Connect"
        else -> "Conexão Saúde"
    }

    fun localDay(instant: Instant, zone: ZoneId): String = instant.atZone(zone).toLocalDate().toString()

    fun localTime(instant: Instant, zone: ZoneId): String = instant.atZone(zone).toLocalTime().toString().take(5)

    /** A mesma corrida gravada por dois apps conta uma vez. O Strava tem preferencia, porque e onde ela foi gravada com GPS. */
    private fun withoutCopies(runs: List<Mo2HealthRun>): List<Mo2HealthRun> {
        val kept = mutableListOf<Mo2HealthRun>()
        runs.sortedWith(compareBy<Mo2HealthRun> { rank(it.origin) }.thenByDescending { it.distanceKm }).forEach { run ->
            if (kept.none { sameRun(it.startMs..it.endMs, run.startMs..run.endMs) }) kept += run
        }
        return kept.sortedBy { it.startMs }
    }

    private fun shouldUpdate(log: JSONObject, run: Mo2HealthRun): Boolean {
        // O que a pessoa corrigiu no historico vale mais que o outro app.
        if (log.has("edited_at")) return false
        val origin = log.optString("external_origin")
        if (origin.isBlank()) {
            // Feita com o guia do app: so o Strava, que mede por GPS, troca a distancia calculada pela velocidade.
            return run.origin == Strava
        }
        if (origin != run.origin) return rank(run.origin) < rank(origin)
        return log.optString("external_id") != run.id ||
            log.optLong("duration_seconds") != run.durationSeconds ||
            abs(log.optDouble("distance") - run.distanceKm) > 0.006 ||
            log.optLong("started_at_ms") != run.startMs
    }

    private fun isManualMarkOf(log: JSONObject, run: Mo2HealthRun): Boolean {
        if (!log.optBoolean("manual", false) || log.optString("external_id").isNotBlank()) return false
        val distance = log.optDouble("distance", 0.0)
        if (log.optString("run_workout_id").isBlank()) {
            return log.optString("day") == run.day && abs(distance - run.distanceKm) <= run.distanceKm * SameDistanceShare
        }
        val day = log.optString("scheduled_day").ifBlank { log.optString("day") }
        val target = log.optDouble("target_distance_km", distance)
        return (day == run.day || log.optString("day") == run.day) && run.distanceKm >= target * MinimumPlanShare
    }

    private fun isUsable(run: Mo2HealthRun): Boolean =
        run.distanceKm >= MinimumDistanceKm && run.durationSeconds > 0L && run.endMs > run.startMs && paceSeconds(run) in paceRange

    private fun paceSeconds(run: Mo2HealthRun): Long = (run.durationSeconds / run.distanceKm).roundToLong()

    private fun sameRun(first: LongRange, second: LongRange): Boolean {
        val shared = min(first.last, second.last) - max(first.first, second.first)
        val shorter = min(first.last - first.first, second.last - second.first)
        return shared > 0L && shared >= shorter * SameRunShare
    }

    private fun rank(origin: String): Int = if (origin == Strava) 0 else 1

    private fun clock(seconds: Long): String =
        (seconds / 60L).toString().padStart(2, '0') + ":" + (seconds % 60L).toString().padStart(2, '0')
}
