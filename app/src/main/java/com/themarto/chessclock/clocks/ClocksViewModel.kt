package com.themarto.chessclock.clocks

import android.app.Application
import android.content.Context
import android.text.format.DateUtils
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.themarto.chessclock.SettingsFragment.Companion.ALERT_TIME_KEY
import com.themarto.chessclock.SettingsFragment.Companion.CLOCK_FONT_SIZE_KEY
import com.themarto.chessclock.SettingsFragment.Companion.CLOCK_ORIENTATION_KEY
import com.themarto.chessclock.SettingsFragment.Companion.LOW_TIME_WARNING_KEY
import com.themarto.chessclock.SettingsFragment.Companion.PREFERENCES_NAME
import com.themarto.chessclock.SettingsFragment.Companion.SOUND_AFTER_MOVE_KEY
import com.themarto.chessclock.SettingsFragment.Companion.VIBRATE_KEY
import com.themarto.chessclock.database.ChessClock
import com.themarto.chessclock.database.ChessClockDatabase
import com.themarto.chessclock.enums.ClockOrientation
import com.themarto.chessclock.utils.ChessUtils.Companion.CURRENT_CLOCK_KEY
import com.themarto.chessclock.utils.ClockFontSizePicker
import com.themarto.chessclock.utils.MyCountDownTimer.Companion.NOT_STARTED
import com.themarto.chessclock.utils.MyCountDownTimer.Companion.ONE_MINUTE
import com.themarto.chessclock.utils.MyCountDownTimer.Companion.ONE_SECOND
import com.themarto.chessclock.utils.MyCountDownTimer.Companion.PAUSED
import com.themarto.chessclock.utils.MyCountDownTimer.Companion.RUNNING
import kotlinx.coroutines.launch

class ClocksViewModel(application: Application) : ViewModel() {

    private val database = ChessClockDatabase.getInstance(application, viewModelScope)
        .chessClockDao

    private val pref = application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private var clock: ChessClock? = null

    companion object {
        const val TURN_1 = 1
        const val TURN_2 = 2
        const val NO_TURN = 0
        private const val PERCENT_33 = 0.33F
        private const val PERCENT_66 = 0.66F
        private const val PERCENT_50 = 0.50F
    }

    private var clockId: Long = pref.getLong(CURRENT_CLOCK_KEY, -1)

    private var lowTimeWarningActive = pref.getBoolean(LOW_TIME_WARNING_KEY, false)

    private var vibrationActive = pref.getBoolean(VIBRATE_KEY, true)

    private var timeAlert = pref.getLong(ALERT_TIME_KEY, 0)

    private var soundAfterMoveActive = pref.getBoolean(SOUND_AFTER_MOVE_KEY, true)

    private val _clockFontSize = MutableLiveData<String>().apply {
        value = pref.getString(CLOCK_FONT_SIZE_KEY, ClockFontSizePicker.FontSize.MEDIUM.name)
    }
    val clockFontSize: LiveData<String> = _clockFontSize

    private val _clockOrientation = MutableLiveData<String>().apply {
        value = pref.getString(CLOCK_ORIENTATION_KEY, ClockOrientation.OPPOSITE.name)
    }
    val clockOrientation: LiveData<String> = _clockOrientation

    // Player 1 Clock
    private val player1Clock = PlayerClock(
        callback = object : PlayerClock.Callback {
            override fun onTick(timeLeft: Long) {
                _timeLeft1.value = timeLeft
            }

            override fun onTimeUp() {
                onTimeUpPlayerOne()
            }

            override fun onAlertTimeChanged(showAlert: Boolean) {
                _showAlertTimeOne.value = showAlert
                if (showAlert) {
                    vibrate()
                }
            }
        }
    )
    private val _timeLeft1 = MutableLiveData<Long>()
    private val timeLeft1: LiveData<Long> get() = _timeLeft1
    val timeLeftString1 = timeLeft1.map {
        DateUtils.formatElapsedTime(((it + ONE_SECOND - 1) / ONE_SECOND))
    }
    private val _playerOneMoves = MutableLiveData<Int>()
    val playerOneMoves: LiveData<Int> get() = _playerOneMoves
    private val _showAlertTimeOne = MutableLiveData<Boolean>()
    val showAlertTimeOne: LiveData<Boolean> get() = _showAlertTimeOne
    private val _timeUpPlayerOne = MutableLiveData<Boolean>()
    val timeUpPlayerOne: LiveData<Boolean> get() = _timeUpPlayerOne
    private val _showHintOne = MutableLiveData<Boolean>()
    val showHintOne: LiveData<Boolean> get() = _showHintOne

    // Player 2 Clock
    private val player2Clock = PlayerClock(
        callback = object : PlayerClock.Callback {
            override fun onTick(timeLeft: Long) {
                _timeLeft2.value = timeLeft
            }

            override fun onTimeUp() {
                onTimeUpPlayerTwo()
            }

            override fun onAlertTimeChanged(showAlert: Boolean) {
                _showAlertTimeTwo.value = showAlert
                if (showAlert) {
                    vibrate()
                }
            }
        }
    )
    private val _timeLeft2 = MutableLiveData<Long>()
    private val timeLeft2: LiveData<Long> get() = _timeLeft2
    val timeLeftString2 = timeLeft2.map {
        DateUtils.formatElapsedTime(((it + ONE_SECOND - 1) / ONE_SECOND))
    }
    private val _playerTwoMoves = MutableLiveData<Int>()
    val playerTwoMoves: LiveData<Int> get() = _playerTwoMoves
    private val _showAlertTimeTwo = MutableLiveData<Boolean>()
    val showAlertTimeTwo: LiveData<Boolean> get() = _showAlertTimeTwo
    private val _timeUpPlayerTwo = MutableLiveData<Boolean>()
    val timeUpPlayerTwo: LiveData<Boolean> get() = _timeUpPlayerTwo
    private val _showHintTwo = MutableLiveData<Boolean>()
    val showHintTwo: LiveData<Boolean> get() = _showHintTwo

    private val _updateHintText = MutableLiveData<Boolean>()
    val updateHintText: LiveData<Boolean> get() = _updateHintText

    private val _gamePaused = MutableLiveData<Boolean>()
    val gamePaused: LiveData<Boolean> get() = _gamePaused

    private val _navigateToSettins = MutableLiveData<Boolean>()
    val navigateToSettings: LiveData<Boolean> get() = _navigateToSettins

    private val _turn = MutableLiveData<Int>()
    private val turn: LiveData<Int> get() = _turn

    private val _playClockSound = MutableLiveData<Boolean>()
    val playClockSound: LiveData<Boolean> get() = _playClockSound

    val guidelinePercentage = turn.map {
        when (turn.value) {
            TURN_1 -> PERCENT_66
            TURN_2 -> PERCENT_33
            else -> PERCENT_50
        }
    }

    private val _vibrate = MutableLiveData<Boolean>()
    val vibrate: LiveData<Boolean> get() = _vibrate

    private val _playTimeUpSound = MutableLiveData<Boolean>()
    val playTimeUpSound: LiveData<Boolean> get() = _playTimeUpSound

    init {
        _timeLeft1.value = player1Clock.timeLeft
        _timeLeft2.value = player2Clock.timeLeft
        initializeCurrentClock()
        _gamePaused.value = true
        _turn.value = NO_TURN
        setPlayerMovesInitialValues()
        setShowHintInitialValues()
        setShowAlertTimeInitialValues()
    }

    fun checkUpdatedPref() {
        updateAlertPrefs()

        vibrationActive = pref.getBoolean(VIBRATE_KEY, true)

        soundAfterMoveActive = pref.getBoolean(SOUND_AFTER_MOVE_KEY, true)

        _clockFontSize.value = pref.getString(CLOCK_FONT_SIZE_KEY, ClockFontSizePicker.FontSize.MEDIUM.name)

        _clockOrientation.value = pref.getString(CLOCK_ORIENTATION_KEY, ClockOrientation.OPPOSITE.name)

        updateClock()
    }

    private fun updateAlertPrefs() {
        lowTimeWarningActive = pref.getBoolean(LOW_TIME_WARNING_KEY, false)
        timeAlert = pref.getLong(ALERT_TIME_KEY, 0)
        player1Clock.updateAlertSettings(lowTimeWarningActive, timeAlert)
        player2Clock.updateAlertSettings(lowTimeWarningActive, timeAlert)
    }

    private fun updateClock() {
        val clockIdUpdated = pref.getLong(CURRENT_CLOCK_KEY, -1)
        if (clockIdUpdated != clockId) {
            clockId = clockIdUpdated
            if (player1Clock.state == NOT_STARTED && player2Clock.state == NOT_STARTED) {
                initializeCurrentClock()
            }
        }
    }

    private fun setPlayerMovesInitialValues() {
        _playerOneMoves.value = player1Clock.movesCount
        _playerTwoMoves.value = player2Clock.movesCount
    }

    private fun setShowHintInitialValues() {
        _showHintOne.value = true
        _showHintTwo.value = true
    }

    private fun setShowAlertTimeInitialValues() {
        _showAlertTimeOne.value = false
        _showAlertTimeTwo.value = false
    }

    private fun initializeCurrentClock() {
        viewModelScope.launch {
            clock = database.get(clockId)
            val firstPlayerTime = clock?.firstPlayerTime ?: (ONE_MINUTE * 5)
            val secondPlayerTime = clock?.secondPlayerTime ?: (ONE_MINUTE * 5)
            val increment = clock?.increment ?: 0L

            player1Clock.reset(firstPlayerTime, increment)
            player2Clock.reset(secondPlayerTime, increment)
            updateAlertPrefs()
        }
    }

    private fun onTimeUpPlayerOne() {
        _timeLeft1.value = 0
        _timeUpPlayerOne.value = true
        _gamePaused.value = true
        vibrate()
        playTimeUpSound()
    }

    private fun onTimeUpPlayerTwo() {
        _timeLeft2.value = 0
        _timeUpPlayerTwo.value = true
        _gamePaused.value = true
        vibrate()
        playTimeUpSound()
    }

    private fun playTimeUpSound() {
        _playTimeUpSound.value = true
        _playTimeUpSound.value = false
    }

    private fun vibrate() {
        if (vibrationActive) {
            _vibrate.value = true
            _vibrate.value = false
        }
    }

    private fun hideHintTexts() {
        _showHintOne.value = false
        _showHintTwo.value = false
    }

    fun onClickClock1() {
        when (player1Clock.state) {
            NOT_STARTED -> {
                if (player2Clock.state == NOT_STARTED) {
                    player2Clock.start()
                    if (turn.value == NO_TURN) _updateHintText.value = true
                    _turn.value = TURN_2
                    _gamePaused.value = false
                    hideHintTexts()
                }
            }
            RUNNING -> {
                player1Clock.onMove()
                player2Clock.resume()
                if (soundAfterMoveActive) _playClockSound.value = true
                _turn.value = TURN_2
                _playerOneMoves.value = player1Clock.movesCount
            }
            PAUSED -> {
                if (turn.value == TURN_1) {
                    player1Clock.resume()
                    _gamePaused.value = false
                    hideHintTexts()
                }
            }
        }
    }

    fun onClickClock2() {
        when (player2Clock.state) {
            NOT_STARTED -> {
                if (player1Clock.state == NOT_STARTED) {
                    player1Clock.start()
                    if (turn.value == NO_TURN) _updateHintText.value = true
                    _turn.value = TURN_1
                    _gamePaused.value = false
                    hideHintTexts()
                }
            }
            RUNNING -> {
                player2Clock.onMove()
                player1Clock.resume()
                if (soundAfterMoveActive) _playClockSound.value = true
                _turn.value = TURN_1
                _playerTwoMoves.value = player2Clock.movesCount
            }
            PAUSED -> {
                if (turn.value == TURN_2) {
                    player2Clock.resume()
                    _gamePaused.value = false
                    hideHintTexts()
                }
            }
        }
    }

    fun goToSettingsAction() {
        _navigateToSettins.value = true
    }

    fun onSettingsNavigated() {
        _navigateToSettins.value = false
    }

    fun donePlayingClockSound() {
        _playClockSound.value = false
    }

    fun onClickPause() {
        pauseTimers()
        _gamePaused.value = true
        when (turn.value) {
            TURN_1 -> _showHintOne.value = true
            TURN_2 -> _showHintTwo.value = true
            NO_TURN -> {
                _showHintOne.value = true
                _showHintTwo.value = true
            }
        }
    }

    private fun pauseTimers() {
        player1Clock.pause()
        player2Clock.pause()
    }

    override fun onCleared() {
        super.onCleared()
        player1Clock.cancel()
        player2Clock.cancel()
    }
}
