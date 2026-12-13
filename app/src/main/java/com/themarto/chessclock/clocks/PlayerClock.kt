package com.themarto.chessclock.clocks

import com.themarto.chessclock.utils.MyCountDownTimer
import com.themarto.chessclock.utils.MyCountDownTimer.Companion.NOT_STARTED
import com.themarto.chessclock.utils.MyCountDownTimer.Companion.ONE_MINUTE

/**
 * Manages the time counting logic for a single player, including countdown timer,
 * move increments, move count, and low time warning checks.
 */
class PlayerClock(
    var initialTime: Long = ONE_MINUTE * 5,
    var increment: Long = 0L,
    private val callback: Callback,
) {
    interface Callback {
        fun onTick(timeLeft: Long)
        fun onTimeUp()
        fun onAlertTimeChanged(showAlert: Boolean)
    }

    var timeLeft: Long = initialTime
        private set

    var movesCount: Int = 0
        private set

    val state: Int
        get() = timer.state

    private var lowTimeWarningActive: Boolean = false
    private var timeAlert: Long = 0L
    private var isAlertShowing: Boolean = false

    private lateinit var timer: MyCountDownTimer

    init {
        createTimer()
    }

    private fun createTimer() {
        timer = object : MyCountDownTimer(timeLeft, MyCountDownTimer.ONE_SECOND / 100) {
            override fun onTickTimer(millisUntilFinished: Long) {
                timeLeft = millisUntilFinished
                callback.onTick(millisUntilFinished)
                checkAlert(millisUntilFinished)
            }

            override fun onFinishTimer() {
                timeLeft = 0
                callback.onTick(0)
                callback.onTimeUp()
            }
        }
    }

    fun start() {
        timer.startTimer()
    }

    fun pause() {
        timer.pauseTimer()
    }

    fun resume() {
        if (state == NOT_STARTED) {
            timer.startTimer()
        } else {
            timer.resumeTimer()
        }
    }

    fun cancel() {
        timer.cancelTimer()
    }

    fun onMove() {
        timer.pauseTimer()
        timer.incrementTime(increment)
        timeLeft += increment
        movesCount++
        callback.onTick(timeLeft)
        checkAlert(timeLeft)
    }

    fun reset(initialTime: Long = this.initialTime, increment: Long = this.increment) {
        timer.cancelTimer()
        this.initialTime = initialTime
        this.timeLeft = initialTime
        this.increment = increment
        this.movesCount = 0
        this.isAlertShowing = false
        callback.onTick(timeLeft)
        callback.onAlertTimeChanged(showAlert = false)
        createTimer()
    }

    fun updateAlertSettings(lowTimeWarningActive: Boolean, timeAlert: Long) {
        this.lowTimeWarningActive = lowTimeWarningActive
        this.timeAlert = timeAlert
        checkAlert(timeLeft)
    }

    private fun checkAlert(currentTime: Long) {
        if (lowTimeWarningActive && (timeAlert > 0) && (timeAlert < initialTime)) {
            if ((currentTime < timeAlert) && !isAlertShowing) {
                isAlertShowing = true
                callback.onAlertTimeChanged(showAlert = true)
            } else if ((currentTime > timeAlert) && isAlertShowing) {
                isAlertShowing = false
                callback.onAlertTimeChanged(showAlert = false)
            }
        } else {
            if (isAlertShowing) {
                isAlertShowing = false
                callback.onAlertTimeChanged(showAlert = false)
            }
        }
    }
}
