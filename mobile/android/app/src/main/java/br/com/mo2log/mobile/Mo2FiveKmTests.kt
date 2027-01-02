package br.com.mo2log.mobile

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Testes de 5 km dentro do ciclo, no lugar de um treino forte. O resultado refaz os ritmos do que vem depois. */
object Mo2FiveKmTests {
    const val Title = "Teste de 5 km"
    const val StageTitle = "Teste"
    const val DistanceKm = 5.0
    private const val MinimumLongestKm = 6.0
    private const val TestGapDays = 35L
    private const val RaceGapDays = 21L
    private const val TuneUpGapDays = 14L

    fun isTest(run: RunningWorkout): Boolean = run.stages.any { it.title == StageTitle && abs(it.distanceKm - DistanceKm) < 0.01 }

    /** O treino que entra no lugar de [run], no mesmo dia. */
    fun replace(run: RunningWorkout, easySpeed: Double, testSpeed: Double): RunningWorkout = run.copy(
        id = run.id + "-teste", title = Title, focus = "Medir a forma atual",
        description = "Corra os 5 km do teste o mais rápido que conseguir manter até o fim.",
        stages = listOf(
            RunningStage("Aquecimento", 1.5, easySpeed, "Comece leve e solte aos poucos."),
            RunningStage(StageTitle, DistanceKm, testSpeed, "Esforço 9 de 10. Ajuste a velocidade se precisar."),
            RunningStage("Desaquecimento", 1.0, easySpeed, "Reduza até caminhar."),
        ),
    )

    /**
     * Coloca os testes nas semanas leves, longe das provas e um do outro.
     * @param soon sem resultado recente, o primeiro entra logo depois da recuperacao
     */
    fun place(plan: Mo2CyclePlan, tuneUpDays: List<String>, soon: Boolean, easySpeed: Double, testSpeed: Double): Mo2CyclePlan {
        val race = LocalDate.parse(plan.request.raceDay)
        val tuneUps = tuneUpDays.map(LocalDate::parse)
        val chosen = mutableMapOf<String, LocalDate>()
        plan.weeks.forEachIndexed { index, week ->
            if (week.phase !in listOf(Mo2CyclePhase.Base, Mo2CyclePhase.Build, Mo2CyclePhase.Specific) || index == 0) return@forEachIndexed
            if (!week.light && (!soon || chosen.isNotEmpty())) return@forEachIndexed
            val runs = plan.workouts.filter { it.week == index + 1 }
            val kinds = Mo2WeekArranger.kinds(runs)
            val run = runs.filterIndexed { i, _ -> kinds[i] == Mo2RunKind.Hard }.firstOrNull() ?: return@forEachIndexed
            val day = LocalDate.parse(run.scheduledDate)
            val longest = maxOf(plan.request.longestKm, plan.workouts.filter { it.scheduledDate < run.scheduledDate }.maxOfOrNull(::distance) ?: 0.0)
            val fits = longest >= MinimumLongestKm && ChronoUnit.DAYS.between(day, race) >= RaceGapDays &&
                chosen.values.all { ChronoUnit.DAYS.between(it, day) >= TestGapDays } &&
                tuneUps.all { abs(ChronoUnit.DAYS.between(it, day)) >= TuneUpGapDays }
            if (fits) chosen[run.id] = day
        }
        if (chosen.isEmpty()) return plan
        val workouts = plan.workouts.map { if (it.id in chosen) replace(it, easySpeed, testSpeed) else it }
        val weeks = plan.weeks.mapIndexed { index, week ->
            val own = workouts.filter { it.week == index + 1 }
            week.copy(distanceKm = own.sumOf(::distance), longKm = own.filterNot { it.isRace }.maxOfOrNull(::distance) ?: 0.0)
        }
        return plan.copy(workouts = workouts, weeks = weeks)
    }

    private fun distance(run: RunningWorkout): Double = run.stages.sumOf { it.distanceKm }
}
