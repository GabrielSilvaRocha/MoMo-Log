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

    /** Aparencia da versao 12.5.10, usada enquanto os componentes sao migrados. */
    val LegacyDark = Mo2Palette(
        isDark = true,
        background = hex(0x0F172A), surface = hex(0x111827), surfaceAlt = hex(0x1E293B),
        surfaceElevated = hex(0x24364A), border = hex(0x334155), outline = hex(0x4A6078),
        textPrimary = hex(0xF8FAFC), textSecondary = hex(0x94A3B8), textMuted = hex(0x64748B),
        disabled = hex(0x475569), primary = hex(0x22C55E), primaryPressed = hex(0x16A34A),
        onPrimary = hex(0x0F172A), primaryContainer = hex(0x14532D), onPrimaryContainer = hex(0x22C55E),
        primaryBar = hex(0x22C55E), running = hex(0x38BDF8), runningContainer = hex(0x112F43),
        runningContainerSoft = hex(0x112235), onRunningContainer = hex(0x38BDF8), runningBar = hex(0x38BDF8),
        warning = hex(0xFACC15), warningContainer = hex(0x705000), onWarningContainer = hex(0xFACC15),
        error = hex(0xEF4444), errorContainer = hex(0x3B1F2F), onErrorContainer = hex(0xEF4444),
        ripple = 0x30F8FAFC,
    )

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
