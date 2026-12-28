package br.com.mo2log.mobile

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class Mo2RunImportTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val samsung = "com.sec.android.app.shealth"
    private val planned = listOf(
        Mo2PlannedRun("terca", "2027-01-05", 5.0),
        Mo2PlannedRun("quinta", "2027-01-07", 8.0),
    )

    private fun millis(day: String, time: String) = LocalDateTime.parse(day + "T" + time).atZone(zone).toInstant().toEpochMilli()

    private fun run(
        id: String,
        day: String = "2027-01-07",
        time: String = "06:30",
        km: Double = 8.12,
        seconds: Long = 3000,
        origin: String = Mo2RunImport.Strava,
    ) = millis(day, time).let { Mo2HealthRun(id, origin, "Corrida matinal", it, it + seconds * 1000L, day, time, km, seconds) }

    private fun steps(logs: List<JSONObject>, vararg runs: Mo2HealthRun, ignored: List<LongRange> = emptyList()) =
        Mo2RunImport.steps(JSONArray().apply { logs.forEach(::put) }, runs.toList(), planned, ignored, zone)

    private fun imported(run: Mo2HealthRun, workoutId: String = "quinta") =
        JSONObject().put("id", "log").put("run_workout_id", workoutId).also { Mo2RunImport.writeMeasures(it, run, "2027-02") }

    private fun guided(day: String, finished: String, seconds: Long) = JSONObject()
        .put("id", "log").put("day", day).put("time", finished).put("duration_seconds", seconds)
        .put("distance", 8.0).put("manual", false).put("source", "guided").put("run_workout_id", "quinta")

    @Test
    fun `corrida do dia vai para o treino planejado`() {
        val run = run("a")
        assertEquals(listOf(Mo2RunImportStep.Add(run, "quinta")), steps(emptyList(), run))
    }

    @Test
    fun `distancia e tempo ficam iguais aos do outro app`() {
        val log = imported(run("a", km = 8.12, seconds = 3001))
        assertEquals(8.12, log.getDouble("distance"), 0.0)
        assertEquals("50:01", log.getString("duration"))
        assertEquals(3001L, log.getLong("duration_seconds"))
        assertEquals(370L, log.getLong("pace_seconds_per_km"))
        assertFalse(log.getBoolean("manual"))
        assertEquals("quinta", log.getString("run_workout_id"))
    }

    @Test
    fun `dia sem treino ou corrida curta demais vira corrida livre`() {
        val saturday = run("a", day = "2027-01-09")
        assertNull((steps(emptyList(), saturday).single() as Mo2RunImportStep.Add).workoutId)
        val warmUp = run("b", km = 1.5, seconds = 600)
        assertNull((steps(emptyList(), warmUp).single() as Mo2RunImportStep.Add).workoutId)
    }

    @Test
    fun `com duas corridas no dia o treino fica com a mais parecida`() {
        val short = run("a", time = "06:00", km = 4.5, seconds = 1700)
        val long = run("b", time = "18:00", km = 8.1)
        val links = steps(emptyList(), short, long).associate { it.run.id to (it as Mo2RunImportStep.Add).workoutId }
        assertEquals(mapOf("a" to null, "b" to "quinta"), links)
    }

    @Test
    fun `mesma corrida de dois apps entra uma vez, com os numeros do Strava`() {
        val watch = run("w", km = 8.4, origin = samsung)
        val strava = run("s", time = "06:31")
        assertEquals(listOf("s"), steps(emptyList(), watch, strava).map { it.run.id })
        assertEquals(listOf("s"), steps(emptyList(), strava, watch).map { it.run.id })
    }

    @Test
    fun `buscar de novo nao repete nem mexe no que ja entrou`() {
        val strava = run("s")
        assertTrue(steps(listOf(imported(strava)), strava).isEmpty())
        assertTrue(steps(listOf(imported(strava)), run("w", km = 8.4, origin = samsung)).isEmpty())
    }

    @Test
    fun `corrida corrigida no Strava atualiza o mesmo registro`() {
        val step = steps(listOf(imported(run("s"))), run("s", km = 7.9)).single() as Mo2RunImportStep.Update
        assertEquals(0, step.logIndex)
        assertFalse(step.measured)
        val rewritten = steps(listOf(imported(run("s"))), run("outro-id", km = 7.9)).single()
        assertTrue(rewritten is Mo2RunImportStep.Update)
    }

    @Test
    fun `Strava que chega depois assume o registro do relogio`() {
        val log = imported(run("w", km = 8.4, origin = samsung))
        assertEquals(0, (steps(listOf(log), run("s")).single() as Mo2RunImportStep.Update).logIndex)
    }

    @Test
    fun `correcao feita no historico nao e desfeita`() {
        val log = imported(run("s")).put("distance", 8.0).put("edited_at", "2027-01-08T10:00:00")
        assertTrue(steps(listOf(log), run("s")).isEmpty())
    }

    @Test
    fun `corrida guiada na esteira nao entra de novo pelo relogio`() {
        val log = guided("2027-01-07", "07:21", 3000)
        assertTrue(steps(listOf(log), run("w", origin = samsung)).isEmpty())
    }

    @Test
    fun `corrida guiada na rua recebe a medida do Strava`() {
        val log = guided("2027-01-07", "07:21", 3000)
        assertEquals(0, (steps(listOf(log), run("s")).single() as Mo2RunImportStep.Update).logIndex)
    }

    @Test
    fun `outra corrida no mesmo dia da esteira entra sem tomar o treino feito`() {
        val log = guided("2027-01-07", "07:21", 3000)
        assertNull((steps(listOf(log), run("s", time = "18:00")).single() as Mo2RunImportStep.Add).workoutId)
    }

    @Test
    fun `treino so marcado como feito recebe os numeros reais`() {
        val mark = JSONObject().put("id", "log").put("manual", true).put("run_workout_id", "quinta")
            .put("day", "2027-01-08").put("scheduled_day", "2027-01-07").put("target_distance_km", 8.0).put("distance", 8.0)
        val step = steps(listOf(mark), run("s")).single() as Mo2RunImportStep.Update
        assertTrue(step.measured)
    }

    @Test
    fun `corrida digitada a mao com distancia parecida nao duplica`() {
        val typed = JSONObject().put("id", "log").put("manual", true).put("day", "2027-01-07").put("time", "21:00").put("distance", 8.0)
        assertTrue(steps(listOf(typed), run("s")).single() is Mo2RunImportStep.Update)
        assertTrue(steps(listOf(typed.put("distance", 3.0)), run("s")).single() is Mo2RunImportStep.Add)
    }

    @Test
    fun `corrida excluida nao volta`() {
        val interval = Mo2RunImport.interval(imported(run("s")), zone)!!
        assertTrue(steps(emptyList(), run("s"), ignored = listOf(interval)).isEmpty())
        assertTrue(steps(emptyList(), run("w", km = 8.4, origin = samsung), ignored = listOf(interval)).isEmpty())
    }

    @Test
    fun `corrida ainda sem distancia espera a proxima busca`() {
        assertTrue(steps(emptyList(), run("s", km = 0.0)).isEmpty())
        assertTrue(steps(emptyList(), run("carro", km = 60.0)).isEmpty())
    }

    @Test
    fun `corrida que passa da meia-noite fica no dia em que comecou`() {
        val start = LocalDateTime.parse("2027-01-07T23:50").atZone(zone).toInstant()
        assertEquals("2027-01-07", Mo2RunImport.localDay(start, zone))
        assertEquals("23:50", Mo2RunImport.localTime(start, zone))
        assertEquals("06:00", Mo2RunImport.localTime(LocalDateTime.parse("2027-01-07T06:00").atZone(zone).toInstant(), zone))
    }
}
