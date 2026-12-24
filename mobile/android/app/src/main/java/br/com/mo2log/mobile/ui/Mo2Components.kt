package br.com.mo2log.mobile.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

object Mo2Components {
    fun label(
        context: Context,
        text: String,
        color: Int = Mo2Colors.TextPrimary,
        size: Float = Mo2Type.Body,
        bold: Boolean = false,
    ): TextView {
        val view = TextView(context)
        view.text = text
        view.setTextColor(color)
        view.textSize = size.coerceAtLeast(Mo2Type.Label)
        view.setLineSpacing(0f, 1.08f)
        if (bold) {
            // Titulos usam a fonte da marca; cronometros e textos menores continuam em Roboto.
            view.typeface = if (size >= Mo2Type.SectionTitle && size < 48f) Mo2Fonts.display(context) else Mo2Fonts.Medium
        }
        return view
    }

    fun kicker(context: Context, text: String): TextView {
        return label(
            context,
            text,
            Mo2Colors.TextSecondary,
            Mo2Type.Label,
            true,
        )
    }

    fun card(context: Context, color: Int = Mo2Colors.SurfaceAlt): LinearLayout {
        val box = LinearLayout(context)
        box.setPadding(
            context.mo2Dp(Mo2Spacing.Lg),
            context.mo2Dp(Mo2Spacing.Lg),
            context.mo2Dp(Mo2Spacing.Lg),
            context.mo2Dp(Mo2Spacing.Lg),
        )
        box.background = Mo2Drawables.rounded(context, color, Mo2Radius.Lg, Mo2Colors.Border)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        params.setMargins(0, context.mo2Dp(Mo2Spacing.Sm), 0, context.mo2Dp(Mo2Spacing.Sm))
        box.layoutParams = params
        return box
    }

    fun badge(context: Context, text: String, active: Boolean = true): TextView {
        val view = label(
            context,
            text,
            if (active) Mo2Colors.OnPrimarySoft else Mo2Colors.TextSecondary,
            Mo2Type.Label,
            true,
        )
        view.gravity = Gravity.CENTER
        view.setPadding(context.mo2Dp(Mo2Spacing.Md), 0, context.mo2Dp(Mo2Spacing.Md), 0)
        view.includeFontPadding = false
        view.minHeight = context.mo2Dp(32)
        view.background = Mo2Drawables.rounded(
            context,
            if (active) Mo2Colors.PrimarySoft else Mo2Colors.SurfaceAlt,
            Mo2Radius.Sm,
        )
        return view
    }

    fun actionButton(
        context: Context,
        text: String,
        color: Int = Mo2Colors.Primary,
        textColor: Int = Mo2Colors.OnPrimary,
    ): Button {
        val button = Button(context)
        button.text = text
        button.textSize = Mo2Type.Button
        button.typeface = Mo2Fonts.Medium
        button.stateListAnimator = null
        button.maxLines = 2
        styleButton(button, color, textColor)
        button.foreground = Mo2Drawables.rippleForeground(
            context,
            Mo2Colors.Ripple,
            Mo2Radius.Pill,
        )
        button.isAllCaps = false
        button.gravity = Gravity.CENTER
        button.contentDescription = text
        button.minHeight = context.mo2Dp(48)
        button.minimumHeight = context.mo2Dp(48)
        button.minWidth = context.mo2Dp(48)
        button.minimumWidth = context.mo2Dp(48)
        button.includeFontPadding = false
        button.setPadding(context.mo2Dp(Mo2Spacing.Lg), 0, context.mo2Dp(Mo2Spacing.Lg), 0)
        button.elevation = 0f
        return button
    }

    /** O par de cores pedido pela tela define o papel do botao: principal, tonal, destrutivo ou neutro. */
    fun styleButton(button: Button, color: Int, textColor: Int) {
        val (fill, content) = when {
            color == Mo2Colors.Primary -> Mo2Colors.Primary to Mo2Colors.OnPrimary
            textColor == Mo2Colors.Error -> Mo2Colors.ErrorSoft to Mo2Colors.OnErrorSoft
            textColor == Mo2Colors.Primary -> Mo2Colors.PrimarySoft to Mo2Colors.OnPrimarySoft
            textColor == Mo2Colors.Running -> Mo2Colors.RunningSoft to Mo2Colors.OnRunningSoft
            textColor == Mo2Colors.Warning -> Mo2Colors.WarningSoft to Mo2Colors.OnWarningSoft
            else -> Mo2Colors.SurfaceAlt to textColor
        }
        button.setTextColor(
            ColorStateList(
                arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
                intArrayOf(Mo2Colors.TextSecondary, content),
            ),
        )
        button.background = Mo2Drawables.pressed(
            context = button.context,
            color = fill,
            pressedColor = if (color == Mo2Colors.Primary) Mo2Colors.PrimaryDark else fill,
            disabledColor = Mo2Colors.Disabled,
            radiusDp = Mo2Radius.Pill,
        )
    }

    /** Troca divisores por uma lista agrupada: cada item vira um bloco, com 3dp entre eles. */
    fun styleSegments(group: LinearLayout, color: Int = Mo2Colors.Surface): LinearLayout {
        val context = group.context
        for (index in group.childCount - 1 downTo 0) {
            if (group.getChildAt(index).javaClass == View::class.java) group.removeViewAt(index)
        }
        group.background = null
        group.setPadding(0, 0, 0, 0)
        for (index in 0 until group.childCount) {
            val row = group.getChildAt(index)
            row.background = Mo2Drawables.segment(context, color, index == 0, index == group.childCount - 1)
            row.setPadding(
                context.mo2Dp(Mo2Spacing.Lg),
                context.mo2Dp(Mo2Spacing.Md),
                context.mo2Dp(Mo2Spacing.Md),
                context.mo2Dp(Mo2Spacing.Md),
            )
            row.minimumHeight = context.mo2Dp(72)
            (row.layoutParams as LinearLayout.LayoutParams).topMargin = if (index == 0) 0 else context.mo2Dp(3)
        }
        return group
    }

    /** Linha padrao de lista: icone em circulo, titulo, apoio e um elemento opcional no fim. */
    fun listItem(
        context: Context,
        icon: View,
        iconBackground: Int,
        title: String,
        subtitle: String,
        trailing: View? = null,
    ): LinearLayout {
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val circle = FrameLayout(context)
        circle.background = Mo2Drawables.rounded(context, iconBackground, Mo2Radius.Pill)
        circle.addView(icon, FrameLayout.LayoutParams(context.mo2Dp(24), context.mo2Dp(24), Gravity.CENTER))
        row.addView(circle, LinearLayout.LayoutParams(context.mo2Dp(44), context.mo2Dp(44)))
        val text = LinearLayout(context)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label(context, title, Mo2Colors.TextPrimary, 16f, true))
        if (subtitle.isNotBlank()) text.addView(label(context, subtitle, Mo2Colors.TextSecondary, 14f, false))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = context.mo2Dp(14)
            marginEnd = context.mo2Dp(Mo2Spacing.Sm)
        })
        if (trailing != null) row.addView(trailing)
        row.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        return row
    }

    fun chevron(context: Context, color: Int = Mo2Colors.TextSecondary): View =
        Mo2ActionIconView(context, Mo2ActionIcon.ChevronRight, color).apply {
            layoutParams = LinearLayout.LayoutParams(context.mo2Dp(20), context.mo2Dp(20))
        }

    fun bottomNavigationItem(
        context: Context,
        title: String,
        icon: Mo2NavIcon,
        active: Boolean,
        onClick: () -> Unit,
    ): LinearLayout {
        val color = if (active) Mo2Colors.OnPrimarySoft else Mo2Colors.TextSecondary
        val labelColor = if (active) Mo2Colors.TextPrimary else Mo2Colors.TextSecondary
        val item = LinearLayout(context)
        item.orientation = LinearLayout.VERTICAL
        item.gravity = Gravity.CENTER
        item.setPadding(
            context.mo2Dp(Mo2Spacing.Xs),
            context.mo2Dp(Mo2Spacing.Xs),
            context.mo2Dp(Mo2Spacing.Xs),
            context.mo2Dp(Mo2Spacing.Xs),
        )
        item.setBackgroundColor(Color.TRANSPARENT)
        item.foreground = Mo2Drawables.rippleForeground(
            context,
            Mo2Colors.Ripple,
            Mo2Radius.Md,
        )
        item.minimumHeight = context.mo2Dp(64)
        item.isClickable = true
        item.isFocusable = true
        item.isSelected = active
        item.contentDescription = if (active) "$title, selecionado" else title
        item.setOnClickListener { onClick() }

        val indicator = FrameLayout(context)
        indicator.background = Mo2Drawables.rounded(
            context,
            if (active) Mo2Colors.PrimarySoft else Color.TRANSPARENT,
            Mo2Radius.Pill,
        )
        indicator.addView(
            Mo2NavIconView(context, icon, color),
            FrameLayout.LayoutParams(context.mo2Dp(24), context.mo2Dp(24), Gravity.CENTER),
        )
        item.addView(indicator, LinearLayout.LayoutParams(context.mo2Dp(64), context.mo2Dp(32)))

        val label = label(context, title, labelColor, Mo2Type.Label, true)
        label.gravity = Gravity.CENTER
        label.includeFontPadding = false
        val labelParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        labelParams.setMargins(0, context.mo2Dp(Mo2Spacing.Xs), 0, 0)
        item.addView(label, labelParams)
        return item
    }

    fun sectionHeader(context: Context, text: String): TextView {
        val view = label(context, text, Mo2Colors.TextPrimary, Mo2Type.SectionTitle, true)
        view.setPadding(context.mo2Dp(Mo2Spacing.Xs), context.mo2Dp(Mo2Spacing.Lg), 0, context.mo2Dp(10))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) view.isAccessibilityHeading = true
        return view
    }

    fun progressBar(
        context: Context,
        percent: Int,
        fillColor: Int = Mo2Colors.Primary,
    ): LinearLayout {
        val clamped = percent.coerceIn(0, 100)
        val bar = LinearLayout(context)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.background = Mo2Drawables.rounded(context, Mo2Colors.SurfaceAlt, Mo2Radius.Pill)

        val fill = View(context)
        fill.background = Mo2Drawables.rounded(context, fillColor, Mo2Radius.Pill)
        val empty = View(context)

        val fillWeight = if (clamped == 0) 0.0001f else clamped.toFloat()
        val emptyWeight = if (clamped == 100) 0.0001f else (100 - clamped).toFloat()
        bar.addView(fill, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, fillWeight))
        bar.addView(empty, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, emptyWeight))
        return bar
    }

    fun metricCard(
        context: Context,
        title: String,
        value: String,
        detail: String,
        accent: Int = Mo2Colors.Primary,
    ): LinearLayout {
        val box = card(context, Mo2Colors.SurfaceAlt)
        box.orientation = LinearLayout.VERTICAL
        box.addView(kicker(context, title))
        box.addView(label(context, value, Mo2Colors.TextPrimary, Mo2Type.SectionTitle, true))
        if (detail.isNotBlank()) box.addView(label(context, detail, Mo2Colors.TextSecondary, Mo2Type.Label, false))
        val marker = View(context)
        marker.background = Mo2Drawables.rounded(context, accent, Mo2Radius.Pill)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.mo2Dp(4))
        params.setMargins(0, context.mo2Dp(Mo2Spacing.Md), 0, 0)
        box.addView(marker, params)
        return box
    }

    fun timerDisplay(
        context: Context,
        value: String,
        caption: String,
        active: Boolean,
    ): LinearLayout {
        val box = card(context, if (active) Mo2Colors.SurfaceElevated else Mo2Colors.SurfaceAlt)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER
        box.addView(label(context, value, if (active) Mo2Colors.Warning else Mo2Colors.TextPrimary, Mo2Type.Timer, true))
        box.addView(label(context, caption, Mo2Colors.TextSecondary, Mo2Type.Label, false))
        return box
    }
}
