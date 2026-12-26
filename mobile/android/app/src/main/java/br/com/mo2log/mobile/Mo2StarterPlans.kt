package br.com.mo2log.mobile

/** Pontos de partida para quem acabou de entrar. Tudo pode ser mudado depois em Plano. */
object Mo2StarterPlans {
    const val RunningWeeks = 8

    fun blankStrength(): List<WorkoutPlan> = listOf(
        plan("a", "Treino A", "Adicione seus exercícios", 1, "", listOf(
            exercise("EX0222", "Supino reto com barra", "3 x 10", "90s"),
        )),
    )

    fun abcStrength(): List<WorkoutPlan> = listOf(
        plan("a", "Treino A", "Empurrar: peito, ombros e tríceps", 1, Mo2WorkoutHomeCard.Push, listOf(
            exercise("EX0222", "Supino reto com barra", "3 x 8-10", "90s"),
            exercise("EX0233", "Supino inclinado com halteres", "3 x 10", "90s"),
            exercise("EX0176", "Desenvolvimento sentado com halteres", "3 x 10", "90s"),
            exercise("EX0181", "Elevação lateral com halteres", "3 x 12-15", "60s"),
            exercise("EX0316", "Tríceps corda na polia", "3 x 10-12", "60s"),
        )),
        plan("b", "Treino B", "Puxar: costas e bíceps", 3, Mo2WorkoutHomeCard.Pull, listOf(
            exercise("EX0120", "Puxada frente pegada aberta", "3 x 8-10", "90s"),
            exercise("EX0126", "Remada baixa com triângulo", "3 x 10", "90s"),
            exercise("EX0141", "Remada unilateral com halter", "3 x 10", "75s"),
            exercise("EX0191", "Face pull", "3 x 12-15", "60s"),
            exercise("EX0069", "Rosca direta com halteres", "3 x 10-12", "60s"),
        )),
        plan("c", "Treino C", "Pernas e core", 5, Mo2WorkoutHomeCard.Legs, listOf(
            exercise("EX0276", "Leg press 45°", "3 x 10", "120s"),
            exercise("EX0268", "Cadeira extensora bilateral", "3 x 12", "75s"),
            exercise("EX0250", "Mesa flexora", "3 x 10-12", "75s"),
            exercise("EX0199", "Panturrilha em pé na máquina", "3 x 12-15", "45s"),
            exercise("EX0021", "Abdominal crunch na polia", "3 x 12-15", "60s"),
        )),
    )

    /** Corridas leves, sem prova marcada: a pessoa define a meta quando quiser. */
    fun running(perWeek: Int, weeks: Int = RunningWeeks): List<RunningWorkout> {
        val days = listOf(2 to "Terça", 6 to "Sábado").take(perWeek.coerceIn(1, 2))
        return (1..weeks).flatMap { week ->
            days.map { (index, name) ->
                RunningWorkout(
                    id = "starter-run-$week-$index",
                    week = week,
                    dayName = name,
                    dayIndex = index,
                    title = "Corrida leve",
                    focus = "Base aeróbica",
                    description = "Ritmo em que dá para conversar.",
                    stages = listOf(
                        RunningStage("Caminhada", 0.5, 5.5, "Aquecimento."),
                        RunningStage("Corrida leve", 2.0, 8.0, "Ritmo confortável."),
                        RunningStage("Caminhada", 0.5, 5.0, "Desaquecimento."),
                    ),
                )
            }
        }
    }

    private fun plan(id: String, title: String, focus: String, day: Int, card: String, exercises: List<ExercisePlan>) =
        WorkoutPlan("starter-strength-$id", title, focus, exercises, day, card)

    private fun exercise(id: String, name: String, target: String, rest: String) =
        ExercisePlan(name, target, rest, "Deixe de 2 a 3 repetições de reserva.", id)
}
