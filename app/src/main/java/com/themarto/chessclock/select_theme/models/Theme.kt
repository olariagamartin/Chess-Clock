package com.themarto.chessclock.select_theme.models

import androidx.annotation.ColorInt
import androidx.annotation.StringRes

sealed interface ThemeKey {
    data class Preset(val id: Int) : ThemeKey
    data class Custom(val id: Long) : ThemeKey
}

data class Palette(
    @ColorInt val top: Int,
    @ColorInt val topText: Int,
    @ColorInt val bottom: Int,
    @ColorInt val bottomText: Int
)

data class Theme(val key: ThemeKey, @StringRes val name: Int, val palette: Palette)
