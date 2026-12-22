package com.example.core

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.ceil

/**
 * Drift-free countdown timer backed by SystemClock.elapsedRealtime().
 * Unlike per-second delay(1000L) loops that restart a coroutine every tick,
 * this keeps a fixed deadline and recovers accurately after pause/resume or backgrounding.
 */
@Composable
fun AccurateCountdownEffect(
    running: Boolean,
    secondsLeft: Int,
    onSecondsChanged: (Int) -> Unit,
    onFinished: () -> Unit,
    onTickWarning: ((Int) -> Unit)? = null,
    resetKey: Any? = Unit,
    warningThreshold: Int = 5,
) {
    val latestSeconds by rememberUpdatedState(secondsLeft)
    val latestOnChanged by rememberUpdatedState(onSecondsChanged)
    val latestOnTick by rememberUpdatedState(onTickWarning)
    val latestOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(running, resetKey) {
        if (!running) return@LaunchedEffect
        val startSeconds = latestSeconds
        if (startSeconds <= 0) return@LaunchedEffect

        val deadlineMs = SystemClock.elapsedRealtime() + startSeconds * 1000L
        var lastEmitted = startSeconds

        while (isActive) {
            val remainingMs = deadlineMs - SystemClock.elapsedRealtime()
            val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(0)
            if (remainingSec != lastEmitted) {
                lastEmitted = remainingSec
                latestOnChanged(remainingSec)
                if (remainingSec == 0) {
                    latestOnFinished()
                    break
                } else if (remainingSec <= warningThreshold) {
                    latestOnTick?.invoke(remainingSec)
                }
            }
            if (remainingMs <= 0L) {
                if (lastEmitted > 0) {
                    latestOnChanged(0)
                    latestOnFinished()
                }
                break
            }
            delay(200L)
        }
    }
}
