package com.emm.justchill.feature.profile.privacy

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrivacyNoteTest {

    private val everythingSaid: String =
        privacyNotes.joinToString(" ") { note: PrivacyNote -> "${note.title} ${note.text}" }

    @Test
    fun `no note speaks of an account`() {
        for (word: String in listOf("cuenta", "correo", "subimos")) {
            assertFalse(everythingSaid.contains(word, ignoreCase = true), word)
        }
    }

    @Test
    fun `the file is the sure way to another phone`() {
        assertTrue(
            "Guarda antes una copia en un archivo. Sin ella no podemos recuperar lo que anotaste." in everythingSaid,
        )
    }

    @Test
    fun `every reader is told that Android can keep a copy in Google`() {
        assertTrue("puede guardar en Google una copia cifrada de lo que anotas" in everythingSaid)
    }

    @Test
    fun `nobody is told that only their own hand takes the ledger out of the phone`() {
        assertFalse("solo sale de este teléfono" in everythingSaid.lowercase())
    }

    @Test
    fun `every reader is told that opening the app sends basic data`() {
        assertTrue("manda a Google datos básicos cada vez que la abres" in everythingSaid)
    }
}
