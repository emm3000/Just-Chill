package com.emm.justchill.core.session

import android.content.SharedPreferences
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.core.content.edit
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.serialization.json.Json
import javax.crypto.AEADBadTagException

internal const val ENCRYPTED_SESSION_KEY = "session_encrypted"

internal const val LEGACY_SESSION_KEY = "session"

internal val sessionJson: Json = Json { encodeDefaults = true }

internal class KeystoreSessionManager(
    private val prefs: SharedPreferences,
    private val cipher: SessionCipher,
    private val diagnostics: DiagnosticsLogger,
) : SessionManager {

    private val storeLock = Any()

    override suspend fun saveSession(session: UserSession) {
        synchronized(storeLock) { writeEncrypted(sessionJson.encodeToString(session)) }
    }

    override suspend fun loadSession(): UserSession {
        val plaintext = synchronized(storeLock) { adoptLegacySession() ?: readEncryptedSession() }
        return sessionJson.decodeFromString(plaintext ?: throw NoSessionFoundException())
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

    private fun readEncryptedSession(): String? {
        val stored = prefs.getString(ENCRYPTED_SESSION_KEY, null) ?: return null
        val read = cipher.decrypt(stored)
        read.exceptionOrNull()?.let(::reportUnreadableSession)
        return read.getOrNull()
    }

    private fun reportUnreadableSession(cause: Throwable) {
        if (!cause.willNeverReadBack()) {
            diagnostics.warn("Stored session could not be decrypted; kept for the next launch", cause)
            return
        }
        prefs.edit { remove(ENCRYPTED_SESSION_KEY) }
        diagnostics.warn("Stored session could not be decrypted; discarded and signed out", cause)
    }

    private fun adoptLegacySession(): String? {
        val legacy = prefs.getString(LEGACY_SESSION_KEY, null) ?: return null
        writeEncrypted(legacy)
        return legacy
    }

    private fun writeEncrypted(plaintext: String) {
        prefs.edit {
            putString(ENCRYPTED_SESSION_KEY, cipher.encrypt(plaintext))
            remove(LEGACY_SESSION_KEY)
        }
    }
}

internal fun Throwable.willNeverReadBack(): Boolean = when (this) {
    is AEADBadTagException,
    is KeyPermanentlyInvalidatedException,
    is IllegalArgumentException,
    -> true

    else -> false
}
