package br.com.mo2log.mobile

import kotlin.math.roundToInt

/**
 * Separa em etapas os treinos intervalados escritos como um bloco so, como "4 × 5 min; recuperação 2 min leve".
 * Sem isso a corrida guiada passa direto pelas pausas. O plano salvo continua como a pessoa escreveu.
 */
object Mo2RunIntervals {
    private const val MaxRepeats = 20
    private const val MinimumStageKm = 0.05
    private val defaultRecoveryMinutes = 1.0..2.0
    private val defaultRecoveryKm = 0.1..0.4

    private val series = Regex("^\\s*(\\d{1,2})\\s*[x×]\\s*(\\d{1,4})\\s*(min|m)(?![a-zà-ú])", RegexOption.IGNORE_CASE)
    private val minutes = Regex("(\\d{1,2})(?:\\s*[–-]\\s*\\d{1,2})?\\s*min(?![a-zà-ú])", RegexOption.IGNORE_CASE)
    private val effort = Regex("RPE\\s*\\d{1,2}(?:\\s*[–-]\\s*\\d{1,2})?", RegexOption.IGNORE_CASE)
    private val incline = Regex("inclina[cç][aã]o\\s*(?:de\\s*)?\\d{1,2}(?:\\s*[–-]\\s*\\d{1,2})?\\s*%", RegexOption.IGNORE_CASE)

    fun split(workout: RunningWorkout): RunningWorkout {
        if (workout.isAnyRace) return workout
        val stages = workout.stages.flatMap { stage -> splitStage(stage, workout) ?: listOf(stage) }
        return if (stages.size == workout.stages.size) workout else workout.copy(stages = stages)
    }

    private fun splitStage(stage: RunningStage, workout: RunningWorkout): List<RunningStage>? {
        val match = series.find(stage.note) ?: return null
        val repeats = match.groupValues[1].toInt()
        val amount = match.groupValues[2].toInt()
        val timed = match.groupValues[3].equals("min", ignoreCase = true)
        if (repeats !in 2..MaxRepeats || amount <= 0 || stage.speedKmh <= 0.0) return null

        val writtenKm = if (timed) kmIn(amount.toDouble(), stage.speedKmh) else hundredths(amount / 1000.0)
        val textShare = writtenKm * repeats / stage.distanceKm
        if (textShare !in 0.5..2.0) return null
        // Se o texto e a distancia salva discordam muito, vale a distancia: o treino nao pode crescer sozinho.
        val followsText = textShare in 0.8..1.25
        val workKm = if (followsText) writtenKm else hundredths(stage.distanceKm / repeats)
        if (workKm < MinimumStageKm) return null

        val rest = stage.note.substring(match.range.last + 1)
        val easySpeed = workout.stages.map { it.speedKmh }.filter { it > 0.0 }.min()
        val askedMinutes = minutes.find(rest)?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it > 0.0 }
        val recoveryKm = when {
            askedMinutes != null -> kmIn(askedMinutes, easySpeed)
            timed -> kmIn(amount.toDouble().coerceIn(defaultRecoveryMinutes), easySpeed)
            else -> workKm.coerceIn(defaultRecoveryKm)
        }.coerceAtLeast(MinimumStageKm)

        val name = repeatName(stage.title)
        val details = listOfNotNull(
            ("$amount " + if (timed) "min" else "m").takeIf { followsText },
            incline.find(rest)?.value,
            effort.find(rest)?.value,
        ).joinToString(" · ").ifEmpty { "Firme e controlado." }
        return (1..repeats).flatMap { index ->
            val work = RunningStage("$name $index", workKm, stage.speedKmh, details)
            if (index == repeats) listOf(work)
            else listOf(work, RunningStage("Recuperação $index", recoveryKm, easySpeed, "Trote leve antes do próximo."))
        }
    }

    private fun repeatName(title: String): String = when {
        title.startsWith("Bloco", ignoreCase = true) -> "Bloco"
        title.startsWith("Subida", ignoreCase = true) -> "Subida"
        title.startsWith("Acelera", ignoreCase = true) -> "Aceleração"
        else -> "Tiro"
    }

    private fun kmIn(minutes: Double, speedKmh: Double): Double = hundredths(speedKmh * minutes / 60.0)

    private fun hundredths(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
