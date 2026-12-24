package br.com.mo2log.mobile

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

data class Mo2MediaLinksValidation(
    val links: List<String>,
    val invalidLinks: List<String>,
) {
    val isValid: Boolean
        get() = invalidLinks.isEmpty()
}

data class Mo2RunningWeekSlot(
    val week: Int,
    val scheduledDate: String,
)

object Mo2PersonalPlanRules {
    const val MaxRunningPlanWeeks = 52
    private const val LegacyMaxRunningPlanWeeks = 12

    private val bundledMediaLink = Regex(
        "^asset://exercise_media/[a-z0-9_-]+\\.(gif|jpe?g|png|webp)$",
        RegexOption.IGNORE_CASE,
    )
    private val legacyDays = listOf(2, 4, 6)
    private val namedDays = listOf(
        "segunda" to 1,
        "terca" to 2,
        "quarta" to 3,
        "quinta" to 4,
        "sexta" to 5,
        "sabado" to 6,
        "domingo" to 7,
    )

    fun resolveWorkoutDay(configuredDay: Int, legacyFocus: String, planIndex: Int): Int {
        if (configuredDay in 1..7) return configuredDay
        val normalizedFocus = normalize(legacyFocus)
        val named = namedDays.firstOrNull { (name, _) -> normalizedFocus.contains(name) }?.second
        return named ?: legacyDays.getOrElse(planIndex) { ((planIndex * 2 + 1) % 7) + 1 }
    }

    fun validateMediaLinks(raw: String): Mo2MediaLinksValidation {
        val links = raw.lines()
            .flatMap { line -> line.split(';') }
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
        return Mo2MediaLinksValidation(
            links = links,
            invalidLinks = links.filterNot { link ->
                link.startsWith("https://", ignoreCase = true) || bundledMediaLink.matches(link)
            },
        )
    }

    /** Links antigos do Free Exercise DB, salvos numa personalizacao, voltam a midia incluida no app. */
    fun replaceRetiredMediaLinks(saved: List<String>, bundled: List<String>): List<String> {
        val kept = saved.filterNot { link -> link.contains("/free-exercise-db/", ignoreCase = true) }
        return if (kept.isEmpty() && saved.isNotEmpty()) bundled else kept
    }

    fun canonicalWorkoutExerciseName(name: String): String {
        return when (normalize(name)) {
            "agachamento guiado" -> "Agachamento no Smith"
            else -> name
        }
    }

    fun baseRunningDistance(effectiveDistance: Double, distanceScale: Double): Double {
        val scale = distanceScale.coerceIn(0.60, 1.40)
        return roundHundredths(effectiveDistance / scale)
    }

    fun baseRunningSpeed(effectiveSpeed: Double, speedOffset: Double): Double {
        return roundTenths((effectiveSpeed - speedOffset).coerceIn(1.0, 30.0))
    }

    /**
     * Ate a v12.5.7 as semanas acima de 12 eram gravadas como 12, mas as datas eram mantidas.
     * Recupera a semana real pela data, usando como referencia uma sessao anterior a semana 12.
     */
    fun restoreCollapsedRunningWeeks(slots: List<Mo2RunningWeekSlot>): List<Int> {
        val anchor = slots
            .filter { it.week in 1 until LegacyMaxRunningPlanWeeks }
            .mapNotNull { slot -> mondayOf(slot.scheduledDate)?.minusWeeks(slot.week - 1L) }
            .minOrNull()
            ?: return slots.map { it.week }
        return slots.map { slot ->
            val monday = mondayOf(slot.scheduledDate)
            if (slot.week != LegacyMaxRunningPlanWeeks || monday == null) {
                slot.week
            } else {
                (ChronoUnit.WEEKS.between(anchor, monday) + 1L)
                    .coerceIn(LegacyMaxRunningPlanWeeks.toLong(), MaxRunningPlanWeeks.toLong())
                    .toInt()
            }
        }
    }

    fun isRaceEve(day: String, raceDay: String): Boolean = try {
        LocalDate.parse(day).plusDays(1L) == LocalDate.parse(raceDay)
    } catch (_: Exception) {
        false
    }

    private fun mondayOf(day: String): LocalDate? = try {
        LocalDate.parse(day).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    } catch (_: Exception) {
        null
    }

    private fun normalize(text: String): String {
        return Normalizer.normalize(text.lowercase(Locale("pt", "BR")), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
            .replace("[^a-z0-9]+".toRegex(), " ")
            .trim()
    }

    private fun roundHundredths(value: Double): Double = (value * 100.0).roundToInt().toDouble() / 100.0

    private fun roundTenths(value: Double): Double = (value * 10.0).roundToInt().toDouble() / 10.0
}
