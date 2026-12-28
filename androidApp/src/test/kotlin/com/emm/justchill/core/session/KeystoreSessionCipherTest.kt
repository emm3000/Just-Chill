package com.emm.justchill.core.session

import android.security.keystore.KeyGenParameterSpec
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.security.Key
import java.security.KeyStoreSpi
import java.security.Provider
import java.security.SecureRandom
import java.security.Security
import java.security.UnrecoverableKeyException
import java.security.spec.AlgorithmParameterSpec
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGeneratorSpi
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class KeystoreSessionCipherTest {

    private val keystore = FakeAndroidKeyStore()
    private val diagnostics = RecordingDiagnosticsLogger()
    private val cipher = KeystoreSessionCipher(diagnostics)

    @Before
    fun setUp() {
        mockkConstructor(KeyGenParameterSpec.Builder::class)
        val builder: KeyGenParameterSpec.Builder = mockk { every { build() } returns mockk() }
        every { anyConstructed<KeyGenParameterSpec.Builder>().setBlockModes(*anyVararg()) } returns builder
        every { builder.setEncryptionPaddings(*anyVararg()) } returns builder
        every { builder.setKeySize(any()) } returns builder
        every { builder.setUserAuthenticationRequired(any()) } answers {
            keystore.needsTheUserPresent = firstArg()
            builder
        }
        Security.addProvider(keystore)
    }

    @After
    fun tearDown() {
        Security.removeProvider(keystore.name)
        unmockkConstructor(KeyGenParameterSpec.Builder::class)
    }

    @Test
    fun `a session already encrypted on this device still reads back`() {
        val installedKey: SecretKey = aesKey()
        keystore.stored[INSTALLED_ALIAS] = installedKey

        assertEquals("the session", cipher.decrypt(payloadWith128BitTag("the session", installedKey)).getOrThrow())
    }

    @Test
    fun `a payload the key cannot read is returned as a failure, never thrown`() {
        keystore.stored[INSTALLED_ALIAS] = aesKey()

        assertTrue(cipher.decrypt(payloadWith128BitTag("the session", aesKey())).isFailure)
    }

    @Test
    fun `two first uses at once leave both sessions readable`() {
        val bothFoundNoKey = CyclicBarrier(2)
        keystore.onMissingKey = {
            val _: Result<Int> = runCatching { bothFoundNoKey.await(RACE_WINDOW_MILLIS, TimeUnit.MILLISECONDS) }
        }
        val threads: ExecutorService = Executors.newFixedThreadPool(2)

        val payloads: List<Future<String>> = listOf("first", "second").map { session ->
            threads.submit<String> { cipher.encrypt(session) }
        }
        val readBack: List<String?> = payloads.map { cipher.decrypt(it.get()).getOrNull() }
        threads.shutdown()

        assertEquals(listOf<String?>("first", "second"), readBack)
    }

    @Test
    fun `an alias the keystore can no longer read is replaced, so signing in works again`() {
        keystore.stored[INSTALLED_ALIAS] = aesKey()
        keystore.corruptAliases += INSTALLED_ALIAS

        val payload: String = cipher.encrypt("the session")

        assertEquals("the session", cipher.decrypt(payload).getOrThrow())
    }

    @Test
    fun `replacing a key that failed to load is reported with its reason`() {
        keystore.stored[INSTALLED_ALIAS] = aesKey()
        keystore.corruptAliases += INSTALLED_ALIAS

        cipher.encrypt("the session")

        assertIs<UnrecoverableKeyException>(diagnostics.reports.single().cause)
    }

    @Test
    fun `the first key of an install is nothing to report`() {
        cipher.encrypt("the session")

        assertTrue(diagnostics.reports.isEmpty())
    }

    @Test
    fun `a key the keystore fails to give once is still there for the next read`() {
        val installedKey: SecretKey = aesKey()
        val payload: String = payloadWith128BitTag("the session", installedKey)
        keystore.stored[INSTALLED_ALIAS] = installedKey
        keystore.corruptAliases += INSTALLED_ALIAS

        val whileFailing: Result<String> = cipher.decrypt(payload)
        keystore.corruptAliases.clear()

        assertIs<UnrecoverableKeyException>(whileFailing.exceptionOrNull())
        assertEquals("the session", cipher.decrypt(payload).getOrThrow())
    }

    @Test
    fun `the key works at a cold start with nobody there to unlock it`() {
        cipher.encrypt("the session")

        assertEquals(false, keystore.needsTheUserPresent)
    }

    private fun payloadWith128BitTag(plaintext: String, key: SecretKey): String {
        val iv = ByteArray(12) { it.toByte() }
        val aes: Cipher = Cipher.getInstance("AES/GCM/NoPadding")
        aes.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        return SessionPayloadCodec.wrap(iv, aes.doFinal(plaintext.toByteArray()))
    }

    private companion object {
        const val RACE_WINDOW_MILLIS: Long = 300L
    }
}

private const val INSTALLED_ALIAS: String = "justchill_session_v1"

private fun aesKey(): SecretKey = SecretKeySpec(ByteArray(32).also(SecureRandom()::nextBytes), "AES")

private class FakeAndroidKeyStore : Provider("AndroidKeyStore", 1.0, "in memory") {

    val stored: MutableMap<String, SecretKey> = mutableMapOf()
    val corruptAliases: MutableSet<String> = mutableSetOf()
    var onMissingKey: () -> Unit = {}
    var needsTheUserPresent: Boolean? = null

    private val store: KeyStoreSpi = mockk(relaxed = true) {
        every { engineGetKey(any(), any()) } answers { find(firstArg()) }
        every { engineDeleteEntry(any()) } answers { delete(firstArg()) }
    }

    init {
        putService(InMemoryService("KeyStore", "AndroidKeyStore") { store })
        putService(InMemoryService("KeyGenerator", "AES") { Generator() })
    }

    private fun find(alias: String): Key? {
        if (alias in corruptAliases) throw UnrecoverableKeyException("corrupt")
        val key: SecretKey? = synchronized(stored) { stored[alias] }
        if (key == null) onMissingKey()
        return key
    }

    private fun delete(alias: String) {
        corruptAliases -= alias
        synchronized(stored) { stored -= alias }
    }

    private inner class InMemoryService(type: String, algorithm: String, private val create: () -> Any) :
        Provider.Service(this, type, algorithm, "in-memory", null, null) {
        override fun newInstance(constructorParameter: Any?): Any = create()
    }

    private inner class Generator : KeyGeneratorSpi() {
        override fun engineInit(random: SecureRandom?) = Unit
        override fun engineInit(params: AlgorithmParameterSpec?, random: SecureRandom?) = Unit
        override fun engineInit(keySize: Int, random: SecureRandom?) = Unit
        override fun engineGenerateKey(): SecretKey {
            check(INSTALLED_ALIAS !in corruptAliases) { "the alias is taken by a corrupt key" }
            return aesKey().also { synchronized(stored) { stored[INSTALLED_ALIAS] = it } }
        }
    }
}
