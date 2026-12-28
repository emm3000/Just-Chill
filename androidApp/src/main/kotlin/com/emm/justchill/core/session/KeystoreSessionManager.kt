package com.emm.justchill.core.session

import android.content.SharedPreferences
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.core.content.edit
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.AEADBadTagException
import kotlin.reflect.KClass

internal const val ENCRYPTED_SESSION_KEY = "session_encrypted"

internal const val LEGACY_SESSION_KEY = "session"

internal val sessionJson: Json = Json { encodeDefaults = true }

internal class KeystoreSessionManager(
    private val prefs: SharedPreferences,
    private val cipher: SessionCipher,
    private val diagnostics: DiagnosticsLogger,
) : SessionManager {

    private val storeLock = Any()

    private val warnedOnce: MutableSet<Pair<String, KClass<out Throwable>?>> = ConcurrentHashMap.newKeySet()

    override suspend fun saveSession(session: UserSession) {
        runCatching { synchronized(storeLock) { writeEncrypted(sessionJson.encodeToString(session)) } }
            .onFailure { diagnostics.warn("The session could not be saved; a restart may ask to sign in again", it) }
            .getOrThrow()
    }

    override suspend fun loadSession(): UserSession {
        val plaintext: String? = synchronized(storeLock) { adoptLegacySession() ?: readEncryptedSession() }
        return decodeSession(plaintext ?: throw NoSessionFoundException())
    }

    override suspend fun deleteSession() {
        val isOnDisk: Boolean = synchronized(storeLock) {
            prefs.edit().remove(ENCRYPTED_SESSION_KEY).remove(LEGACY_SESSION_KEY).commit()
        }
        if (!isOnDisk) diagnostics.warn("The sign-out did not reach the disk; a restart may come back signed in")
    }

    fun sweepLegacySession() {
        runCatching { synchronized(storeLock) { adoptLegacySession() } }
            .onFailure { diagnostics.warn("Legacy session sweep failed; the cleartext key survives", it) }
    }

    private fun decodeSession(plaintext: String): UserSession = try {
        sessionJson.decodeFromString(plaintext)
    } catch (_: IllegalArgumentException) {
        warnOnce("Stored session was decrypted but has a shape this version cannot read; signed out")
        throw NoSessionFoundException()
    }

    private fun readEncryptedSession(): String? {
        val stored = prefs.getString(ENCRYPTED_SESSION_KEY, null) ?: return null
        val read = cipher.decrypt(stored)
        read.exceptionOrNull()?.let(::reportUnreadableSession)
        return read.getOrNull()
    }

    private fun reportUnreadableSession(cause: Throwable) {
        if (!cause.willNeverReadBack()) {
            warnOnce("Stored session could not be decrypted; kept for the next launch", cause)
            return
        }
        prefs.edit { remove(ENCRYPTED_SESSION_KEY) }
        diagnostics.warn("Stored session could not be decrypted; discarded and signed out", cause)
    }

    private fun warnOnce(message: String, cause: Throwable? = null) {
        if (warnedOnce.add(message to cause?.let { it::class })) diagnostics.warn(message, cause)
    }

    private fun adoptLegacySession(): String? {
        val legacy = prefs.getString(LEGACY_SESSION_KEY, null) ?: return null
        writeEncrypted(legacy)
        return legacy
    }

    private fun writeEncrypted(plaintext: String) {
        val encrypted: String = cipher.encrypt(plaintext)
        val isOnDisk: Boolean =
            prefs.edit().putString(ENCRYPTED_SESSION_KEY, encrypted).remove(LEGACY_SESSION_KEY).commit()
        if (!isOnDisk) diagnostics.warn("The session did not reach the disk; a restart may ask to sign in again")
    }
}

internal fun Throwable.willNeverReadBack(): Boolean = when (this) {
    is AEADBadTagException,
    is KeyPermanentlyInvalidatedException,
    is IllegalArgumentException,
    -> true

    else -> false
}
