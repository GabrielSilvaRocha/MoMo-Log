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
}
