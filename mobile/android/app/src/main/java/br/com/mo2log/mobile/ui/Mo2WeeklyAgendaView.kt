package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

enum class Mo2WeeklyAgendaStatus {
    Pending,
    Partial,
    Completed,
    Recovery,
}

data class Mo2WeeklyAgendaDay(
    val dayIndex: Int,
    val dayName: String,
    val shortName: String,
    val dateLabel: String,
    val title: String,
    val description: String,
    val meta: String,
    val hasStrength: Boolean,
    val strengthCompleted: Boolean,
    val hasRunning: Boolean,
    val runningCompleted: Boolean,
    val status: Mo2WeeklyAgendaStatus,
    val isToday: Boolean,
    val strengthTitle: String = "",
    val strengthMeta: String = "",
    val runningTitle: String = "",
    val runningMeta: String = "",
)

object Mo2WeeklyAgendaState {
    fun normalized(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return ((index % size) + size) % size
    }

    fun status(
        hasStrength: Boolean,
        strengthCompleted: Boolean,
        hasRunning: Boolean,
        runningCompleted: Boolean,
    ): Mo2WeeklyAgendaStatus {
        val planned = listOf(hasStrength, hasRunning).count { it }
        if (planned == 0) return Mo2WeeklyAgendaStatus.Recovery
        val completed = listOf(
            hasStrength && strengthCompleted,
            hasRunning && runningCompleted,
        ).count { it }
        return when (completed) {
            0 -> Mo2WeeklyAgendaStatus.Pending
            planned -> Mo2WeeklyAgendaStatus.Completed
            else -> Mo2WeeklyAgendaStatus.Partial
        }
    }

    fun progressPercent(completed: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((completed.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }
}

@SuppressLint("ViewConstructor")
class Mo2WeeklyAgendaView(
    context: Context,
    private val days: List<Mo2WeeklyAgendaDay>,
    initialIndex: Int,
    private val weekLabel: String,
    private val completedActivities: Int,
    private val totalActivities: Int,
    private val reduceMotion: Boolean,
    private val onDayChanged: (Int) -> Unit,
    private val onOpenStrength: (Mo2WeeklyAgendaDay) -> Unit,
    private val onOpenRunning: (Mo2WeeklyAgendaDay) -> Unit,
    private val onOpenRecovery: (Mo2WeeklyAgendaDay) -> Unit,
    private val onOpenFullPlan: () -> Unit,
) : LinearLayout(context) {
    private var selectedIndex = Mo2WeeklyAgendaState.normalized(initialIndex, days.size)
    private val dayButtons = mutableListOf<LinearLayout>()
    private val detail = LinearLayout(context)

    init {
        require(days.isNotEmpty()) { "A agenda semanal precisa de pelo menos um dia." }
        orientation = VERTICAL
        addView(buildHeader())
        addView(buildDaySelector())
        detail.orientation = VERTICAL
        addView(detail, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = context.mo2Dp(Mo2Spacing.Md)
        })
        updateSelection(animate = false)
    }

    private fun buildHeader(): View {
        val row = LinearLayout(context)
        row.orientation = HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(context.mo2Dp(4), 0, context.mo2Dp(4), context.mo2Dp(10))
        row.addView(
            Mo2Components.sectionHeader(context, "Agenda").apply { setPadding(0, 0, 0, 0) },
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f),
        )
        row.addView(
            Mo2Components.label(context, "$completedActivities de $totalActivities feitos", Mo2Colors.TextSecondary, 14f, false).apply {
                contentDescription = "$completedActivities de $totalActivities atividades concluídas"
            },
        )
        return row
    }

    private fun buildDaySelector(): View {
        val row = LinearLayout(context)
        row.orientation = HORIZONTAL
        days.forEachIndexed { index, day ->
            val button = buildDayButton(day, index)
            dayButtons.add(button)
            row.addView(button, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = if (index == 0) 0 else context.mo2Dp(4)
            })
        }
        return row
    }

    private fun buildDayButton(day: Mo2WeeklyAgendaDay, index: Int): LinearLayout {
        val button = LinearLayout(context)
        button.orientation = VERTICAL
        button.gravity = Gravity.CENTER_HORIZONTAL
        button.isClickable = true
        button.isFocusable = true
        button.setPadding(0, context.mo2Dp(10), 0, context.mo2Dp(8))
        button.minimumHeight = context.mo2Dp(76)
        button.setOnClickListener {
            if (selectedIndex == index) return@setOnClickListener
            selectedIndex = index
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onDayChanged(index)
            updateSelection(animate = true)
        }
        val name = day.shortName.lowercase().replaceFirstChar { it.uppercase() }
        button.addView(centered(name, 12f, true))
        button.addView(centered(day.dateLabel, 19f, true).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f) })
        return button
    }

    private fun centered(text: String, size: Float, bold: Boolean): TextView =
        Mo2Components.label(context, text, Mo2Colors.TextPrimary, size, bold).apply {
            gravity = Gravity.CENTER
            maxLines = 1
        }

    private fun updateSelection(animate: Boolean) {
        dayButtons.forEachIndexed { index, button ->
            val selected = index == selectedIndex
            val day = days[index]
            button.isSelected = selected
            button.background = Mo2Drawables.rounded(
                context,
                if (selected) Mo2Colors.Primary else Mo2Colors.Surface,
                if (selected) 28 else 16,
                if (day.isToday && !selected) Mo2Colors.Primary else null,
            )
            button.contentDescription = buildString {
                append(day.dayName).append(", dia ").append(day.dateLabel)
                if (day.isToday) append(", hoje")
                append(", ").append(day.title).append(", ").append(statusLabel(day.status))
                if (selected) append(", selecionado")
            }
            val main = if (selected) Mo2Colors.OnPrimary else Mo2Colors.TextPrimary
            (button.getChildAt(0) as TextView).setTextColor(if (selected) main else Mo2Colors.TextSecondary)
            (button.getChildAt(1) as TextView).setTextColor(main)
            if (button.childCount > 2) button.removeViewAt(2)
            button.addView(buildMarks(day, if (selected) main else null))
        }
        renderDetail(days[selectedIndex], animate)
    }

    private fun buildMarks(day: Mo2WeeklyAgendaDay, tint: Int?): View {
        val marks = LinearLayout(context)
        marks.gravity = Gravity.CENTER
        fun mark(done: Boolean, icon: Mo2NavIcon, color: Int) {
            val view = if (done) Mo2ActionIconView(context, Mo2ActionIcon.Check, color) else Mo2NavIconView(context, icon, color)
            marks.addView(view, LayoutParams(context.mo2Dp(16), context.mo2Dp(16)).apply {
                marginStart = context.mo2Dp(1)
                marginEnd = context.mo2Dp(1)
            })
        }
        if (day.hasStrength) mark(day.strengthCompleted, Mo2NavIcon.Strength, tint ?: Mo2Colors.Primary)
        if (day.hasRunning) mark(day.runningCompleted, Mo2NavIcon.Running, tint ?: Mo2Colors.Running)
        if (marks.childCount == 0) marks.addView(centered("–", 12f, false).apply { setTextColor(tint ?: Mo2Colors.TextSecondary) })
        marks.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, context.mo2Dp(20))
        return marks
    }

    private fun renderDetail(day: Mo2WeeklyAgendaDay, animate: Boolean) {
        detail.removeAllViews()
        fun add(icon: View, color: Int, title: String, meta: String, action: () -> Unit) {
            val row = Mo2Components.listItem(context, icon, color, title, meta, Mo2Components.chevron(context))
            row.foreground = Mo2Drawables.rippleForeground(context, Mo2Colors.Ripple, 6)
            row.isFocusable = true
            row.setOnClickListener { action() }
            detail.addView(row)
        }
        if (day.hasStrength) {
            add(
                Mo2NavIconView(context, Mo2NavIcon.Strength, Mo2Colors.OnPrimarySoft), Mo2Colors.PrimarySoft,
                day.strengthTitle.ifBlank { day.title },
                (if (day.strengthCompleted) "Feito · " else "") + day.strengthMeta.ifBlank { day.meta },
            ) { onOpenStrength(day) }
        }
        if (day.hasRunning) {
            add(
                Mo2NavIconView(context, Mo2NavIcon.Running, Mo2Colors.OnRunningSoft), Mo2Colors.RunningSoft,
                day.runningTitle.ifBlank { day.title },
                (if (day.runningCompleted) "Feito · " else "") + day.runningMeta.ifBlank { day.meta },
            ) { onOpenRunning(day) }
        }
        if (!day.hasStrength && !day.hasRunning) {
            add(
                Mo2ActionIconView(context, Mo2ActionIcon.Coach, Mo2Colors.TextSecondary), Mo2Colors.SurfaceAlt,
                day.title, day.description,
            ) { onOpenRecovery(day) }
        }
        add(
            Mo2ActionIconView(context, Mo2ActionIcon.Calendar, Mo2Colors.TextSecondary), Mo2Colors.SurfaceAlt,
            "Planejamento completo", weekLabel,
        ) { onOpenFullPlan() }
        Mo2Components.styleSegments(detail)

        detail.animate().cancel()
        detail.alpha = 1f
        if (animate && !reduceMotion) {
            detail.alpha = 0f
            detail.animate().alpha(1f).setDuration(150L).start()
        }
    }

    private fun statusLabel(status: Mo2WeeklyAgendaStatus): String = when (status) {
        Mo2WeeklyAgendaStatus.Completed -> "concluído"
        Mo2WeeklyAgendaStatus.Partial -> "parcialmente concluído"
        Mo2WeeklyAgendaStatus.Pending -> "pendente"
        Mo2WeeklyAgendaStatus.Recovery -> "recuperação"
    }
}
