package com.themarto.chessclock.select_theme

import android.app.Application
import android.database.SQLException
import androidx.lifecycle.*
import com.themarto.chessclock.database.ChessClockDatabase
import com.themarto.chessclock.select_theme.models.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class ThemesState(
    val presets: List<Theme>,
    val custom: List<Theme>,
    val selected: ThemeKey
) {
    val active = (custom + presets).first { it.key == selected }
}

class ThemesViewModel(app: Application) : AndroidViewModel(app) {
    private val preferences = ThemeUtils.preferences(app)
    private val presets = ThemeUtils.catalog(app)
    private val current = MutableLiveData<ThemesState>()
    val state: LiveData<ThemesState> = current
    private val failed = MutableLiveData(false)
    val loadFailed: LiveData<Boolean> = failed

    init {
        if (!preferences.contains(ThemeUtils.CUSTOM_KEY)) publish(emptyList())
        viewModelScope.launch {
            val dao = ChessClockDatabase.getInstance(app, viewModelScope).customThemeDao
            try {
                dao.observe().collect { rows ->
                    publish(rows.map {
                        Theme(ThemeKey.Custom(it.id), ThemeUtils.customPalette(it.topColor, it.bottomColor),
                            customName = it.name)
                    })
                }
            } catch (error: SQLException) {
                failed.value = true
            }
        }
    }

    private fun publish(custom: List<Theme>) {
        val key = if (preferences.contains(ThemeUtils.CUSTOM_KEY)) {
            val saved = ThemeKey.Custom(preferences.getLong(ThemeUtils.CUSTOM_KEY, -1))
            if (custom.any { it.key == saved }) saved else savePreset(ThemeKey.Preset(1))
        } else ThemeUtils.selectedPreset(getApplication())
        current.value = ThemesState(presets, custom, key)
    }

    private fun savePreset(key: ThemeKey.Preset): ThemeKey.Preset {
        preferences.edit().remove(ThemeUtils.CUSTOM_KEY)
            .putInt(ThemeUtils.SELECTED_THEME_KEY, key.id).apply()
        return key
    }

    fun select(key: ThemeKey) {
        val state = current.value ?: return
        if ((state.custom + presets).none { it.key == key }) return
        when (key) {
            is ThemeKey.Preset -> savePreset(key)
            is ThemeKey.Custom -> preferences.edit().putLong(ThemeUtils.CUSTOM_KEY, key.id).apply()
        }
        current.value = state.copy(selected = key)
    }
}
