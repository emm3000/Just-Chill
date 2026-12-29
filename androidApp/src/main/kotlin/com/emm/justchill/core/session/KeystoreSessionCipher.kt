package com.emm.justchill.core.session

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEY_ALIAS = "justchill_session_v1"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val KEY_SIZE_BITS = 256

private const val TAG_SIZE_BITS = 128

internal class KeystoreSessionCipher(private val diagnostics: DiagnosticsLogger) : SessionCipher {

    private val keyLock = Any()

    override fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, writingKey())
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        return SessionPayloadCodec.wrap(cipher.iv, ciphertext)
    }

    override fun decrypt(payload: String): Result<String> = runCatching { decipher(payload) }

    private fun decipher(payload: String): String {
        val [iv, ciphertext] = SessionPayloadCodec.unwrap(payload)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, readingKey(), GCMParameterSpec(TAG_SIZE_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun writingKey(): SecretKey = synchronized(keyLock) {
        val keyStore: KeyStore = loadedKeyStore()
        runCatching { keyStore.storedKeyOrNull() }
            .onFailure { diagnostics.warn("The session key could not be loaded; replaced with a new one", it) }
            .getOrNull() ?: generateSessionKey(keyStore)
    }

    private fun readingKey(): SecretKey = synchronized(keyLock) {
        val keyStore: KeyStore = loadedKeyStore()
        keyStore.storedKeyOrNull() ?: generateSessionKey(keyStore)
    }

    private fun loadedKeyStore(): KeyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }

    private fun KeyStore.storedKeyOrNull(): SecretKey? = getKey(KEY_ALIAS, null) as? SecretKey

    private fun generateSessionKey(keyStore: KeyStore): SecretKey {
        val _: Result<Unit> = runCatching { keyStore.deleteEntry(KEY_ALIAS) }

        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_SIZE_BITS)
            .setUserAuthenticationRequired(false)
            .build()

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        generator.init(spec)
        return generator.generateKey()
    }
}
