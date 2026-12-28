package com.emm.justchill.feature.profile.privacy

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val CLOUD_WORDS: List<String> = listOf("cuenta", "correo", "subimos")

class PrivacyNoteTest {

    @Test
    fun `where the cloud copy is off no note speaks of an account`() {
        val said: String = everythingSaid(isCloudBackupAvailable = false)

        for (word: String in CLOUD_WORDS) assertFalse(said.contains(word, ignoreCase = true), word)
    }

    @Test
    fun `where the cloud copy is on a note says what an account sends`() {
        val said: String = everythingSaid(isCloudBackupAvailable = true)

        for (word: String in CLOUD_WORDS) assertTrue(said.contains(word, ignoreCase = true), word)
    }

    @Test
    fun `both say that a file is what brings the ledger to another phone`() {
        for (isCloudBackupAvailable: Boolean in listOf(true, false)) {
            assertTrue("Guarda antes una copia en un archivo." in everythingSaid(isCloudBackupAvailable))
        }
    }

    @Test
    fun `the cloud is a way to another phone only where the cloud copy is on`() {
        assertTrue("hazla en la nube con tu cuenta" in everythingSaid(isCloudBackupAvailable = true))
        assertFalse("nube" in everythingSaid(isCloudBackupAvailable = false))
    }

    private fun everythingSaid(isCloudBackupAvailable: Boolean): String =
        privacyNotes(isCloudBackupAvailable).joinToString(" ") { note: PrivacyNote -> "${note.title} ${note.text}" }
}
