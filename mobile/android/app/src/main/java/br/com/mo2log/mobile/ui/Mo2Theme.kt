package br.com.mo2log.mobile.ui

import android.annotation.TargetApi
import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.WindowInsetsController
import br.com.mo2log.mobile.R

enum class Mo2ThemeMode(val key: String) {
    Light("light"),
    Dark("dark"),
    System("system");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        Light -> false
        Dark -> true
        System -> systemDark
    }

    companion object {
        /** Quem ja usa o app continua no escuro; instalacoes novas acompanham o Android. */
        fun resolve(saved: String?, hasExistingData: Boolean): Mo2ThemeMode =
            values().firstOrNull { it.key == saved } ?: if (hasExistingData) Dark else System
    }
}

/** Preferencias visuais ficam so neste aparelho, em arquivo separado dos registros e fora do backup. */
object Mo2Theme {
    private const val PrefsName = "mo2log_ui"
    private const val ModeKey = "theme_mode"
    private const val WallpaperKey = "wallpaper_colors"
    private const val AccentKey = "accent_color"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    fun supportsWallpaperColors(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun mode(context: Context): Mo2ThemeMode {
        val saved = prefs(context).getString(ModeKey, null)
        val hasData = saved == null &&
            context.getSharedPreferences("mo2log_native", Context.MODE_PRIVATE).all.isNotEmpty()
        val mode = Mo2ThemeMode.resolve(saved, hasData)
        if (saved == null) prefs(context).edit().putString(ModeKey, mode.key).apply()
        return mode
    }

    fun usesWallpaperColors(context: Context): Boolean =
        supportsWallpaperColors() && prefs(context).getBoolean(WallpaperKey, false)

    /** Cor escolhida, mesmo que o papel de parede esteja em uso no momento. */
    fun savedAccent(context: Context): Mo2Accent = Mo2Accent.resolve(prefs(context).getString(AccentKey, null))

    /** Cor de marca em uso. Com as cores do papel de parede, a base continua verde. */
    fun accent(context: Context): Mo2Accent =
        if (usesWallpaperColors(context)) Mo2Accent.Green else savedAccent(context)

    fun brandPalette(context: Context, dark: Boolean): Mo2Palette = Mo2Palettes.of(accent(context), dark)

    fun setAccent(context: Context, accent: Mo2Accent) {
        prefs(context).edit().putString(AccentKey, accent.key).apply()
    }

    fun setMode(context: Context, mode: Mo2ThemeMode) {
        prefs(context).edit().putString(ModeKey, mode.key).apply()
    }

    fun setWallpaperColors(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(WallpaperKey, enabled).apply()
    }

    /** Define cores, tema nativo e barras. Deve rodar antes de qualquer view ser criada. */
    fun apply(activity: Activity) {
        val mode = mode(activity)
        syncSystemNightMode(activity, mode)
        val dark = mode.isDark(systemIsDark(activity, mode))
        val brand = brandPalette(activity, dark)
        Mo2Colors.palette = if (usesWallpaperColors(activity)) wallpaperPalette(activity, brand) else brand
        val base = if (dark) R.style.AppTheme_Dark else R.style.AppTheme_Light
        activity.setTheme(base)
        // Um tema novo a cada troca: somar estilos ao mesmo tema faz o Android devolver fundos de menu
        // e dialogo guardados com a cor anterior.
        val fresh = activity.resources.newTheme()
        fresh.applyStyle(base, true)
        accentOverlay(accent(activity), dark)?.let { fresh.applyStyle(it, true) }
        activity.theme.setTo(fresh)
        activity.window.setBackgroundDrawable(ColorDrawable(Mo2Colors.Background))
        applySystemBars(activity, dark)
    }

    private fun accentOverlay(accent: Mo2Accent, dark: Boolean): Int? = when (accent) {
        Mo2Accent.Green -> null
        Mo2Accent.Emerald -> if (dark) R.style.Mo2_Accent_Emerald_Dark else R.style.Mo2_Accent_Emerald_Light
        Mo2Accent.Teal -> if (dark) R.style.Mo2_Accent_Teal_Dark else R.style.Mo2_Accent_Teal_Light
        Mo2Accent.Cyan -> if (dark) R.style.Mo2_Accent_Cyan_Dark else R.style.Mo2_Accent_Cyan_Light
        Mo2Accent.Sky -> if (dark) R.style.Mo2_Accent_Sky_Dark else R.style.Mo2_Accent_Sky_Light
        Mo2Accent.Blue -> if (dark) R.style.Mo2_Accent_Blue_Dark else R.style.Mo2_Accent_Blue_Light
        Mo2Accent.Indigo -> if (dark) R.style.Mo2_Accent_Indigo_Dark else R.style.Mo2_Accent_Indigo_Light
        Mo2Accent.Violet -> if (dark) R.style.Mo2_Accent_Violet_Dark else R.style.Mo2_Accent_Violet_Light
        Mo2Accent.Purple -> if (dark) R.style.Mo2_Accent_Purple_Dark else R.style.Mo2_Accent_Purple_Light
        Mo2Accent.Magenta -> if (dark) R.style.Mo2_Accent_Magenta_Dark else R.style.Mo2_Accent_Magenta_Light
        Mo2Accent.Pink -> if (dark) R.style.Mo2_Accent_Pink_Dark else R.style.Mo2_Accent_Pink_Light
        Mo2Accent.Crimson -> if (dark) R.style.Mo2_Accent_Crimson_Dark else R.style.Mo2_Accent_Crimson_Light
        Mo2Accent.Red -> if (dark) R.style.Mo2_Accent_Red_Dark else R.style.Mo2_Accent_Red_Light
        Mo2Accent.Coral -> if (dark) R.style.Mo2_Accent_Coral_Dark else R.style.Mo2_Accent_Coral_Light
        Mo2Accent.Orange -> if (dark) R.style.Mo2_Accent_Orange_Dark else R.style.Mo2_Accent_Orange_Light
        Mo2Accent.Amber -> if (dark) R.style.Mo2_Accent_Amber_Dark else R.style.Mo2_Accent_Amber_Light
        Mo2Accent.Yellow -> if (dark) R.style.Mo2_Accent_Yellow_Dark else R.style.Mo2_Accent_Yellow_Light
        Mo2Accent.Lime -> if (dark) R.style.Mo2_Accent_Lime_Dark else R.style.Mo2_Accent_Lime_Light
        Mo2Accent.Leaf -> if (dark) R.style.Mo2_Accent_Leaf_Dark else R.style.Mo2_Accent_Leaf_Light
        Mo2Accent.Graphite -> if (dark) R.style.Mo2_Accent_Graphite_Dark else R.style.Mo2_Accent_Graphite_Light
    }

    private fun systemIsDark(context: Context, mode: Mo2ThemeMode): Boolean {
        // Em "Seguir o sistema" a configuracao do app ainda pode refletir a escolha anterior.
        val source = if (mode == Mo2ThemeMode.System && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            android.content.res.Resources.getSystem().configuration
        } else {
            context.resources.configuration
        }
        return source.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    /** No Android 12+, a tela de abertura passa a usar o tema escolhido, sem piscar. */
    private fun syncSystemNightMode(context: Context, mode: Mo2ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        context.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
            when (mode) {
                Mo2ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
                Mo2ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
                Mo2ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
            },
        )
    }

    @Suppress("DEPRECATION")
    private fun applySystemBars(activity: Activity, dark: Boolean) {
        val window = activity.window
        window.statusBarColor = Mo2Colors.Background
        window.navigationBarColor = Mo2Colors.Surface
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.decorView.windowInsetsController?.setSystemBarsAppearance(if (dark) 0 else mask, mask)
        } else {
            val mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            val current = window.decorView.systemUiVisibility
            window.decorView.systemUiVisibility = if (dark) current and mask.inv() else current or mask
        }
    }

    @TargetApi(Build.VERSION_CODES.S)
    private fun wallpaperPalette(context: Context, brand: Mo2Palette): Mo2Palette {
        fun c(id: Int): Int = context.getColor(id)
        val dynamic = if (brand.isDark) {
            brand.copy(
                background = Mo2Palettes.blend(c(android.R.color.system_neutral1_900), 0xFF000000.toInt(), 0.25f),
                surface = c(android.R.color.system_neutral1_900),
                surfaceAlt = c(android.R.color.system_neutral1_800),
                surfaceElevated = c(android.R.color.system_neutral1_900),
                border = c(android.R.color.system_neutral2_700),
                outline = c(android.R.color.system_neutral2_400),
                textPrimary = c(android.R.color.system_neutral1_100),
                textSecondary = c(android.R.color.system_neutral2_200),
                textMuted = c(android.R.color.system_neutral2_200),
                disabled = c(android.R.color.system_neutral1_800),
                primary = c(android.R.color.system_accent1_200),
                primaryPressed = c(android.R.color.system_accent1_300),
                onPrimary = c(android.R.color.system_accent1_800),
                primaryContainer = c(android.R.color.system_accent1_700),
                onPrimaryContainer = c(android.R.color.system_accent1_100),
                primaryBar = c(android.R.color.system_accent1_400),
            )
        } else {
            brand.copy(
                background = c(android.R.color.system_neutral1_10),
                surface = c(android.R.color.system_neutral2_50),
                surfaceAlt = c(android.R.color.system_neutral2_100),
                surfaceElevated = c(android.R.color.system_neutral2_50),
                border = c(android.R.color.system_neutral2_200),
                outline = c(android.R.color.system_neutral2_500),
                textPrimary = c(android.R.color.system_neutral1_900),
                textSecondary = c(android.R.color.system_neutral2_700),
                textMuted = c(android.R.color.system_neutral2_700),
                disabled = c(android.R.color.system_neutral2_100),
                primary = c(android.R.color.system_accent1_600),
                primaryPressed = c(android.R.color.system_accent1_700),
                onPrimary = c(android.R.color.system_accent1_0),
                primaryContainer = c(android.R.color.system_accent1_100),
                onPrimaryContainer = c(android.R.color.system_accent1_800),
                primaryBar = c(android.R.color.system_accent1_500),
            )
        }
        return if (Mo2Palettes.isReadable(dynamic)) dynamic else brand
    }
}
