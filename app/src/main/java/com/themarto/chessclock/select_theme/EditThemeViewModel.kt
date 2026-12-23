package com.themarto.chessclock.select_theme

import android.app.Application
import androidx.lifecycle.*
import com.themarto.chessclock.database.ChessClockDatabase
import com.themarto.chessclock.database.CustomTheme
import com.themarto.chessclock.select_theme.models.Palette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.Serializable

data class ThemeDraft(val name: String, val top: Int, val bottom: Int) : Serializable

class EditThemeViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val dao = ChessClockDatabase.getInstance(app, viewModelScope).customThemeDao
    private val draft = saved.getLiveData<ThemeDraft>("draft")
    val changes: LiveData<ThemeDraft> = draft
    val dirty get() = draft.value != saved.get<ThemeDraft>("initial")

    enum class Status { LOADING, READY, WRITING, FAILED, DONE }
    private val status = MutableLiveData(Status.LOADING)
    val result: LiveData<Status> = status

    fun start(palette: Palette) {
        if (status.value != Status.LOADING) return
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
            check(dao.insert(row) > 0)
        }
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
