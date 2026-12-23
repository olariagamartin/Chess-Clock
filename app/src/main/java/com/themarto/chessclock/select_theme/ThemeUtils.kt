package com.themarto.chessclock.select_theme

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import android.content.Context
import android.view.ContextThemeWrapper
import com.themarto.chessclock.R
import com.themarto.chessclock.SettingsFragment
import com.themarto.chessclock.select_theme.models.*

object ThemeUtils {
    const val CUSTOM_KEY = "chess_clock_custom_theme_id"
    const val SELECTED_THEME_KEY = "chess_clock_selected_theme"

    private val presets = listOf(
        R.style.Theme_One to R.string.theme_classic,
        R.style.Theme_Two to R.string.theme_rose,
        R.style.Theme_Three to R.string.theme_sky,
        R.style.Theme_Four to R.string.theme_lime,
        R.style.Theme_Five to R.string.theme_gold,
        R.style.Theme_Six to R.string.theme_red
    )

    fun presetKey(id: Int) = ThemeKey.Preset(if (id in 1..presets.size) id else 1)

    fun preferences(context: Context) =
        context.getSharedPreferences(SettingsFragment.PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun selectedPreset(context: Context) =
        presetKey(preferences(context).getInt(SELECTED_THEME_KEY, 1))

    fun getSelectedTheme(context: Context) = presets[selectedPreset(context).id - 1].first

    fun catalog(context: Context) = presets.mapIndexed { index, (style, name) ->
        val attrs = intArrayOf(R.attr.playerOneColor, R.attr.playerOneTextColor,
            R.attr.playerTwoColor, R.attr.playerTwoTextColor)
        val colors = ContextThemeWrapper(context, style).obtainStyledAttributes(attrs)
        val palette = try {
            Palette(colors.getColor(0, 0), colors.getColor(1, 0),
                colors.getColor(2, 0), colors.getColor(3, 0))
        } finally {
            colors.recycle()
        }
        Theme(ThemeKey.Preset(index + 1), palette, name)
    }

    private fun foreground(background: Int) =
        if (ColorUtils.calculateContrast(Color.BLACK, background) >=
            ColorUtils.calculateContrast(Color.WHITE, background)) Color.BLACK else Color.WHITE

    fun customPalette(top: Int, bottom: Int) =
        Palette(top, foreground(top), bottom, foreground(bottom))

    private val rgbPattern = Regex("#?[0-9a-fA-F]{6}")

    fun parseHex(text: String): Int? {
        if (!rgbPattern.matches(text)) return null
        return text.removePrefix("#").toInt(16) or 0xFF000000.toInt()
    }

    fun hex(color: Int) = "#%06X".format(color and 0xFFFFFF)
}
