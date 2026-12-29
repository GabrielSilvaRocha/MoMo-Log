package br.com.mo2log.mobile

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class Mo2RunIntervalsTest {
    private fun run(title: String, km: Double, speed: Double, note: String, race: Boolean = false) = RunningWorkout(
        "r", 1, "Quinta", 4, "Treino", "", "",
        listOf(
            RunningStage("Aquecimento", 1.2, 8.8, "Leve."),
            RunningStage(title, km, speed, note),
            RunningStage("Desaquecimento", 1.0, 8.5, "Solte."),
        ),
        isRace = race,
    )

    private fun split(title: String, km: Double, speed: Double, note: String) =
        Mo2RunIntervals.split(run(title, km, speed, note)).stages.drop(1).dropLast(1)

    @Test
    fun timedBlocksBecomeOneStageEachWithRecoveriesBetween() {
        val stages = split("Blocos moderados", 3.2, 10.2, "4 × 5 min; recuperação 2 min leve; RPE 6.")

        assertEquals(
            listOf("Bloco 1", "Recuperação 1", "Bloco 2", "Recuperação 2", "Bloco 3", "Recuperação 3", "Bloco 4"),
            stages.map { it.title },
        )
        assertEquals(0.85, stages[0].distanceKm, 0.001)
        assertEquals(10.2, stages[0].speedKmh, 0.001)
        assertEquals("5 min · RPE 6", stages[0].note)
        assertEquals(0.28, stages[1].distanceKm, 0.001)
        assertEquals(8.5, stages[1].speedKmh, 0.001)
    }

    @Test
    fun theRecoveryWrittenInThePlanIsTheOneUsed() {
        fun recovery(title: String, km: Double, speed: Double, note: String) = split(title, km, speed, note)[1].distanceKm
        assertEquals(0.14, recovery("Blocos rápidos", 1.6, 10.4, "8 × 1 min firme / 1 min leve; RPE 6."), 0.001)
        assertEquals(0.28, recovery("Blocos", 2.1, 10.2, "6 × 2 min firme com 2 min de trote; RPE 6."), 0.001)
        assertEquals(0.28, recovery("Blocos", 4.8, 10.0, "3 × 10 min; recuperação 2–3 min leve; RPE 6."), 0.001)
        // Sem tempo escrito: trote curto, do tamanho do esforco.
        assertEquals(0.28, recovery("Subidas", 0.8, 9.5, "3 × 2 min em inclinação 2–4%; RPE 6; recuperar no plano."), 0.001)
        assertEquals(0.4, recovery("Blocos", 1.0, 10.0, "2 × 500 m moderados, com recuperação leve."), 0.001)
        assertEquals(0.1, recovery("Acelerações", 0.6, 10.8, "6 × 100 m soltos; recuperação completa."), 0.001)
    }

    @Test
    fun namesAndGuidanceFollowTheKindOfRepeat() {
        val hills = split("Subidas", 1.2, 9.5, "4 × 2 min em inclinação 2–4%; RPE 6; recuperar no plano.")
        assertEquals("Subida 1", hills[0].title)
        assertEquals("2 min · inclinação 2–4% · RPE 6", hills[0].note)
        assertEquals("Aceleração 6", split("Acelerações", 0.6, 10.8, "6 × 100 m soltos.").last().title)
        assertEquals("Tiro 2", split("Forte", 0.8, 12.0, "2 x 400 m").last().title)
    }

    @Test
    fun theSavedDistanceWinsWhenTheTextAsksForMuchMore() {
        val hills = split("Subidas", 0.8, 9.5, "4 × 2 min em inclinação 2–4%; RPE 6; recuperar no plano.")
        assertEquals(0.2, hills[0].distanceKm, 0.001)
        assertEquals("inclinação 2–4% · RPE 6", hills[0].note)
    }

    @Test
    fun anythingElseStaysExactlyAsWritten() {
        listOf(
            run("Leve", 4.0, 8.8, "Conversa fácil."),
            run("Bloco 1", 1.7, 10.0, "RPE 6; manter controle."),
            run("Longão", 8.0, 8.4, "Beber água a cada 20 min."),
            // O texto fala de outra distancia.
            run("Blocos", 6.0, 10.0, "4 × 1 min forte."),
            run("Blocos", 3.2, 10.2, "4 × 5 min; recuperação 2 min.", race = true),
        ).forEach { assertSame(it, Mo2RunIntervals.split(it)) }
    }

    @Test
    fun splittingTwiceChangesNothing() {
        val once = Mo2RunIntervals.split(run("Blocos", 3.2, 10.2, "4 × 5 min; recuperação 2 min leve; RPE 6."))
        assertSame(once, Mo2RunIntervals.split(once))
    }

    @Test
    fun thePlanShowsTheStagesAndTheSavedTextStays() {
        val prefs = FakePreferences()
        val session = Mo2TrainingSession(prefs, { "[]" }, object : Mo2TrainingCues {
            override fun say(text: String) = Unit
            override fun restFinished() = Unit
            override fun cancelRestAlert() = Unit
        }) { 1_798_500_000_000L }
        fun stage(title: String, km: Double, speed: Double, note: String) =
            JSONObject().put("title", title).put("distanceKm", km).put("speedKmh", speed).put("note", note)
        val saved = JSONArray().put(JSONObject().put("id", "a").put("week", 1).put("dayIndex", 4).put("scheduledDate", "2026-12-31")
            .put("stages", JSONArray()
                .put(stage("Aquecimento", 1.2, 8.8, ""))
                .put(stage("Blocos moderados", 3.2, 10.2, "4 × 5 min; recuperação 2 min leve; RPE 6."))
                .put(stage("Desaquecimento", 1.0, 8.5, "")))).toString()
        prefs.edit().putString("custom_running_plan", saved).putString("running_speed_offset", "0.1").apply()

        val workout = session.runningPlan.single()

        assertEquals(9, workout.stages.size)
        assertEquals(10.3, workout.stages[1].speedKmh, 0.001)
        assertEquals(8.6, workout.stages[2].speedKmh, 0.001)
        assertEquals(6.44, session.totalRunDistance(workout), 0.001)
        assertEquals(saved, prefs.getString("custom_running_plan", null))
    }
}
