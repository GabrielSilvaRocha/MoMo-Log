package br.com.mo2log.mobile.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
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
        view.setPadding(0, context.mo2Dp(Mo2Spacing.Xxl), 0, context.mo2Dp(Mo2Spacing.Sm))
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
