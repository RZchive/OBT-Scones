package com.example.obt_scones.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Menyimpan & menerapkan pilihan tema (Terang / Gelap / Ikuti Sistem) ke SharedPreferences. */
object ThemeHelper {
    private const val PREFS = "SiManDatPrefs"
    private const val KEY_THEME = "themeMode"

    val OPSI = arrayOf("Terang", "Gelap", "Ikuti Sistem")
    private val MODES = intArrayOf(
        AppCompatDelegate.MODE_NIGHT_NO,
        AppCompatDelegate.MODE_NIGHT_YES,
        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    )

    fun getSavedMode(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    fun getSelectedIndex(context: Context): Int = MODES.indexOf(getSavedMode(context)).coerceAtLeast(0)

    fun getLabel(context: Context): String = OPSI[getSelectedIndex(context)]

    fun applySaved(context: Context) {
        AppCompatDelegate.setDefaultNightMode(getSavedMode(context))
    }

    fun setMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_THEME, mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun setByIndex(context: Context, index: Int) = setMode(context, MODES[index])
}
