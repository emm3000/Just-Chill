package com.emm.justchill.core.presentation.mvi

import kotlinx.coroutines.Job

class RestartableRead(private val start: () -> Job) {

    private var running: Job = start()

    fun restartIfStopped() {
        if (!running.isActive) running = start()
    }

    fun stop() {
        running.cancel()
    }
}
