package com.emm.drivetry

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import java.io.File
import java.io.IOException
import java.time.ZoneId
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Lab(private val context: Context) {

    val processId: String = UUID.randomUUID().toString()
    val journal = Journal(folder = File(context.filesDir, "tries"), processId = processId)
    val connection = Connection(context)
    val size: MutableStateFlow<CopySize> = MutableStateFlow(CopySize.YEAR)
    val files: MutableStateFlow<List<DriveFile>?> = MutableStateFlow(null)
    val message: MutableStateFlow<String> = MutableStateFlow("")
    val servicesProblem: MutableStateFlow<String?> = MutableStateFlow(null)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val diary = Diary(File(context.filesDir, "diary.jsonl"))
    private val access: Access = accessOf(context)
    private val drive = Drive(DRIVE_ADDRESS)
    private val uploader = Uploader(context, scope, journal, connection, access, drive, processId, ::loseAccess)

    @Volatile
    private var ownScreenOpen: Boolean = false

    fun closeCutTries() = journal.closeCutTries { deathOf(context, it) }

    fun left() {
        if (ownScreenOpen || connection.state.value != ConnectionState.CONNECTED) return
        uploader.start(size.value)
        copyOneMinuteAfterLeaving(context)
    }

    suspend fun copyInBackground(order: String): Boolean = withContext(Dispatchers.IO) {
        if (connection.state.value != ConnectionState.CONNECTED) return@withContext true
        val isOpen: Boolean = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val processSeconds: Long = (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 1_000
        val about: String = "$order, app ${if (isOpen) "abierta" else "cerrada"}, proceso de $processSeconds s, " +
            "token anterior hace ${connection.hoursSinceLastToken?.let(::hoursText)}, ${currentNetwork(context).label}"
        try {
            val token: String = when (val answer: TokenAnswer = access.ask()) {
                is TokenAnswer.Granted -> answer.token
                is TokenAnswer.NeedsScreen -> throw AccessLost("Google pidió una pantalla")
            }
            val name = CopyName(phoneCode(), connection.installation, System.currentTimeMillis(), CopySize.YEAR, Random.nextInt(0, Int.MAX_VALUE))
            drive.upload(token = token, fileName = name.fileName, content = compressedCopy(name), onSent = {})
            connection.gotToken()
            diary.add(EventKind.BACKGROUND_COPY, "SUBIÓ: $about")
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (problem: Exception) {
            diary.add(EventKind.BACKGROUND_COPY, "NO SUBIÓ (${describe(problem)}): $about")
            problem !is IOException
        }
    }

    fun backgroundCopies(events: List<Event>): String = events
        .filter { it.kind == EventKind.BACKGROUND_COPY }
        .takeLast(8)
        .joinToString("\n") { "${momentText(it.at, ZoneId.systemDefault())} ${it.detail}" }
        .ifEmpty { "ninguna todavía" }

    fun cameBack() {
        servicesProblem.value = access.missingServices()
        updateTriesWithAppOut { it.copy(cameBackAt = System.currentTimeMillis()) }
    }

    fun networkBlocked() = updateTriesWithAppOut {
        it.copy(networkBlockedAt = it.networkBlockedAt ?: System.currentTimeMillis())
    }

    fun ownScreenOpens() {
        ownScreenOpen = true
    }

    fun ownScreenClosed() {
        ownScreenOpen = false
    }

    fun connect(show: (PendingIntent) -> Unit) = work("Hablando con Google…") {
        when (val answer: TokenAnswer = access.ask()) {
            is TokenAnswer.Granted -> connected("sin mostrar ninguna pantalla")
            is TokenAnswer.NeedsScreen -> answer.screen?.let(show)
        }
    }

    fun screenAnswered(result: Intent?) = work("Leyendo la respuesta de Google…") {
        access.tokenFrom(result)
        connected("con la pantalla de Google")
    }

    fun list() = work("Preguntando a Drive…") {
        val found: List<DriveFile> = withToken(drive::list)
        showFiles(found)
        val others: Int = found.count { CopyName.parse(it.name)?.installation != connection.installation }
        note(EventKind.LISTED, "Drive tiene ${found.size} copias; $others son de otra instalación u otro teléfono")
    }

    fun readBack(file: DriveFile) = work("Leyendo la copia…") {
        val name: CopyName = CopyName.parse(file.name) ?: error("El nombre ${file.name} no es de esta prueba")
        val downloaded: ByteArray = withToken { drive.read(it, file.id) }
        val kind: EventKind = when {
            name.installation == connection.installation -> EventKind.READ_OWN
            name.phone == phoneCode() -> EventKind.READ_FROM_REINSTALL
            else -> EventKind.READ_FROM_OTHER_PHONE
        }
        note(kind, "${compare(name, downloaded).label} (${name.size.label}, ${originOf(name)})")
    }

    fun deleteAll() = work("Borrando…") {
        val found: List<DriveFile> = withToken(drive::list)
        found.forEach { file -> withToken { drive.delete(it, file.id) } }
        showFiles(withToken(drive::list))
        note(EventKind.DELETED, "se borraron ${found.size} copias; quedan ${files.value.orEmpty().size}")
    }

    fun originOf(name: CopyName): String = when {
        name.installation == connection.installation -> "de esta instalación"
        name.phone == phoneCode() -> "de una instalación anterior en este modelo de teléfono"
        else -> "de otro teléfono: ${name.phone}"
    }

    fun summary(): String = summaryOf(
        phone = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        installation = connection.installation,
        servicesProblem = servicesProblem.value,
        tries = journal.tries.value,
        events = diary.events.value,
        processId = processId,
        zone = ZoneId.systemDefault(),
    )

    private fun updateTriesWithAppOut(change: (Try) -> Try) = journal.tries.value
        .filter { it.processId == processId && it.cameBackAt == null }
        .forEach { journal.update(it.id, change) }

    private fun connected(how: String) {
        connection.gotToken()
        note(EventKind.CONNECTED, how)
    }

    private fun loseAccess(reason: String) {
        connection.lost()
        diary.add(EventKind.ACCESS_LOST, reason)
    }

    private fun showFiles(found: List<DriveFile>) {
        files.value = found
        val names: Set<String> = found.map(DriveFile::name).toSet()
        journal.tries.value
            .filter { it.foundInDrive == null && it.outcome(processId) != Outcome.RUNNING }
            .forEach { attempt -> journal.update(attempt.id) { it.copy(foundInDrive = it.fileName in names) } }
    }

    private suspend fun <T> withToken(block: (String) -> T): T {
        val token: String = tokenWithAppOpen()
        return try {
            block(token)
        } catch (refusal: DriveRefusal) {
            if (refusal.status != UNAUTHORIZED) throw refusal
            access.forget(token)
            block(tokenWithAppOpen())
        }
    }

    private suspend fun tokenWithAppOpen(): String {
        val hours: Double? = connection.hoursSinceLastToken
        return when (val answer: TokenAnswer = access.ask()) {
            is TokenAnswer.NeedsScreen -> throw AccessLost("Google no da el token sin mostrar una pantalla")
            is TokenAnswer.Granted -> {
                connection.gotToken()
                if (hours != null && hours >= 1) {
                    diary.add(EventKind.TOKEN_WITH_APP_OPEN, "sin pantalla, ${hoursText(hours)} después del anterior")
                }
                answer.token
            }
        }
    }

    private fun note(kind: EventKind, detail: String) {
        diary.add(kind, detail)
        message.value = detail.replaceFirstChar(Char::uppercase)
    }

    private fun work(waiting: String, block: suspend () -> Unit) {
        message.value = waiting
        scope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (lost: AccessLost) {
                loseAccess(describe(lost))
                message.value = ""
            } catch (problem: Exception) {
                note(EventKind.PROBLEM, describe(problem))
            }
        }
    }

    private companion object {
        const val UNAUTHORIZED: Int = 401
    }
}
