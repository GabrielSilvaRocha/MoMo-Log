package br.com.mo2log.mobile.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable

object Mo2Drawables {
    fun rounded(
        context: Context,
        color: Int,
        radiusDp: Int = Mo2Radius.Md,
        strokeColor: Int? = null,
        strokeDp: Int = 1,
    ): GradientDrawable {
        val drawable = GradientDrawable()
        drawable.setColor(color)
        drawable.cornerRadius = context.mo2Dp(radiusDp).toFloat()
        if (strokeColor != null && strokeColor != Mo2Colors.Border) drawable.setStroke(context.mo2Dp(strokeDp), strokeColor)
        return drawable
    }

    fun pressed(
        context: Context,
        color: Int,
        pressedColor: Int,
        disabledColor: Int = Mo2Colors.Disabled,
        radiusDp: Int = Mo2Radius.Md,
        strokeColor: Int? = null,
    ): StateListDrawable {
        val states = StateListDrawable()
        states.addState(
            intArrayOf(-android.R.attr.state_enabled),
            rounded(context, disabledColor, radiusDp),
        )
        states.addState(
            intArrayOf(android.R.attr.state_pressed),
            rounded(context, pressedColor, radiusDp, strokeColor),
        )
        states.addState(
            intArrayOf(),
            rounded(context, color, radiusDp, strokeColor),
        )
        return states
    }

    fun rippleForeground(
        context: Context,
        color: Int,
        radiusDp: Int = Mo2Radius.Md,
    ): RippleDrawable {
        val mask = rounded(context, android.graphics.Color.WHITE, radiusDp)
        return RippleDrawable(ColorStateList.valueOf(color), null, mask)
    }

    fun roundedPx(
        context: Context,
        color: Int,
        radiusPx: Int,
        strokeColor: Int? = null,
        strokeDp: Int = 1,
    ): GradientDrawable {
        val drawable = GradientDrawable()
        drawable.setColor(color)
        drawable.cornerRadius = radiusPx.toFloat()
        if (strokeColor != null && strokeColor != Mo2Colors.Border) drawable.setStroke(context.mo2Dp(strokeDp), strokeColor)
        return drawable
    }

    fun corners(context: Context, color: Int, tl: Int, tr: Int, br: Int, bl: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadii = listOf(tl, tr, br, bl).flatMap { r -> List(2) { context.mo2Dp(r).toFloat() } }.toFloatArray()
        }

    /** Item de lista agrupada: cantos grandes nas pontas do grupo e pequenos entre os itens. */
    fun segment(context: Context, color: Int, first: Boolean, last: Boolean): GradientDrawable {
        val large = context.mo2Dp(24).toFloat()
        val small = context.mo2Dp(6).toFloat()
        val top = if (first) large else small
        val bottom = if (last) large else small
        return GradientDrawable().apply {
            setColor(color)
            cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
        }
    }

    /** Opcao de um grupo conectado; a selecionada vira pilula. */
    fun connected(context: Context, color: Int, first: Boolean, last: Boolean, active: Boolean): GradientDrawable {
        val large = context.mo2Dp(26).toFloat()
        val small = context.mo2Dp(8).toFloat()
        val left = if (first || active) large else small
        val right = if (last || active) large else small
        return GradientDrawable().apply {
            setColor(color)
            cornerRadii = floatArrayOf(left, left, right, right, right, right, left, left)
        }
    }
}
