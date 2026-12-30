package com.emm.drivetry

import android.content.Context
import android.os.Process
import android.os.SystemClock
import java.io.IOException
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AccessLost(message: String) : Exception(message)

class Uploader(
    private val context: Context,
    private val scope: CoroutineScope,
    private val journal: Journal,
    private val connection: Connection,
    private val access: Access,
    private val drive: Drive,
    private val processId: String,
    private val onAccessLost: (String) -> Unit,
) {

    fun start(size: CopySize) {
        val name = CopyName(
            phone = phoneCode(),
            installation = connection.installation,
            writtenAt = System.currentTimeMillis(),
            size = size,
            seed = Random.nextInt(from = 0, until = Int.MAX_VALUE),
        )
        val attempt = Try(
            id = UUID.randomUUID().toString(),
            processId = processId,
            pid = Process.myPid(),
            startedAt = name.writtenAt,
            network = currentNetwork(context),
            size = size,
            fileName = name.fileName,
        )
        journal.start(attempt)
        scope.launch { run(attempt.id, name) }
    }

    private suspend fun run(id: String, name: CopyName) {
        val pulse = Pulse(journal, id)
        val beating: Job = scope.launch {
            while (true) {
                delay(1.seconds)
                pulse.beat()
            }
        }
        val failure: Exception? = try {
            prepareAndSend(id, name)
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (problem: Exception) {
            problem
        } finally {
            beating.cancel()
        }
        pulse.beat()
        journal.update(id) {
            it.copy(
                endedAt = System.currentTimeMillis(),
                error = failure?.let(::describe),
                connectionLost = failure is IOException,
            )
        }
        if (failure is AccessLost) onAccessLost(describe(failure))
    }

    private suspend fun prepareAndSend(id: String, name: CopyName) {
        val content: ByteArray = compressedCopy(name)
        journal.update(id) { it.copy(bytes = content.size) }
        val token: String = tokenFor(id)
        try {
            send(id, token, name, content)
        } catch (refusal: DriveRefusal) {
            if (refusal.status != UNAUTHORIZED) throw refusal
            access.forget(token)
            send(id, tokenFor(id), name, content)
        }
    }

    private suspend fun tokenFor(id: String): String {
        journal.update(id) { it.copy(step = Step.TOKEN, hoursSinceLastToken = it.hoursSinceLastToken ?: connection.hoursSinceLastToken) }
        val answer: TokenAnswer = access.ask()
        journal.update(id) { it.copy(tokenWithoutScreen = answer is TokenAnswer.Granted) }
        return when (answer) {
            is TokenAnswer.Granted -> answer.token.also { connection.gotToken() }
            is TokenAnswer.NeedsScreen -> throw AccessLost("Google no da el token sin mostrar una pantalla")
        }
    }

    private fun send(id: String, token: String, name: CopyName, content: ByteArray) {
        journal.update(id) { it.copy(step = Step.SENDING) }
        drive.upload(token = token, fileName = name.fileName, content = content) {
            journal.update(id) { it.copy(step = Step.WAITING) }
        }
    }

    private companion object {
        const val UNAUTHORIZED: Int = 401
    }
}

private class Pulse(private val journal: Journal, private val id: String) {

    private var lastAwake: Long = SystemClock.uptimeMillis()
    private var lastElapsed: Long = SystemClock.elapsedRealtime()

    @Synchronized
    fun beat() {
        val awake: Long = SystemClock.uptimeMillis()
        val elapsed: Long = SystemClock.elapsedRealtime()
        val awakeGap: Long = awake - lastAwake
        val asleepGap: Long = (elapsed - lastElapsed) - awakeGap
        lastAwake = awake
        lastElapsed = elapsed
        journal.update(id) {
            it.copy(
                lastBeatAt = System.currentTimeMillis(),
                frozenMillis = maxOf(it.frozenMillis, if (awakeGap >= FROZEN_GAP_MILLIS) awakeGap else 0),
                asleepMillis = maxOf(it.asleepMillis, asleepGap),
            )
        }
    }

    private companion object {
        const val FROZEN_GAP_MILLIS: Long = 3_000
    }
}
