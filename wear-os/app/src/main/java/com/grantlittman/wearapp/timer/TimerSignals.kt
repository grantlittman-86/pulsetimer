package com.grantlittman.wearapp.timer

import com.grantlittman.wearapp.data.model.Signal

/** Output boundary lets timer scheduling be tested without watch hardware. */
interface TimerSignals {
    suspend fun execute(signal: Signal, audioEnabled: Boolean = false, repeatCount: Int = 1)
    fun cancel()
}
