package br.com.mo2log.mobile

import kotlin.math.abs

enum class Mo2RunKind { Easy, Hard, Long, Race }

/** Uma corrida da semana. Dias de 1 (segunda) a 7 (domingo). */
data class Mo2RunSlot(val id: String, val day: Int, val kind: Mo2RunKind, val fixed: Boolean = false)

/** Um treino de musculacao da semana. [fixed] quando ja foi feito e nao pode mudar de dia. */
data class Mo2StrengthSlot(val id: String, val day: Int, val legs: Boolean, val fixed: Boolean = false)

/** @param strength treinos fora do mapa ficam de fora nesta semana */
data class Mo2ArrangedWeek(val runs: Map<String, Int>, val strength: Map<String, Int>) {
    fun skipped(slots: List<Mo2StrengthSlot>): List<Mo2StrengthSlot> = slots.filterNot { it.id in strength }
}

/**
 * Coloca a musculacao em volta da corrida:
 * 1. pernas nunca no dia de uma corrida;
 * 2. no dia seguinte ao de pernas, so descanso ou corrida leve;
 * 3. treino forte e longao em dias sem musculacao, quando couber;
 * 4. sem pernas dos tres dias antes ate dois dias depois da prova, e sem musculacao na vespera, no dia e no dia seguinte.
 * Entre as opcoes que cumprem as regras, vence a que muda menos dias.
 */
object Mo2WeekArranger {
    private const val Forbidden = 100_000
    private const val Skip = 5_000
    private const val AfterLegs = 1_000
    private const val SameDayStrength = 500
    private const val HardWithStrength = 300
    private const val HardNeighbours = 200
    private const val LegsNearTuneUp = 400
    private const val NewWeekend = 40
    private const val MoveRun = 5
    private const val MoveStrength = 3
    private const val LegsRestDays = 3
    private const val LegsDaysAfterRace = 2
    private const val MostRunsToMove = 6

    /**
     * @param moveRuns falso quando as corridas ja estao decididas e so a musculacao se adapta
     * @param raceDay dia da prova principal, contado desta segunda-feira: 0 e o domingo anterior, 8 a segunda seguinte
     * @param nextMonday tipo da corrida da segunda seguinte, para nao fazer pernas na vespera de um longao
     * @param previousRaceDay a prova principal que acabou de passar, contada do mesmo jeito
     * @param tuneUpDays provas de preparo desta semana e das vizinhas, contadas do mesmo jeito
     * @param firstDay primeiro dia que ainda pode receber um treino mudado de lugar
     */
    fun arrange(
        runs: List<Mo2RunSlot>,
        strength: List<Mo2StrengthSlot>,
        moveRuns: Boolean,
        raceDay: Int? = null,
        nextMonday: Mo2RunKind? = null,
        firstDay: Int = 1,
        previousRaceDay: Int? = null,
        tuneUpDays: List<Int> = emptyList(),
    ): Mo2ArrangedWeek {
        var bestCost = Int.MAX_VALUE
        var best: Mo2ArrangedWeek? = null
        val weekendUsed = strength.any { it.day >= 6 }
        for (option in runOptions(runs, moveRuns)) {
            val kinds = option.groupBy({ it.day }, { it.kind })
            var base = option.sumOf { moved -> if (moved.day == runs.first { it.id == moved.id }.day) 0 else MoveRun }
            for (day in 1..6) if (isDemanding(kinds[day]) && isDemanding(kinds[day + 1])) base += HardNeighbours
            if (base >= bestCost) continue

            val days = arrayOfNulls<Int>(strength.size)
            fun place(index: Int, cost: Int) {
                if (cost >= bestCost) return
                if (index == strength.size) {
                    bestCost = cost
                    best = Mo2ArrangedWeek(
                        option.associate { it.id to it.day },
                        strength.indices.mapNotNull { i -> days[i]?.let { strength[i].id to it } }.toMap(),
                    )
                    return
                }
                val slot = strength[index]
                if (slot.fixed) {
                    days[index] = slot.day
                    place(index + 1, cost)
                    return
                }
                val candidates = (1..7).filter { it == slot.day || it >= firstDay }.sortedBy { abs(it - slot.day) }
                for (day in candidates) {
                    var step = dayCost(slot, day, kinds, listOfNotNull(previousRaceDay, raceDay), tuneUpDays, nextMonday, weekendUsed)
                    if (step >= Forbidden) continue
                    if ((0 until index).any { days[it] == day }) step += SameDayStrength
                    days[index] = day
                    place(index + 1, cost + step)
                }
                days[index] = null
                place(index + 1, cost + Skip)
            }
            place(0, base)
        }
        return best ?: Mo2ArrangedWeek(runs.associate { it.id to it.day }, emptyMap())
    }

    private fun dayCost(
        slot: Mo2StrengthSlot,
        day: Int,
        kinds: Map<Int, List<Mo2RunKind>>,
        raceDays: List<Int>,
        tuneUpDays: List<Int>,
        nextMonday: Mo2RunKind?,
        weekendUsed: Boolean,
    ): Int {
        val today = kinds[day].orEmpty()
        val tomorrow = if (day == 7) listOfNotNull(nextMonday) else kinds[day + 1].orEmpty()
        if (Mo2RunKind.Race in today || raceDays.any { it - day in -1..1 }) return Forbidden
        var cost = if (day == slot.day) 0 else MoveStrength
        if (day >= 6 && day != slot.day && !weekendUsed) cost += NewWeekend
        if (slot.legs) {
            if (today.isNotEmpty() || raceDays.any { it - day in -LegsDaysAfterRace..LegsRestDays }) return Forbidden
            if (isDemanding(tomorrow) || Mo2RunKind.Race in tomorrow) cost += AfterLegs
            // Perto de uma prova de preparo, so quando nao houver outro dia.
            if (tuneUpDays.any { it - day in -LegsDaysAfterRace..LegsRestDays }) cost += LegsNearTuneUp
        } else if (isDemanding(today)) {
            cost += HardWithStrength
        }
        return cost
    }

    private fun isDemanding(kinds: List<Mo2RunKind>?): Boolean =
        kinds != null && (Mo2RunKind.Hard in kinds || Mo2RunKind.Long in kinds)

    /** As corridas trocam de lugar entre si; os dias de correr continuam os mesmos. */
    private fun runOptions(runs: List<Mo2RunSlot>, moveRuns: Boolean): List<List<Mo2RunSlot>> {
        val free = runs.filterNot { it.fixed || it.kind == Mo2RunKind.Race || it.kind == Mo2RunKind.Long }
        if (!moveRuns || free.size !in 2..MostRunsToMove) return listOf(runs)
        val kept = runs - free.toSet()
        return permutations(free.map { it.day }).map { days -> kept + free.mapIndexed { index, run -> run.copy(day = days[index]) } }
    }

    private fun permutations(items: List<Int>): List<List<Int>> =
        if (items.size <= 1) listOf(items)
        else items.indices.flatMap { index ->
            permutations(items.filterIndexed { i, _ -> i != index }).map { listOf(items[index]) + it }
        }

    /** Tipo de cada corrida de uma semana, na mesma ordem. */
    fun kinds(week: List<RunningWorkout>): List<Mo2RunKind> {
        val easySpeed = week.filterNot { it.isAnyRace }.mapNotNull { it.stages.singleOrNull()?.speedKmh }.maxOrNull()
        val first = week.map { run ->
            when {
                run.isAnyRace -> Mo2RunKind.Race
                run.stages.lastOrNull()?.title == Mo2RacePaceLongRuns.StageTitle -> Mo2RunKind.Long
                isHard(run) || isFasterThanWeek(run, easySpeed) -> Mo2RunKind.Hard
                else -> Mo2RunKind.Easy
            }
        }
        if (Mo2RunKind.Long in first) return first
        val easy = week.indices.filter { first[it] == Mo2RunKind.Easy }.sortedByDescending { distance(week[it]) }
        val longest = easy.firstOrNull() ?: return first
        val second = easy.getOrNull(1)?.let { distance(week[it]) } ?: 0.0
        if (distance(week[longest]) < maxOf(LongMinimumKm, second * LongShare)) return first
        return first.mapIndexed { index, kind -> if (index == longest) Mo2RunKind.Long else kind }
    }

    /** Um progressivo muda pouco de ritmo dentro dele, mas passa bem do ritmo das corridas leves da semana. */
    private fun isFasterThanWeek(run: RunningWorkout, easySpeed: Double?): Boolean =
        easySpeed != null && run.stages.size > 1 && run.stages
            .filter { it.speedKmh >= easySpeed * FasterShare && !it.title.startsWith("Acelera", ignoreCase = true) }
            .sumOf { it.distanceKm } >= HardMinimumKm

    /** Aceleracoes curtas no fim de uma corrida leve nao contam como treino forte. */
    private fun isHard(run: RunningWorkout): Boolean {
        if (Mo2RunAdjustment.hardDistance(run.stages) >= HardMinimumKm) return true
        val hard = run.stages.filter { Mo2RunAdjustment.isHardStage(run.stages, it) }
        return hard.count { !it.title.startsWith("Acelera", ignoreCase = true) } >= HardMinimumStages
    }

    private fun distance(run: RunningWorkout): Double = run.stages.sumOf { it.distanceKm }

    private const val HardMinimumKm = 1.0
    private const val HardMinimumStages = 3
    private const val FasterShare = 1.05
    private const val LongMinimumKm = 5.0
    private const val LongShare = 1.15
}
