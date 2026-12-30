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
    fun `where the cloud copy is off the file is the sure way to another phone`() {
        val said: String = everythingSaid(isCloudBackupAvailable = false)

        assertTrue("Guarda antes una copia en un archivo. Sin ella no podemos recuperar lo que anotaste." in said)
    }

    @Test
    fun `where the cloud copy is on the account brings the ledger to another phone too`() {
        val said: String = everythingSaid(isCloudBackupAvailable = true)

        assertTrue(
            "Entra con tu cuenta en el nuevo y trae tu última copia, o guarda antes una en un archivo." in said,
        )
    }

    @Test
    fun `every reader is told that Android can keep a copy in Google`() {
        for (isCloudBackupAvailable: Boolean in listOf(true, false)) {
            val said: String = everythingSaid(isCloudBackupAvailable)

            assertTrue("puede guardar en Google una copia cifrada de lo que anotas" in said, said)
        }
    }

    @Test
    fun `nobody is told that only their own hand takes the ledger out of the phone`() {
        for (isCloudBackupAvailable: Boolean in listOf(true, false)) {
            val said: String = everythingSaid(isCloudBackupAvailable)

            assertFalse("solo sale de este teléfono" in said.lowercase(), said)
        }
    }

    @Test
    fun `every reader is told that opening the app sends basic data`() {
        for (isCloudBackupAvailable: Boolean in listOf(true, false)) {
            val said: String = everythingSaid(isCloudBackupAvailable)

            assertTrue("manda a Google datos básicos cada vez que la abres" in said, said)
        }
    }

    private fun everythingSaid(isCloudBackupAvailable: Boolean): String =
        privacyNotes(isCloudBackupAvailable).joinToString(" ") { note: PrivacyNote -> "${note.title} ${note.text}" }
}
