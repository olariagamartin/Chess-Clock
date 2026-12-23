package com.themarto.chessclock.select_theme

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.themarto.chessclock.select_theme.models.*

data class ThemesState(val themes: List<Theme>, val selected: ThemeKey) {
    val active = themes.first { it.key == selected }
}

class ThemesViewModel(app: Application) : AndroidViewModel(app) {
    private val preferences = ThemeUtils.preferences(app)
    private val presets = ThemeUtils.catalog(app)
    private val current = MutableLiveData(ThemesState(presets, ThemeUtils.selectedPreset(app)))
    val state: LiveData<ThemesState> = current

    fun select(key: ThemeKey) {
        if (key !is ThemeKey.Preset || presets.none { it.key == key }) return
        preferences.edit().putInt(ThemeUtils.SELECTED_THEME_KEY, key.id).apply()
        current.value = ThemesState(presets, key)
    }
}
