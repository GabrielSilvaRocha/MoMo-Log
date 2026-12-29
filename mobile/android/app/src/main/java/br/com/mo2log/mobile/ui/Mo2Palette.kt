package br.com.mo2log.mobile.ui

/** Cores por funcao. Cada tema fornece uma instancia; as telas nunca escolhem um valor fixo. */
data class Mo2Palette(
    val isDark: Boolean,
    val background: Int,
    val surface: Int,
    val surfaceAlt: Int,
    val surfaceElevated: Int,
    val border: Int,
    val outline: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val disabled: Int,
    val primary: Int,
    val primaryPressed: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val primaryBar: Int,
    val running: Int,
    val runningContainer: Int,
    val runningContainerSoft: Int,
    val onRunningContainer: Int,
    val runningBar: Int,
    val warning: Int,
    val warningContainer: Int,
    val onWarningContainer: Int,
    val error: Int,
    val errorContainer: Int,
    val onErrorContainer: Int,
    val ripple: Int,
)

object Mo2Palettes {
    private fun hex(rgb: Long): Int = (0xFF000000 or rgb).toInt()

    val Light = Mo2Palette(
        isDark = false,
        background = hex(0xF7FBF3),
        surface = hex(0xEAF0E6),
        surfaceAlt = hex(0xDBE4D7),
        surfaceElevated = hex(0xEAF0E6),
        border = hex(0xC2CBBE),
        outline = hex(0x6D7B6C),
        textPrimary = hex(0x161D16),
        textSecondary = hex(0x424A41),
        textMuted = hex(0x424A41),
        disabled = hex(0xDBE4D7),
        primary = hex(0x006E2F),
        primaryPressed = hex(0x00531F),
        onPrimary = hex(0xFFFFFF),
        primaryContainer = hex(0xCBF0CE),
        onPrimaryContainer = hex(0x00461C),
        primaryBar = hex(0x4A9459),
        running = hex(0x006591),
        runningContainer = hex(0xD3E8FD),
        runningContainerSoft = hex(0xE3EFF9),
        onRunningContainer = hex(0x003F5C),
        runningBar = hex(0x4A8DB5),
        warning = hex(0x785900),
        warningContainer = hex(0xFFE09F),
        onWarningContainer = hex(0x4A3600),
        error = hex(0xBA1A1A),
        errorContainer = hex(0xFFDAD6),
        onErrorContainer = hex(0x8C0009),
        ripple = 0x1F161D16,
    )

    val Dark = Mo2Palette(
        isDark = true,
        background = hex(0x0F1510),
        surface = hex(0x1C231C),
        surfaceAlt = hex(0x313831),
        surfaceElevated = hex(0x1C231C),
        border = hex(0x3F493E),
        outline = hex(0x8A9587),
        textPrimary = hex(0xDFE6DA),
        textSecondary = hex(0xBFC9BB),
        textMuted = hex(0xBFC9BB),
        disabled = hex(0x313831),
        primary = hex(0x4BE277),
        primaryPressed = hex(0x2FC863),
        onPrimary = hex(0x003915),
        primaryContainer = hex(0x1E4A2B),
        onPrimaryContainer = hex(0xBDF3C6),
        primaryBar = hex(0x3C8A53),
        running = hex(0x89CEFF),
        runningContainer = hex(0x1D4259),
        runningContainerSoft = hex(0x1A2A33),
        onRunningContainer = hex(0xCDE7FD),
        runningBar = hex(0x4583A8),
        warning = hex(0xF2BF48),
        warningContainer = hex(0x4F401A),
        onWarningContainer = hex(0xFFE09F),
        error = hex(0xFFB4AB),
        errorContainer = hex(0x5E1F1D),
        onErrorContainer = hex(0xFFDAD6),
        ripple = 0x29DFE6DA,
    )

    fun of(accent: Mo2Accent, dark: Boolean): Mo2Palette = when (accent) {
        Mo2Accent.Green -> if (dark) Dark else Light
        Mo2Accent.Emerald -> if (dark) Mo2AccentPalettes.EmeraldDark else Mo2AccentPalettes.EmeraldLight
        Mo2Accent.Teal -> if (dark) Mo2AccentPalettes.TealDark else Mo2AccentPalettes.TealLight
        Mo2Accent.Cyan -> if (dark) Mo2AccentPalettes.CyanDark else Mo2AccentPalettes.CyanLight
        Mo2Accent.Sky -> if (dark) Mo2AccentPalettes.SkyDark else Mo2AccentPalettes.SkyLight
        Mo2Accent.Blue -> if (dark) Mo2AccentPalettes.BlueDark else Mo2AccentPalettes.BlueLight
        Mo2Accent.Indigo -> if (dark) Mo2AccentPalettes.IndigoDark else Mo2AccentPalettes.IndigoLight
        Mo2Accent.Violet -> if (dark) Mo2AccentPalettes.VioletDark else Mo2AccentPalettes.VioletLight
        Mo2Accent.Purple -> if (dark) Mo2AccentPalettes.PurpleDark else Mo2AccentPalettes.PurpleLight
        Mo2Accent.Magenta -> if (dark) Mo2AccentPalettes.MagentaDark else Mo2AccentPalettes.MagentaLight
        Mo2Accent.Pink -> if (dark) Mo2AccentPalettes.PinkDark else Mo2AccentPalettes.PinkLight
        Mo2Accent.Crimson -> if (dark) Mo2AccentPalettes.CrimsonDark else Mo2AccentPalettes.CrimsonLight
        Mo2Accent.Red -> if (dark) Mo2AccentPalettes.RedDark else Mo2AccentPalettes.RedLight
        Mo2Accent.Coral -> if (dark) Mo2AccentPalettes.CoralDark else Mo2AccentPalettes.CoralLight
        Mo2Accent.Orange -> if (dark) Mo2AccentPalettes.OrangeDark else Mo2AccentPalettes.OrangeLight
        Mo2Accent.Amber -> if (dark) Mo2AccentPalettes.AmberDark else Mo2AccentPalettes.AmberLight
        Mo2Accent.Yellow -> if (dark) Mo2AccentPalettes.YellowDark else Mo2AccentPalettes.YellowLight
        Mo2Accent.Lime -> if (dark) Mo2AccentPalettes.LimeDark else Mo2AccentPalettes.LimeLight
        Mo2Accent.Leaf -> if (dark) Mo2AccentPalettes.LeafDark else Mo2AccentPalettes.LeafLight
        Mo2Accent.Graphite -> if (dark) Mo2AccentPalettes.GraphiteDark else Mo2AccentPalettes.GraphiteLight
    }

    fun blend(from: Int, to: Int, amount: Float): Int {
        fun mix(shift: Int): Int {
            val a = from shr shift and 0xFF
            val b = to shr shift and 0xFF
            return (a + (b - a) * amount).toInt().coerceIn(0, 255) shl shift
        }
        return (0xFF shl 24) or mix(16) or mix(8) or mix(0)
    }

    fun contrast(first: Int, second: Int): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    /** Texto precisa de 4,5:1; contornos de controle e barras de grafico precisam de 3:1. */
    fun isReadable(p: Mo2Palette): Boolean {
        val surfaces = listOf(p.background, p.surface, p.surfaceAlt)
        val text = surfaces.flatMap { s -> listOf(p.textPrimary to s, p.textSecondary to s) } +
            listOf(p.background, p.surface).flatMap { s ->
                listOf(p.primary to s, p.running to s, p.warning to s, p.error to s)
            } + listOf(
                p.onPrimary to p.primary,
                p.onPrimaryContainer to p.primaryContainer,
                p.onRunningContainer to p.runningContainer,
                p.onWarningContainer to p.warningContainer,
                p.onErrorContainer to p.errorContainer,
            )
        val graphics = surfaces.map { s -> p.outline to s } +
            listOf(p.primaryBar to p.surface, p.runningBar to p.surface)
        return text.all { (a, b) -> contrast(a, b) >= 4.5 } && graphics.all { (a, b) -> contrast(a, b) >= 3.0 }
    }

    private fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val value = (color shr shift and 0xFF) / 255.0
            return if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
