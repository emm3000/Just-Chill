package com.emm.drivetry

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SPANISH: Locale = Locale.forLanguageTag("es-PE")
private val MOMENT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss", SPANISH)
private const val NEXT_DAY_HOURS: Double = 12.0

fun momentText(at: Long, zone: ZoneId): String = MOMENT.format(Instant.ofEpochMilli(at).atZone(zone))

fun hoursText(hours: Double): String = String.format(SPANISH, "%.1f h", hours)

fun tryText(attempt: Try, processId: String, zone: ZoneId): String {
    val outcome: Outcome = attempt.outcome(processId)
    return listOfNotNull(
        "${momentText(attempt.startedAt, zone)} · ${attempt.network.label} · ${attempt.size.label} (${attempt.bytes / 1000} KB)",
        "Resultado: ${outcome.label}" + (attempt.endedAt?.let { ", a los ${secondsText(it - attempt.startedAt)}" } ?: ""),
        "Token: ${tokenText(attempt)}",
        "Quedó en: ${attempt.step.label}, vista viva hasta los ${secondsText(attempt.lastBeatAt - attempt.startedAt)}"
            .takeIf { outcome == Outcome.CUT || outcome == Outcome.FAILED },
        attempt.networkBlockedAt?.let { "Android le quitó la red a los ${secondsText(it - attempt.startedAt)}" },
        attempt.frozenMillis.takeIf { it > 0 }?.let { "Android la tuvo congelada ${secondsText(it)}" },
        attempt.asleepMillis.takeIf { it >= 1_000 }?.let { "El teléfono durmió ${secondsText(it)}" },
        attempt.death?.let { "Cierre: $it" },
        attempt.error?.let { "Error: $it" },
        attempt.foundInDrive?.takeIf { outcome != Outcome.ENDED }?.let { if (it) "La copia SÍ está en Drive" else "La copia no está en Drive" },
    ).joinToString("\n")
}

fun summaryOf(
    phone: String,
    installation: String,
    servicesProblem: String?,
    tries: List<Try>,
    events: List<Event>,
    processId: String,
    zone: ZoneId,
): String {
    fun last(vararg kinds: EventKind): String = events.lastOrNull { it.kind in kinds }
        ?.let { "${it.detail} [${momentText(it.at, zone)}]" }
        ?: "todavía no se probó"

    return listOf(
        "PRUEBA DE DRIVE\n$phone\nInstalación $installation",
        "1. ¿El token llega al día siguiente sin pantalla?\nCon la app fuera: ${nextDayText(tries)}\nCon la app abierta: ${last(EventKind.TOKEN_WITH_APP_OPEN)}",
        "2. ¿La subida termina al salir?\n${countsText(tries, processId)}",
        "3. ¿Otro teléfono lee la copia?\n${last(EventKind.READ_FROM_OTHER_PHONE)}",
        "4. ¿Sigue la copia después de desinstalar?\n${last(EventKind.READ_FROM_REINSTALL)}",
        "5. ¿Qué pasa al quitar el acceso?\nAl quitarlo: ${last(EventKind.ACCESS_LOST)}\nÚltima conexión: ${last(EventKind.CONNECTED)}",
        "6. ¿Cuenta sin espacio?\n${fullAccountText(tries)}",
        "7. ¿Servicios de Google?\n${servicesProblem?.let { "No están: $it" } ?: "Sí están"}",
        "Lectura de una copia propia: ${last(EventKind.READ_OWN)}",
        "LO QUE PASÓ\n" + events.joinToString("\n") { "${momentText(it.at, zone)} ${it.kind}: ${it.detail}" },
        "INTENTOS (${tries.size})\n\n" + tries.joinToString("\n\n") { tryText(it, processId, zone) },
    ).joinToString("\n\n")
}

private fun nextDayText(tries: List<Try>): String {
    val longest: Try = tries
        .filter { it.tokenWithoutScreen != null && (it.hoursSinceLastToken ?: 0.0) >= NEXT_DAY_HOURS }
        .maxByOrNull { it.hoursSinceLastToken ?: 0.0 }
        ?: return "todavía no se probó"
    val hours: String = hoursText(longest.hoursSinceLastToken ?: 0.0)
    return if (longest.tokenWithoutScreen == true) "sí, $hours después del anterior" else "NO, a las $hours pidió una pantalla"
}

private fun countsText(tries: List<Try>, processId: String): String = tries
    .groupBy { it.network to it.size }
    .map { (group, attempts) ->
        val outcomes: String = attempts.groupingBy { it.outcome(processId) }.eachCount()
            .toSortedMap()
            .map { (outcome, count) -> "${outcome.label}: $count" }
            .joinToString("; ")
        val slowest: Long? = attempts.filter { it.outcome(processId) == Outcome.ENDED }.maxOfOrNull { (it.endedAt ?: 0) - it.startedAt }
        val blocked: List<Long> = attempts.filterNot(Try::wasStopped)
            .mapNotNull { attempt -> attempt.networkBlockedAt?.let { it - attempt.startedAt } }
        val frozen: Int = attempts.count { it.frozenMillis > 0 }
        "${group.first.label}, ${group.second.label}: ${attempts.size} intentos. $outcomes" +
            (slowest?.let { ". La más lenta que terminó: ${secondsText(it)}" } ?: "") +
            (if (blocked.isNotEmpty()) ". Android quitó la red en ${blocked.size}, entre ${secondsText(blocked.min())} y ${secondsText(blocked.max())} después de salir" else "") +
            (if (frozen > 0) ". Congeladas en algún momento: $frozen" else "")
    }
    .joinToString("\n")
    .ifEmpty { "todavía no se probó" }

private fun fullAccountText(tries: List<Try>): String =
    tries.firstNotNullOfOrNull { attempt -> attempt.error?.takeIf { "storageQuotaExceeded" in it } } ?: "no pasó en esta prueba"

private fun tokenText(attempt: Try): String {
    val since: String = attempt.hoursSinceLastToken?.let { ", ${hoursText(it)} después del anterior" }.orEmpty()
    return when (attempt.tokenWithoutScreen) {
        true -> "sin pantalla$since"
        false -> "Google pidió una pantalla$since"
        null -> "no llegó"
    }
}

private fun secondsText(millis: Long): String = String.format(SPANISH, "%.1f s", millis / 1_000.0)
