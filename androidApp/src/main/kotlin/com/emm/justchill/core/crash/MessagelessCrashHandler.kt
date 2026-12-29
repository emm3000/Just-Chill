package com.emm.justchill.core.crash

internal class MessagelessCrashHandler(private val next: Thread.UncaughtExceptionHandler) :
    Thread.UncaughtExceptionHandler {

    private val unreadable: Throwable = MessagelessFailure("a crash that could not be read", null, emptyArray())

    override fun uncaughtException(thread: Thread, error: Throwable): Unit =
        next.uncaughtException(thread, readable(error))

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private fun readable(error: Throwable): Throwable = try {
        error.withoutMessages()
    } catch (_: Throwable) {
        unreadable
    }
}

internal fun sendCrashesWithoutMessages() {
    val next: Thread.UncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler() ?: return
    Thread.setDefaultUncaughtExceptionHandler(MessagelessCrashHandler(next))
}
