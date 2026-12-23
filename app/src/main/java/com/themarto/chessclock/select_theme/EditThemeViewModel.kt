package com.themarto.chessclock.select_theme

import android.app.Application
import androidx.lifecycle.*
import com.themarto.chessclock.database.ChessClockDatabase
import com.themarto.chessclock.database.CustomTheme
import com.themarto.chessclock.select_theme.models.Palette
import com.themarto.chessclock.select_theme.models.ThemeKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.Serializable

data class ThemeDraft(val name: String, val top: Int, val bottom: Int) : Serializable

class EditThemeViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    val key = saved.get<Long>("customThemeId")?.takeUnless { it == -1L }?.let { ThemeKey.Custom(it) }
    private val dao = ChessClockDatabase.getInstance(app, viewModelScope).customThemeDao
    private val draft = saved.getLiveData<ThemeDraft>("draft")
    val changes: LiveData<ThemeDraft> = draft
    val dirty get() = draft.value != saved.get<ThemeDraft>("initial")

    enum class Status { LOADING, READY, WRITING, FAILED, DONE, MISSING, LOAD_ERROR }
    private val status = MutableLiveData(Status.LOADING)
    val result: LiveData<Status> = status

    init {
        if (key != null) {
            viewModelScope.launch {
                val row = try {
                    dao.find(key.id)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    status.value = Status.LOAD_ERROR
                    return@launch
                }
                if (row == null) status.value = Status.MISSING
                else initialize(ThemeDraft(row.name, row.topColor, row.bottomColor))
            }
        }
    }

    fun start(palette: Palette) {
        if (key != null || status.value != Status.LOADING) return
        initialize(ThemeDraft("", palette.top, palette.bottom))
    }

    private fun initialize(initial: ThemeDraft) {
        if (draft.value == null) {
            saved["initial"] = initial
            draft.value = initial
        }
        status.value = Status.READY
    }

    private fun change(transform: (ThemeDraft) -> ThemeDraft) {
        if (status.value == Status.READY || status.value == Status.FAILED) {
            draft.value = draft.value?.let(transform)
        }
    }

    fun rename(name: String) = change { it.copy(name = name) }
    fun swap() = change { it.copy(top = it.bottom, bottom = it.top) }
    fun color(top: Boolean, value: Int) = change {
        if (top) it.copy(top = value) else it.copy(bottom = value)
    }

    fun save() {
        val value = draft.value ?: return
        if (value.name.isBlank()) return
        write {
            val row = CustomTheme(name = value.name.trim(), topColor = value.top, bottomColor = value.bottom)
            if (key == null) check(dao.insert(row) > 0)
            else check(dao.update(row.copy(id = key.id)) == 1)
        }
    }

    fun delete() {
        val custom = key ?: return
        write { check(dao.delete(custom.id) == 1) }
    }

    private fun write(operation: suspend () -> Unit) {
        if (status.value != Status.READY && status.value != Status.FAILED) return
        status.value = Status.WRITING
        viewModelScope.launch {
            status.value = try {
                operation()
                Status.DONE
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Status.FAILED
            }
        }
    }
}
