package br.com.mo2log.mobile.ui

import android.content.Context
import kotlin.math.roundToInt

object Mo2Colors {
    var palette: Mo2Palette = Mo2Palettes.Dark

    val Background: Int get() = palette.background
    val Surface: Int get() = palette.surface
    val SurfaceAlt: Int get() = palette.surfaceAlt
    val SurfaceElevated: Int get() = palette.surfaceElevated
    val Border: Int get() = palette.border
    val Outline: Int get() = palette.outline
    val Primary: Int get() = palette.primary
    val PrimaryDark: Int get() = palette.primaryPressed
    val OnPrimary: Int get() = palette.onPrimary
    val PrimarySoft: Int get() = palette.primaryContainer
    val OnPrimarySoft: Int get() = palette.onPrimaryContainer
    val PrimaryBar: Int get() = palette.primaryBar
    val TextPrimary: Int get() = palette.textPrimary
    val TextSecondary: Int get() = palette.textSecondary
    val TextMuted: Int get() = palette.textMuted
    val Disabled: Int get() = palette.disabled
    val Warning: Int get() = palette.warning
    val WarningSoft: Int get() = palette.warningContainer
    val OnWarningSoft: Int get() = palette.onWarningContainer
    val Error: Int get() = palette.error
    val ErrorSoft: Int get() = palette.errorContainer
    val OnErrorSoft: Int get() = palette.onErrorContainer
    val Running: Int get() = palette.running
    val RunningSoft: Int get() = palette.runningContainer
    val RunningFaint: Int get() = palette.runningContainerSoft
    val OnRunningSoft: Int get() = palette.onRunningContainer
    val RunningBar: Int get() = palette.runningBar
    val Ripple: Int get() = palette.ripple

    /** No escuro, o fundo branco das animacoes recebe esta cor para nao ofuscar; no claro, fica como esta. */
    val MediaTint: Int
        get() = if (palette.isDark) Mo2Palettes.blend(palette.textPrimary, palette.textSecondary, 0.6f) else 0xFFFFFFFF.toInt()
}

/** Vermelho cheio das acoes que apagam, igual nos dois temas; o branco sobre ele tem contraste acima de 6:1. */
const val Mo2Danger = 0xFFB3261E.toInt()

object Mo2Spacing {
    const val Xs = 4
    const val Sm = 8
    const val Md = 12
    const val Lg = 16
    const val Xl = 20
    const val Xxl = 24
}

object Mo2Radius {
    const val Sm = 12
    const val Md = 20
    const val Lg = 28
    const val Modal = 28
    const val Pill = 999
}

object Mo2Type {
    const val Label = 12f
    const val BodySmall = 14f
    const val Body = 16f
    const val Button = 16f
    const val SectionTitle = 20f
    const val Title = 24f
    const val Display = 28f
    const val Timer = 56f
}

fun Context.mo2Dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()
