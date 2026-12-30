package com.emm.drivetry

import kotlinx.serialization.Serializable

private const val STOPPED_MILLIS: Long = 5_000

@Serializable
enum class NetworkKind(val label: String) {
    WIFI("Wi-Fi"),
    MOBILE("datos móviles"),
    OTHER("otra red"),
    NONE("sin red"),
}

@Serializable
enum class Step(val label: String) {
    PREPARING("preparando la copia"),
    TOKEN("pidiendo el token"),
    SENDING("enviando"),
    WAITING("esperando la respuesta de Drive"),
}

enum class Outcome(val label: String) {
    RUNNING("en curso"),
    ENDED("terminó con la app fuera"),
    ENDED_AFTER_RETURN("terminó, pero después de que volviste"),
    CUT("cortada"),
    FAILED("falló"),
}

@Serializable
data class Try(
    val id: String,
    val processId: String,
    val pid: Int,
    val startedAt: Long,
    val network: NetworkKind,
    val size: CopySize,
    val fileName: String,
    val bytes: Int = 0,
    val step: Step = Step.PREPARING,
    val tokenWithoutScreen: Boolean? = null,
    val hoursSinceLastToken: Double? = null,
    val lastBeatAt: Long = startedAt,
    val frozenMillis: Long = 0,
    val asleepMillis: Long = 0,
    val networkBlockedAt: Long? = null,
    val cameBackAt: Long? = null,
    val endedAt: Long? = null,
    val error: String? = null,
    val connectionLost: Boolean = false,
    val death: String? = null,
    val foundInDrive: Boolean? = null,
) {
    val wasStopped: Boolean
        get() = frozenMillis + asleepMillis >= STOPPED_MILLIS

    fun outcome(currentProcessId: String): Outcome = when {
        endedAt == null && processId == currentProcessId -> Outcome.RUNNING
        endedAt == null -> Outcome.CUT
        error != null && connectionLost && (wasStopped || networkBlockedAt != null) -> Outcome.CUT
        error != null -> Outcome.FAILED
        cameBackAt != null && cameBackAt < endedAt -> Outcome.ENDED_AFTER_RETURN
        else -> Outcome.ENDED
    }
}
