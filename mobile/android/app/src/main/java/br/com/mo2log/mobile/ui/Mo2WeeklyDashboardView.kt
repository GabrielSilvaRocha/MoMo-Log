package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import java.util.Locale

data class Mo2WeeklyDashboardData(
    val strengthWorkouts: Int,
    val strengthWorkoutTarget: Int,
    val runningWorkouts: Int,
    val runningWorkoutTarget: Int,
    val completedSets: Int,
    val setTarget: Int,
    val volumeKg: Int,
    val distanceKm: Double,
    val activitySeconds: Long,
)

object Mo2WeeklyDashboardFormatter {
    fun percent(value: Int, target: Int): Int {
        if (target <= 0) return 0
        return ((value.toDouble() / target.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    fun distance(value: Double): String = String.format(Locale("pt", "BR"), "%.2f km", value.coerceAtLeast(0.0))

    fun activityTime(totalSeconds: Long): String {
        val minutes = totalSeconds.coerceAtLeast(0L) / 60L
        return (minutes / 60L).toString() + "h " + (minutes % 60L).toString().padStart(2, '0') + "min"
    }
}

/** Resumo da semana: um bloco por modalidade e uma grade com os quatro totais. */
@SuppressLint("ViewConstructor")
class Mo2WeeklyDashboardView(
    context: Context,
    data: Mo2WeeklyDashboardData,
) : LinearLayout(context) {
    init {
        orientation = VERTICAL
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = buildString {
            append("Resumo desta semana. Musculação ")
            append(data.strengthWorkouts).append(" de ").append(data.strengthWorkoutTarget).append(" treinos. ")
            append("Corrida ").append(data.runningWorkouts).append(" de ").append(data.runningWorkoutTarget).append(" treinos. ")
            append(data.completedSets).append(" de ").append(data.setTarget).append(" séries. ")
            append(data.volumeKg).append(" quilos de volume. ")
            append(Mo2WeeklyDashboardFormatter.distance(data.distanceKm)).append(" de corrida. ")
            append(Mo2WeeklyDashboardFormatter.activityTime(data.activitySeconds)).append(" de atividade.")
        }
        addView(
            row(
                activityBlock(data.strengthWorkouts, data.strengthWorkoutTarget, "treinos", Mo2NavIcon.Strength, Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft),
                activityBlock(data.runningWorkouts, data.runningWorkoutTarget, "corridas", Mo2NavIcon.Running, Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft),
                gapDp = 8,
            ),
        )
        val volume = String.format(Locale("pt", "BR"), "%,d kg", data.volumeKg)
        addView(
            row(
                metric("${data.completedSets} de ${data.setTarget}", "séries", 24, 6, 6, 6),
                metric(volume, "volume", 6, 24, 6, 6),
                gapDp = 3,
            ),
            params(top = 8),
        )
        addView(
            row(
                metric(Mo2WeeklyDashboardFormatter.distance(data.distanceKm), "percorridos", 6, 6, 6, 24),
                metric(Mo2WeeklyDashboardFormatter.activityTime(data.activitySeconds), "em atividade", 6, 6, 24, 6),
                gapDp = 3,
            ),
            params(top = 3),
        )
        for (index in 0 until childCount) {
            getChildAt(index).importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
    }

    private fun params(top: Int) = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
        topMargin = context.mo2Dp(top)
    }

    private fun row(first: View, second: View, gapDp: Int) = LinearLayout(context).apply {
        orientation = HORIZONTAL
        addView(first, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(second, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply { marginStart = context.mo2Dp(gapDp) })
    }

    private fun activityBlock(done: Int, target: Int, name: String, icon: Mo2NavIcon, color: Int, onColor: Int): View {
        val box = LinearLayout(context)
        box.orientation = VERTICAL
        val pad = context.mo2Dp(Mo2Spacing.Lg)
        box.setPadding(pad, pad, pad, pad)
        box.background = Mo2Drawables.rounded(context, color, Mo2Radius.Lg)
        val ring = FrameLayout(context)
        ring.addView(
            Mo2ProgressRingView(context, onColor, Mo2Palettes.blend(color, onColor, 0.22f), 7, memoryKey = "week_$name").apply {
                fraction = Mo2WeeklyDashboardFormatter.percent(done, target) / 100f
            },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
        ring.addView(
            Mo2NavIconView(context, icon, onColor),
            FrameLayout.LayoutParams(context.mo2Dp(28), context.mo2Dp(28), Gravity.CENTER),
        )
        box.addView(ring, LayoutParams(context.mo2Dp(72), context.mo2Dp(72)))
        box.addView(Mo2Components.label(context, "$done de $target", onColor, 26f, true), params(top = 12))
        box.addView(Mo2Components.label(context, name, onColor, 16f, true))
        return box
    }

    private fun metric(value: String, name: String, tl: Int, tr: Int, br: Int, bl: Int): View {
        val box = LinearLayout(context)
        box.orientation = VERTICAL
        box.setPadding(context.mo2Dp(16), context.mo2Dp(14), context.mo2Dp(12), context.mo2Dp(14))
        box.background = Mo2Drawables.corners(context, Mo2Colors.Surface, tl, tr, br, bl)
        val number = Mo2Components.label(context, value, Mo2Colors.TextPrimary, 20f, true)
        number.typeface = Mo2Fonts.Medium
        box.addView(number)
        box.addView(Mo2Components.label(context, name, Mo2Colors.TextSecondary, 14f, false))
        return box
    }
}
